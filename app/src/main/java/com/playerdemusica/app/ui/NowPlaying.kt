package com.playerdemusica.app.ui

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.media3.common.C
import androidx.media3.common.Player

/** Retrato do que o player está tocando agora. */
data class NowPlaying(
    val mediaId: String,
    val uri: Uri?,
    val title: String,
    val artist: String,
    val artworkData: ByteArray?,
    val playing: Boolean,
    val durationMs: Long,
)

private fun Player.snapshot(): NowPlaying? {
    val item = currentMediaItem ?: return null
    return NowPlaying(
        mediaId = item.mediaId,
        uri = item.requestMetadata.mediaUri,
        title = mediaMetadata.title?.toString() ?: "Tocando",
        artist = mediaMetadata.artist?.toString() ?: "Artista desconhecido",
        artworkData = mediaMetadata.artworkData,
        playing = playWhenReady &&
            playbackState != Player.STATE_ENDED &&
            playbackState != Player.STATE_IDLE,
        durationMs = duration.takeIf { it != C.TIME_UNSET } ?: 0L,
    )
}

@Composable
fun rememberNowPlaying(player: Player?): NowPlaying? {
    var state by remember(player) { mutableStateOf(player?.snapshot()) }
    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onEvents(player: Player, events: Player.Events) {
                state = player.snapshot()
            }
        }
        player?.addListener(listener)
        onDispose { player?.removeListener(listener) }
    }
    return state
}

fun Player.togglePlayback() {
    val playing = playWhenReady &&
        playbackState != Player.STATE_ENDED &&
        playbackState != Player.STATE_IDLE
    if (playing) {
        pause()
        return
    }
    if (playbackState == Player.STATE_ENDED) seekToDefaultPosition()
    if (playbackState == Player.STATE_IDLE) prepare()
    play()
}
