package com.playerdemusica.app.playback

import android.app.PendingIntent
import android.content.Intent
import android.graphics.Bitmap
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.util.Size
import androidx.core.os.bundleOf
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.ForwardingPlayer
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.Timeline
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSourceBitmapLoader
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.CacheBitmapLoader
import androidx.media3.session.CommandButton
import androidx.media3.session.LibraryResult
import androidx.media3.session.MediaLibraryService
import androidx.media3.session.MediaSession
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionError
import androidx.media3.session.SessionResult
import com.google.common.collect.ImmutableList
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.kyant.taglib.TagLib
import com.playerdemusica.app.MainActivity
import com.playerdemusica.app.data.AppPrefs
import com.playerdemusica.app.data.AppSettings
import com.playerdemusica.app.data.MusicRepository
import com.playerdemusica.app.data.ReplayGainMode
import com.playerdemusica.app.ui.decode
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlin.math.pow
import kotlin.math.sqrt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.guava.future
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Capas maiores que isto estouram o limite do Binder na notificação e na ilha. */
private const val ARTWORK_MAX_PX = 512

@OptIn(UnstableApi::class)
@AndroidEntryPoint
class PlaybackService : MediaLibraryService() {

    @Inject lateinit var repository: MusicRepository

    @Inject lateinit var settings: AppSettings

    @Inject lateinit var resume: ResumeStore

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var player: ExoPlayer
    private var session: MediaLibrarySession? = null
    private var favoriteIds: Set<Long> = emptySet()
    private var sleepJob: Job? = null
    private var fadeJob: Job? = null
    private var fadeSeconds = 0
    private var pauseJob: Job? = null

    /** Quanto o volume está abaixado por causa de um pausar ou tocar suave. */
    private var pauseFade = 1f

    /** O que a notificação, o fone e o app controlam: o player com pausar e tocar suaves. */
    private inner class SoftPlayer : ForwardingPlayer(player) {
        override fun play() = softPlay()

        override fun pause() = softPause()

        override fun setPlayWhenReady(playWhenReady: Boolean) {
            if (playWhenReady) softPlay() else softPause()
        }
    }

    private fun softPlay() {
        pauseJob?.cancel()
        pauseJob = null
        if (!prefs.softPause) {
            setPauseFade(1f)
            player.play()
            return
        }
        if (!player.isPlaying) setPauseFade(0f)
        player.play()
        pauseJob = scope.launch { rampPauseFade(1f) }
    }

    private fun softPause() {
        pauseJob?.cancel()
        pauseJob = null
        if (!prefs.softPause || !player.isPlaying) {
            player.pause()
            setPauseFade(1f)
            return
        }
        pauseJob = scope.launch {
            rampPauseFade(0f)
            player.pause()
            setPauseFade(1f)
        }
    }

    private suspend fun rampPauseFade(target: Float) {
        val start = pauseFade
        for (step in 1..SOFT_STEPS) {
            delay(SOFT_STEP_MS)
            setPauseFade(start + (target - start) * step / SOFT_STEPS)
        }
    }

    private fun setPauseFade(value: Float) {
        if (pauseFade == value) return
        pauseFade = value
        updateFade()
    }
    private var widgetJob: Job? = null

    /** Volume de cada faixa pelo ReplayGain (só atenua, pois o volume do player vai até 1). */
    private var replayGainMode = ReplayGainMode.Off
    private var replayGain = 1f
    private var gainJob: Job? = null

    private var speed = 1f
    private var pitchSemitones = 0

    /** Quando a música pausou porque o fone saiu; 0 se não foi essa a causa. */
    private var noisyPauseAt = 0L
    private var resumeOnHeadset = true
    private var prefs = AppPrefs()
    private var sleepTracks = 0
    private var sleepFade = 1f
    private var loopJob: Job? = null
    private var longJob: Job? = null
    private var longResumed: String? = null
    private var continueJob: Job? = null
    private var shake: SensorEventListener? = null
    private var audioManager: AudioManager? = null
    private var headsetJob: Job? = null

    /** Só existe enquanto o serviço vive: ao conectar o fone, retoma se a pausa veio de tirá-lo. */
    private val headsets = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>) {
            val pausedAt = noisyPauseAt
            if (!resumeOnHeadset || pausedAt == 0L) return
            if (addedDevices.none { it.isSink && it.type in HEADSET_TYPES }) return
            noisyPauseAt = 0L
            if (System.currentTimeMillis() - pausedAt > RESUME_WINDOW_MS) return
            headsetJob?.cancel()
            headsetJob = scope.launch {
                // A rota do Bluetooth leva um instante para ficar pronta.
                delay(ROUTE_DELAY_MS)
                if (!player.isPlaying && player.mediaItemCount > 0 &&
                    player.playbackState != Player.STATE_ENDED
                ) {
                    player.play()
                }
            }
        }
    }

    /** Estado publicado para as telas: temporizador e trecho repetido. */
    private val extras = Bundle()
    private lateinit var sound: SoundController

    override fun onCreate() {
        super.onCreate()

        val attributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()

        player = ExoPlayer.Builder(this, LevelsRenderersFactory(this))
            .setAudioAttributes(attributes, /* handleAudioFocus = */ true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_LOCAL)
            .build()
        player.addListener(PlayerEvents())
        sound = SoundController(player)

        val openApp = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        val bitmaps = CacheBitmapLoader(
            DataSourceBitmapLoader.Builder(this)
                .setMaximumOutputDimension(ARTWORK_MAX_PX)
                .build(),
        )

        session = MediaLibrarySession.Builder(this, SoftPlayer(), SessionCallback())
            .setSessionActivity(openApp)
            .setBitmapLoader(bitmaps)
            .build()

        sound.attach(player.audioSessionId)

        audioManager = getSystemService(AudioManager::class.java)?.also {
            it.registerAudioDeviceCallback(headsets, Handler(Looper.getMainLooper()))
        }

        scope.launch {
            repository.favoriteIds.collect {
                favoriteIds = it
                refreshButtons()
            }
        }
        scope.launch {
            settings.values.collect { prefs ->
                val before = this@PlaybackService.prefs
                this@PlaybackService.prefs = prefs
                sound.update(prefs)
                player.skipSilenceEnabled = prefs.skipSilence
                player.setHandleAudioBecomingNoisy(prefs.pauseOnUnplug)
                if (prefs.autoContinue && !before.autoContinue) continueQueue()
                if (prefs.sleepShake != before.sleepShake) updateShake()
                fadeSeconds = prefs.fadeSeconds
                resumeOnHeadset = prefs.resumeOnHeadset
                player.setSeekBackIncrementMs(prefs.seekBackSeconds * 1_000L)
                player.setSeekForwardIncrementMs(prefs.seekForwardSeconds * 1_000L)
                player.setMaxSeekToPreviousPositionMs(prefs.previousRestartSeconds * 1_000L)
                speed = prefs.playbackSpeed
                pitchSemitones = prefs.pitchSemitones
                applyPlaybackParameters()
                if (prefs.replayGain != replayGainMode) {
                    replayGainMode = prefs.replayGain
                    refreshReplayGain()
                }
                updateFade()
            }
        }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaLibrarySession? = session

    override fun onTaskRemoved(rootIntent: Intent?) {
        if (prefs.stopOnClose) {
            saveQueue()
            player.pause()
            stopSelf()
            return
        }
        if (!player.playWhenReady ||
            player.mediaItemCount == 0 ||
            player.playbackState == Player.STATE_ENDED
        ) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        saveQueue()
        audioManager?.unregisterAudioDeviceCallback(headsets)
        audioManager = null
        stopShake()
        scope.cancel()
        sound.release()
        session?.release()
        session = null
        player.release()
        super.onDestroy()
    }

    private fun currentTrackId(): Long? = player.currentMediaItem?.mediaId?.toLongOrNull()

    /** Botão de favoritar na notificação, tela de bloqueio e ilha dinâmica. */
    private fun refreshButtons() {
        val id = currentTrackId() ?: return
        val favorite = id in favoriteIds
        val button = CommandButton.Builder(
            if (favorite) CommandButton.ICON_HEART_FILLED else CommandButton.ICON_HEART_UNFILLED,
        )
            .setDisplayName(if (favorite) "Remover das favoritas" else "Adicionar às favoritas")
            .setSessionCommand(FavoriteCommand)
            .build()
        session?.setMediaButtonPreferences(listOf(button))
    }

    private fun setSleepTimer(minutes: Int, tracks: Int = 0) {
        sleepJob?.cancel()
        sleepJob = null
        sleepTracks = 0
        setSleepFade(1f)
        player.setPauseAtEndOfMediaItems(false)

        when {
            tracks > 0 -> {
                sleepTracks = tracks
                player.setPauseAtEndOfMediaItems(tracks == 1)
                publishSleep(0L, false)
            }

            minutes > 0 -> startCountdown(minutes * 60_000L)

            minutes == SLEEP_END_OF_TRACK -> {
                player.setPauseAtEndOfMediaItems(true)
                publishSleep(0L, true)
            }

            else -> publishSleep(0L, false)
        }
        updateShake()
    }

    private fun startCountdown(millis: Long) {
        sleepJob?.cancel()
        val at = System.currentTimeMillis() + millis
        publishSleep(at, false)
        sleepJob = scope.launch {
            var left = millis
            while (left > 0) {
                // No último minuto o volume vai baixando.
                if (prefs.sleepFade && left < FADE_OUT_MS) {
                    setSleepFade((left / FADE_OUT_MS.toFloat()).coerceAtLeast(0.05f))
                }
                delay(if (left < FADE_OUT_MS) 250L else (left - FADE_OUT_MS).coerceIn(250L, 5_000L))
                left = at - System.currentTimeMillis()
            }
            player.pause()
            setSleepFade(1f)
            publishSleep(0L, false)
            stopShake()
        }
    }

    private fun setSleepFade(value: Float) {
        if (sleepFade == value) return
        sleepFade = value
        updateFade()
    }

    private fun publishSleep(at: Long, endOfTrack: Boolean) {
        publishExtras(
            bundleOf(EXTRA_SLEEP_AT to at, EXTRA_SLEEP_END_OF_TRACK to endOfTrack, EXTRA_SLEEP_TRACKS to sleepTracks),
        )
    }

    /** Chacoalhar o celular dá mais 15 minutos, só enquanto houver um temporizador de tempo. */
    private fun updateShake() {
        val wanted = prefs.sleepShake && (extras.getLong(EXTRA_SLEEP_AT) > 0)
        if (!wanted) {
            stopShake()
            return
        }
        if (shake != null) return
        val sensors = getSystemService(SensorManager::class.java) ?: return
        val accelerometer = sensors.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) ?: return
        var last = 0L
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val (x, y, z) = event.values
                val force = sqrt(x * x + y * y + z * z) / SensorManager.GRAVITY_EARTH
                val now = System.currentTimeMillis()
                val at = extras.getLong(EXTRA_SLEEP_AT)
                if (force > SHAKE_FORCE && now - last > 4_000 && at > 0) {
                    last = now
                    setSleepFade(1f)
                    startCountdown((at - now).coerceAtLeast(0) + 15 * 60_000L)
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        sensors.registerListener(listener, accelerometer, SensorManager.SENSOR_DELAY_NORMAL)
        shake = listener
    }

    private fun stopShake() {
        shake?.let { getSystemService(SensorManager::class.java)?.unregisterListener(it) }
        shake = null
    }

    private fun setLoop(a: Long, b: Long) {
        loopJob?.cancel()
        loopJob = null
        publishExtras(bundleOf(EXTRA_LOOP_A to a, EXTRA_LOOP_B to b))
        if (a < 0 || b <= a) return
        loopJob = scope.launch {
            while (isActive) {
                if (player.isPlaying && player.currentPosition >= b) player.seekTo(a)
                delay(60)
            }
        }
    }

    /** Guarda onde parou nos áudios longos e volta para lá quando tocam de novo. */
    private fun trackLongAudio() {
        longJob?.cancel()
        if (!prefs.longResume) return
        longJob = scope.launch {
            val saved = getSharedPreferences("longos", MODE_PRIVATE)
            while (isActive) {
                val id = player.currentMediaItem?.mediaId
                val duration = player.duration
                if (id != null && duration != C.TIME_UNSET && duration >= LONG_AUDIO_MS) {
                    val position = player.currentPosition
                    if (longResumed != id) {
                        longResumed = id
                        val where = saved.getLong(id, 0L)
                        if (where > 0 && position < 5_000 && where < duration - 30_000) player.seekTo(where)
                    } else if (player.isPlaying) {
                        val edit = saved.edit()
                        if (position > duration - 30_000) {
                            edit.remove(id)
                        } else if (position > 30_000) {
                            edit.putLong(id, position)
                        }
                        edit.apply()
                    }
                }
                // Pausado não há o que guardar; volta quando tocar de novo.
                if (!player.playWhenReady && player.playbackState == Player.STATE_READY) break
                delay(2_000)
            }
        }
    }

    /** Na última música da fila, acrescenta outras da mesma pasta. */
    private fun continueQueue() {
        if (!prefs.autoContinue || player.mediaItemCount == 0 || player.hasNextMediaItem()) return
        if (player.repeatMode != Player.REPEAT_MODE_OFF) return
        val id = currentTrackId() ?: return
        continueJob?.cancel()
        continueJob = scope.launch {
            val songs = repository.library.first().songs
            val folder = songs.find { it.id == id }?.folder ?: return@launch
            val queued = (0 until player.mediaItemCount).map { player.getMediaItemAt(it).mediaId }.toSet()
            val others = songs.filter { it.id.toString() !in queued }
            val next = others.filter { it.folder == folder }.ifEmpty { others }.shuffled().take(30)
            if (next.isNotEmpty() && !player.hasNextMediaItem()) player.addMediaItems(next.map { it.toMediaItem() })
        }
    }

    private fun publishExtras(update: Bundle) {
        extras.putAll(update)
        session?.setSessionExtras(Bundle(extras))
    }

    /**
     * Transição suave: o volume desce no fim da música e sobe no começo da próxima.
     * Não sobrepõe as duas faixas; assim o gapless continua valendo.
     */
    private fun updateFade() {
        fadeJob?.cancel()
        fadeJob = null
        if (fadeSeconds <= 0 || !player.isPlaying) {
            applyVolume(1f)
            return
        }
        fadeJob = scope.launch {
            val window = fadeSeconds * 1_000f
            while (isActive) {
                val position = player.currentPosition
                val duration = player.duration
                var fade = (position / window).coerceAtMost(1f)
                if (duration != C.TIME_UNSET && duration > 2 * window && player.hasNextMediaItem()) {
                    fade = minOf(fade, ((duration - position) / window).coerceAtMost(1f))
                }
                applyVolume(fade.coerceIn(0.05f, 1f))
                delay(80)
            }
        }
    }

    /** Único ponto que escreve em [Player.setVolume]: fade x ganho do ReplayGain. */
    private fun applyVolume(fade: Float) {
        player.volume = (fade * replayGain * sleepFade * pauseFade).coerceIn(0f, 1f)
    }

    /** Velocidade e tom valem para cada música; o tom é independente da velocidade. */
    private fun applyPlaybackParameters() {
        player.setPlaybackParameters(PlaybackParameters(speed, 2f.pow(pitchSemitones / 12f)))
    }

    /** Lê o ganho da faixa atual numa linha de execução de I/O e aplica no volume. */
    private fun refreshReplayGain() {
        gainJob?.cancel()
        val uri = player.currentMediaItem?.localConfiguration?.uri
        val mode = replayGainMode
        if (mode == ReplayGainMode.Off || uri == null) {
            setReplayGain(1f)
            return
        }
        gainJob = scope.launch {
            setReplayGain(withContext(Dispatchers.IO) { readReplayGain(uri, mode) })
        }
    }

    private fun setReplayGain(gain: Float) {
        replayGain = gain
        updateFade()
    }

    /** Ganho linear da faixa pelas tags; 1 quando a tag não existe ou não pode ser lida. */
    private fun readReplayGain(uri: Uri, mode: ReplayGainMode): Float {
        val keys = if (mode == ReplayGainMode.Album) {
            listOf("REPLAYGAIN_ALBUM_GAIN", "REPLAYGAIN_TRACK_GAIN")
        } else {
            listOf("REPLAYGAIN_TRACK_GAIN")
        }
        return try {
            val db = contentResolver.openFileDescriptor(uri, "r")?.use { descriptor ->
                keys.firstNotNullOfOrNull { key ->
                    TagLib.getMetadataPropertyValues(descriptor.dup().detachFd(), key)
                        ?.firstNotNullOfOrNull { GAIN_REGEX.find(it)?.value?.toFloatOrNull() }
                }
            }
            db?.let { 10f.pow(it / 20f) }?.coerceIn(0.05f, 1f) ?: 1f
        } catch (e: Exception) {
            Log.w("PlaybackService", "Não foi possível ler o ReplayGain", e)
            1f
        }
    }

    private fun saveQueue() {
        if (player.mediaItemCount == 0) return
        val ids = (0 until player.mediaItemCount).mapNotNull {
            player.getMediaItemAt(it).mediaId.toLongOrNull()
        }
        if (ids.isEmpty()) return
        val queue = SavedQueue(ids, player.currentMediaItemIndex, player.currentPosition)
        scope.launch { resume.save(queue) }
    }

    private fun updateWidget() {
        widgetJob?.cancel()
        val metadata = player.mediaMetadata
        val item = player.currentMediaItem
        val playing = player.isPlaying
        widgetJob = scope.launch {
            val artwork = withContext(Dispatchers.IO) { widgetArtwork(item, metadata) }
            PlayerWidget.update(
                this@PlaybackService,
                metadata.title?.toString(),
                metadata.artist?.toString(),
                artwork,
                playing,
            )
        }
    }

    private fun widgetArtwork(item: MediaItem?, metadata: MediaMetadata): Bitmap? {
        metadata.artworkUri?.takeIf { it.scheme == "file" }?.path?.let { path ->
            runCatching { decode(java.io.File(path).readBytes(), WIDGET_ART_PX) }.getOrNull()?.let { return it }
        }
        item?.requestMetadata?.mediaUri?.takeIf { it.scheme == "content" }?.let { uri ->
            runCatching { contentResolver.loadThumbnail(uri, Size(WIDGET_ART_PX, WIDGET_ART_PX), null) }
                .getOrNull()?.let { return it }
        }
        return metadata.artworkData?.let { decode(it, WIDGET_ART_PX) }
    }

    private suspend fun resolve(item: MediaItem): MediaItem? {
        val uri = item.requestMetadata.mediaUri ?: item.localConfiguration?.uri
        if (uri != null) return item.buildUpon().setUri(uri).build()
        // Itens vindos do carro chegam só com o id.
        return item.mediaId.toLongOrNull()?.let { repository.track(it) }?.toMediaItem()
    }

    private inner class PlayerEvents : Player.Listener {
        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            mediaItem?.mediaId?.toLongOrNull()?.let { id ->
                if (prefs.countPlays) scope.launch { repository.countPlay(id) }
            }
            setLoop(-1L, -1L)
            longResumed = null
            if (sleepTracks > 0 && reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO) {
                sleepTracks--
                if (sleepTracks == 1) player.setPauseAtEndOfMediaItems(true)
                publishSleep(0L, false)
            }
            continueQueue()
            trackLongAudio()
            applyPlaybackParameters()
            refreshReplayGain()
            refreshButtons()
            saveQueue()
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            if (isPlaying) {
                noisyPauseAt = 0L
                trackLongAudio()
            }
            updateFade()
            if (!isPlaying) saveQueue()
        }

        override fun onTimelineChanged(timeline: Timeline, reason: Int) {
            if (reason == Player.TIMELINE_CHANGE_REASON_PLAYLIST_CHANGED) saveQueue()
        }

        override fun onEvents(player: Player, events: Player.Events) {
            if (events.containsAny(
                    Player.EVENT_MEDIA_METADATA_CHANGED,
                    Player.EVENT_IS_PLAYING_CHANGED,
                    Player.EVENT_MEDIA_ITEM_TRANSITION,
                )
            ) {
                updateWidget()
            }
        }

        override fun onAudioSessionIdChanged(audioSessionId: Int) {
            sound.attach(audioSessionId)
        }

        override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
            if (!playWhenReady && reason == Player.PLAY_WHEN_READY_CHANGE_REASON_AUDIO_BECOMING_NOISY) {
                noisyPauseAt = System.currentTimeMillis()
            }
            if (reason == Player.PLAY_WHEN_READY_CHANGE_REASON_END_OF_MEDIA_ITEM) {
                // O temporizador "ao fim da música" já cumpriu seu papel.
                player.setPauseAtEndOfMediaItems(false)
                sleepTracks = 0
                publishSleep(0L, false)
            }
        }

        override fun onPlaybackSuppressionReasonChanged(playbackSuppressionReason: Int) {
            val interrupted = playbackSuppressionReason == Player.PLAYBACK_SUPPRESSION_REASON_TRANSIENT_AUDIO_FOCUS_LOSS
            if (interrupted && !prefs.resumeAfterCall) player.pause()
        }
    }

    private inner class SessionCallback : MediaLibrarySession.Callback {
        override fun onConnect(
            session: MediaSession,
            controller: MediaSession.ControllerInfo,
        ): MediaSession.ConnectionResult {
            val commands = MediaSession.ConnectionResult.DEFAULT_SESSION_AND_LIBRARY_COMMANDS.buildUpon()
                .add(FavoriteCommand)
                .add(SleepCommand)
                .add(LoopCommand)
                .build()
            return MediaSession.ConnectionResult.AcceptedResultBuilder(session)
                .setAvailableSessionCommands(commands)
                .build()
        }

        override fun onCustomCommand(
            session: MediaSession,
            controller: MediaSession.ControllerInfo,
            customCommand: SessionCommand,
            args: Bundle,
        ): ListenableFuture<SessionResult> {
            when (customCommand.customAction) {
                ACTION_FAVORITE -> currentTrackId()?.let { id ->
                    scope.launch { repository.toggleFavorite(id) }
                }

                ACTION_SLEEP -> setSleepTimer(args.getInt(EXTRA_MINUTES), args.getInt(EXTRA_TRACKS))

                ACTION_LOOP -> setLoop(args.getLong(EXTRA_LOOP_A, -1L), args.getLong(EXTRA_LOOP_B, -1L))
            }
            return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
        }

        override fun onAddMediaItems(
            mediaSession: MediaSession,
            controller: MediaSession.ControllerInfo,
            mediaItems: MutableList<MediaItem>,
        ): ListenableFuture<MutableList<MediaItem>> = scope.future {
            mediaItems.mapNotNull { resolve(it) }.toMutableList()
        }

        override fun onPlaybackResumption(
            mediaSession: MediaSession,
            controller: MediaSession.ControllerInfo,
            isForPlayback: Boolean,
        ): ListenableFuture<MediaSession.MediaItemsWithStartPosition> = scope.future {
            val saved = resume.load()
            val items = saved.trackIds.mapNotNull { id -> repository.track(id)?.toMediaItem() }
            if (items.isEmpty()) throw IllegalStateException("Nada para retomar")
            MediaSession.MediaItemsWithStartPosition(
                items,
                saved.index.coerceIn(0, items.lastIndex),
                saved.positionMs,
            )
        }

        override fun onGetLibraryRoot(
            session: MediaLibrarySession,
            browser: MediaSession.ControllerInfo,
            params: LibraryParams?,
        ): ListenableFuture<LibraryResult<MediaItem>> =
            Futures.immediateFuture(LibraryResult.ofItem(BrowseTree.root(), params))

        override fun onGetChildren(
            session: MediaLibrarySession,
            browser: MediaSession.ControllerInfo,
            parentId: String,
            page: Int,
            pageSize: Int,
            params: LibraryParams?,
        ): ListenableFuture<LibraryResult<ImmutableList<MediaItem>>> = scope.future {
            val children = BrowseTree.children(repository.library.first(), parentId)
            if (children == null) {
                LibraryResult.ofError(SessionError.ERROR_BAD_VALUE)
            } else {
                val from = (page * pageSize).coerceAtMost(children.size)
                val to = (from + pageSize).coerceAtMost(children.size)
                LibraryResult.ofItemList(children.subList(from, to), params)
            }
        }

        override fun onGetItem(
            session: MediaLibrarySession,
            browser: MediaSession.ControllerInfo,
            mediaId: String,
        ): ListenableFuture<LibraryResult<MediaItem>> = scope.future {
            val track = mediaId.toLongOrNull()?.let { repository.track(it) }
            if (track == null) {
                LibraryResult.ofError(SessionError.ERROR_BAD_VALUE)
            } else {
                LibraryResult.ofItem(track.toMediaItem(), null)
            }
        }
    }

    private companion object {
        const val WIDGET_ART_PX = 200
        const val FADE_OUT_MS = 60_000L
        const val SOFT_STEPS = 10
        const val SOFT_STEP_MS = 25L
        const val LONG_AUDIO_MS = 10 * 60_000L
        const val SHAKE_FORCE = 2.4f

        /** Pausa por fone desconectado só é retomada até este tempo depois. */
        const val RESUME_WINDOW_MS = 10 * 60_000L
        const val ROUTE_DELAY_MS = 1_200L

        val HEADSET_TYPES = setOf(
            AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
            AudioDeviceInfo.TYPE_BLE_HEADSET,
            AudioDeviceInfo.TYPE_WIRED_HEADSET,
            AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
            AudioDeviceInfo.TYPE_USB_HEADSET,
        )

        /** Número com sinal e casas decimais, como "-7.32 dB". */
        val GAIN_REGEX = Regex("-?\\d+(?:\\.\\d+)?")
    }
}
