package com.playerdemusica.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.media3.common.Player

@Composable
fun NowPlayingBar(player: Player) {
    var title by remember(player) { mutableStateOf(player.mediaMetadata.title?.toString()) }
    var playing by remember(player) { mutableStateOf(player.isPlaying) }
    var hasItem by remember(player) { mutableStateOf(player.currentMediaItem != null) }

    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onEvents(player: Player, events: Player.Events) {
                title = player.mediaMetadata.title?.toString()
                playing = player.isPlaying
                hasItem = player.currentMediaItem != null
            }
        }
        player.addListener(listener)
        onDispose { player.removeListener(listener) }
    }

    if (!hasItem) return

    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp)) {
        Text(title ?: "Tocando", maxLines = 1, overflow = TextOverflow.Ellipsis)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            TextButton(onClick = { player.seekToPrevious() }) { Text("Anterior") }
            TextButton(onClick = { if (playing) player.pause() else player.play() }) {
                Text(if (playing) "Pausar" else "Tocar")
            }
            TextButton(onClick = { player.seekToNext() }) { Text("Próxima") }
        }
    }
}
