package com.playerdemusica.app.playback

import android.app.PendingIntent
import android.content.Intent
import android.os.Bundle
import androidx.core.os.bundleOf
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.datasource.DataSourceBitmapLoader
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.CacheBitmapLoader
import androidx.media3.session.CommandButton
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionResult
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.playerdemusica.app.MainActivity
import com.playerdemusica.app.data.AppSettings
import com.playerdemusica.app.data.MusicRepository
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Capas maiores que isto estouram o limite do Binder na notificação e na ilha. */
private const val ARTWORK_MAX_PX = 512

@AndroidEntryPoint
class PlaybackService : MediaSessionService() {

    @Inject lateinit var repository: MusicRepository

    @Inject lateinit var settings: AppSettings

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var player: ExoPlayer
    private var session: MediaSession? = null
    private var favoriteIds: Set<Long> = emptySet()
    private var sleepJob: Job? = null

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

        session = MediaSession.Builder(this, player)
            .setSessionActivity(openApp)
            .setBitmapLoader(bitmaps)
            .setCallback(SessionCallback())
            .build()

        equalizer.attach(player.audioSessionId)

        scope.launch {
            repository.favoriteIds.collect {
                favoriteIds = it
                refreshButtons()
            }
        }
        scope.launch {
            settings.values.collect { prefs -> equalizer.update(prefs.eq) }
        }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = session

    override fun onTaskRemoved(rootIntent: Intent?) {
        if (!player.playWhenReady ||
            player.mediaItemCount == 0 ||
            player.playbackState == Player.STATE_ENDED
        ) {
            stopSelf()
        }
    }

    override fun onDestroy() {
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

    private inner class PlayerEvents : Player.Listener {
        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            mediaItem?.mediaId?.toLongOrNull()?.let { id ->
                scope.launch { repository.countPlay(id) }
            }
            refreshButtons()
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

    private inner class SessionCallback : MediaSession.Callback {
        override fun onConnect(
            session: MediaSession,
            controller: MediaSession.ControllerInfo,
        ): MediaSession.ConnectionResult {
            val commands = MediaSession.ConnectionResult.DEFAULT_SESSION_COMMANDS.buildUpon()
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

        // O endereço do arquivo chega em requestMetadata e é restaurado aqui.
        override fun onAddMediaItems(
            mediaSession: MediaSession,
            controller: MediaSession.ControllerInfo,
            mediaItems: MutableList<MediaItem>,
        ): ListenableFuture<MutableList<MediaItem>> {
            val resolved = mediaItems.map { item ->
                val uri = item.requestMetadata.mediaUri ?: item.localConfiguration?.uri
                item.buildUpon().setUri(uri).build()
            }.toMutableList()
            return Futures.immediateFuture(resolved)
        }
    }
}
