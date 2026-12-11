package com.playerdemusica.app.playback

import android.app.PendingIntent
import android.content.Intent
import android.graphics.Bitmap
import android.os.Bundle
import android.util.Size
import androidx.core.os.bundleOf
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.common.Timeline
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
import com.playerdemusica.app.MainActivity
import com.playerdemusica.app.data.AppSettings
import com.playerdemusica.app.data.MusicRepository
import com.playerdemusica.app.ui.decode
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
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
    private var widgetJob: Job? = null

    /** Estado publicado para as telas: temporizador e equalizador. */
    private val extras = Bundle()
    private val equalizer = EqualizerController(::publishExtras)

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

        session = MediaLibrarySession.Builder(this, player, SessionCallback())
            .setSessionActivity(openApp)
            .setBitmapLoader(bitmaps)
            .build()

        equalizer.attach(player.audioSessionId)

        scope.launch {
            repository.favoriteIds.collect {
                favoriteIds = it
                refreshButtons()
            }
        }
        scope.launch {
            settings.values.collect { prefs ->
                equalizer.update(prefs.eq)
                fadeSeconds = prefs.fadeSeconds
                updateFade()
            }
        }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaLibrarySession? = session

    override fun onTaskRemoved(rootIntent: Intent?) {
        if (!player.playWhenReady ||
            player.mediaItemCount == 0 ||
            player.playbackState == Player.STATE_ENDED
        ) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        saveQueue()
        scope.cancel()
        equalizer.release()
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

    private fun setSleepTimer(minutes: Int) {
        sleepJob?.cancel()
        sleepJob = null
        player.setPauseAtEndOfMediaItems(false)

        when {
            minutes > 0 -> {
                val millis = minutes * 60_000L
                publishSleep(System.currentTimeMillis() + millis, false)
                sleepJob = scope.launch {
                    delay(millis)
                    player.pause()
                    publishSleep(0L, false)
                }
            }

            minutes == SLEEP_END_OF_TRACK -> {
                player.setPauseAtEndOfMediaItems(true)
                publishSleep(0L, true)
            }

            else -> publishSleep(0L, false)
        }
    }

    private fun publishSleep(at: Long, endOfTrack: Boolean) {
        publishExtras(bundleOf(EXTRA_SLEEP_AT to at, EXTRA_SLEEP_END_OF_TRACK to endOfTrack))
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
        if (fadeSeconds <= 0 || !player.isPlaying) {
            player.volume = 1f
            return
        }
        fadeJob = scope.launch {
            val window = fadeSeconds * 1_000f
            while (isActive) {
                val position = player.currentPosition
                val duration = player.duration
                var volume = (position / window).coerceAtMost(1f)
                if (duration != C.TIME_UNSET && duration > 2 * window && player.hasNextMediaItem()) {
                    volume = minOf(volume, ((duration - position) / window).coerceAtMost(1f))
                }
                player.volume = volume.coerceIn(0.05f, 1f)
                delay(80)
            }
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
                scope.launch { repository.countPlay(id) }
            }
            refreshButtons()
            saveQueue()
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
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
            equalizer.attach(audioSessionId)
        }

        override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
            if (reason == Player.PLAY_WHEN_READY_CHANGE_REASON_END_OF_MEDIA_ITEM) {
                // O temporizador "ao fim da música" já cumpriu seu papel.
                player.setPauseAtEndOfMediaItems(false)
                publishSleep(0L, false)
            }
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

                ACTION_SLEEP -> setSleepTimer(args.getInt(EXTRA_MINUTES))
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
    }
}
