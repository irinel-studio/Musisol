package com.playerdemusica.app.ui

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.media3.common.C
import androidx.media3.common.Player

/** O que toca agora, para as listas destacarem a faixa atual. */
val LocalNowPlaying = compositionLocalOf<NowPlaying?> { null }

/** Retrato do que o player está tocando agora. */
data class NowPlaying(
    val mediaId: String,
    val trackId: Long?,
    val uri: Uri?,
    val title: String,
    val artist: String,
    val album: String?,
    val artworkUri: Uri?,
    val artworkData: ByteArray?,
    val playing: Boolean,
    val durationMs: Long,
    val shuffle: Boolean,
    val repeatMode: Int,
) {
    val art: ArtSource
        get() = ArtSource(
            uri = uri,
            customPath = artworkUri?.takeIf { it.scheme == "file" }?.path,
            embedded = artworkData,
        )
}

private fun Player.snapshot(): NowPlaying? {
    val item = currentMediaItem ?: return null
    return NowPlaying(
        mediaId = item.mediaId,
        trackId = item.mediaId.toLongOrNull(),
        uri = item.requestMetadata.mediaUri,
        title = mediaMetadata.title?.toString() ?: "Tocando",
        artist = mediaMetadata.artist?.toString() ?: "Artista desconhecido",
        album = mediaMetadata.albumTitle?.toString(),
        artworkUri = mediaMetadata.artworkUri,
        artworkData = mediaMetadata.artworkData,
        playing = isActive(),
        durationMs = duration.takeIf { it != C.TIME_UNSET } ?: 0L,
        shuffle = shuffleModeEnabled,
        repeatMode = repeatMode,
    )
}

private fun Player.isActive(): Boolean =
    playWhenReady && playbackState != Player.STATE_ENDED && playbackState != Player.STATE_IDLE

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
    if (isActive()) {
        pause()
        return
    }
    if (playbackState == Player.STATE_ENDED) seekToDefaultPosition()
    if (playbackState == Player.STATE_IDLE) prepare()
    play()
}

fun Player.cycleRepeat() {
    repeatMode = when (repeatMode) {
        Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
        Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
        else -> Player.REPEAT_MODE_OFF
    }
}
