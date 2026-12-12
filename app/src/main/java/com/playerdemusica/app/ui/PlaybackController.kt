package com.playerdemusica.app.ui

import android.os.Bundle
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.core.os.bundleOf
import androidx.media3.session.MediaController
import com.playerdemusica.app.data.Track
import com.playerdemusica.app.playback.EXTRA_LOOP_A
import com.playerdemusica.app.playback.EXTRA_LOOP_B
import com.playerdemusica.app.playback.EXTRA_MINUTES
import com.playerdemusica.app.playback.EXTRA_SLEEP_TRACKS
import com.playerdemusica.app.playback.EXTRA_TRACKS
import com.playerdemusica.app.playback.LoopCommand
import com.playerdemusica.app.playback.EXTRA_SLEEP_AT
import com.playerdemusica.app.playback.EXTRA_SLEEP_END_OF_TRACK
import com.playerdemusica.app.playback.SleepCommand
import com.playerdemusica.app.playback.toMediaItem
import kotlin.random.Random

/** Ponte entre as telas e o serviço de reprodução. */
@Stable
class PlaybackController {
    var player by mutableStateOf<MediaController?>(null)
    var extras by mutableStateOf(Bundle.EMPTY)

    val sleepAt: Long get() = extras.getLong(EXTRA_SLEEP_AT)
    val sleepAtEndOfTrack: Boolean get() = extras.getBoolean(EXTRA_SLEEP_END_OF_TRACK)

    val sleepTracks: Int get() = extras.getInt(EXTRA_SLEEP_TRACKS)
    val loopA: Long get() = extras.getLong(EXTRA_LOOP_A, -1L)
    val loopB: Long get() = extras.getLong(EXTRA_LOOP_B, -1L)

    fun sleepAfter(tracks: Int) {
        player?.sendCustomCommand(SleepCommand, bundleOf(EXTRA_TRACKS to tracks))
    }

    fun setLoop(a: Long, b: Long) {
        player?.sendCustomCommand(LoopCommand, bundleOf(EXTRA_LOOP_A to a, EXTRA_LOOP_B to b))
    }

    fun play(tracks: List<Track>, index: Int) {
        val player = player ?: return
        if (tracks.isEmpty()) return
        player.setMediaItems(tracks.map { it.toMediaItem() }, index, 0L)
        player.prepare()
        player.play()
    }

    /** Embaralha tudo; cada música toca uma vez antes de repetir. */
    fun shuffle(tracks: List<Track>) {
        val player = player ?: return
        if (tracks.isEmpty()) return
        player.shuffleModeEnabled = true
        player.setMediaItems(tracks.map { it.toMediaItem() }, Random.nextInt(tracks.size), 0L)
        player.prepare()
        player.play()
    }

    fun playNext(track: Track) {
        val player = player ?: return
        if (player.mediaItemCount == 0) {
            play(listOf(track), 0)
        } else {
            player.addMediaItem(player.currentMediaItemIndex + 1, track.toMediaItem())
        }
    }

    fun addToQueue(tracks: List<Track>) {
        val player = player ?: return
        if (player.mediaItemCount == 0) {
            play(tracks, 0)
        } else {
            player.addMediaItems(tracks.map { it.toMediaItem() })
        }
    }

    fun setSleepTimer(minutes: Int) {
        player?.sendCustomCommand(SleepCommand, bundleOf(EXTRA_MINUTES to minutes))
    }
}

val LocalPlayback = staticCompositionLocalOf<PlaybackController> {
    error("PlaybackController não fornecido")
}

val LocalLibrary = staticCompositionLocalOf<LibraryViewModel> {
    error("LibraryViewModel não fornecido")
}
