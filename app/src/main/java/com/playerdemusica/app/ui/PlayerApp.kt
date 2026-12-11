package com.playerdemusica.app.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.media3.common.Player
import com.playerdemusica.app.data.Track
import com.playerdemusica.app.data.loadTracks

private val Night = Color(0xFF0B0E1F)

private val Colors = darkColorScheme(
    primary = Color(0xFF9D8CFF),
    secondary = Color(0xFFFFC46B),
    background = Night,
    surface = Night,
)

@Composable
fun PlayerApp(
    controller: Player?,
    audioPermission: String,
    hasAudioPermission: () -> Boolean,
    onPlay: (List<Track>, Int) -> Unit,
) {
    val context = LocalContext.current
    var granted by remember { mutableStateOf(hasAudioPermission()) }
    var tracks by remember { mutableStateOf<List<Track>?>(null) }

    val permissions = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { granted = hasAudioPermission() }

    LaunchedEffect(granted) {
        if (granted) tracks = loadTracks(context)
    }

    MaterialTheme(colorScheme = Colors) {
        Column(
            Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .safeDrawingPadding(),
        ) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                val list = tracks
                when {
                    !granted -> Button(
                        onClick = {
                            val wanted = buildList {
                                add(audioPermission)
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    add(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            }
                            permissions.launch(wanted.toTypedArray())
                        },
                    ) { Text("Permitir acesso às músicas") }

                    list == null -> Message("Procurando músicas…")
                    list.isEmpty() -> Message("Nenhuma música encontrada.")
                    else -> LazyColumn(Modifier.fillMaxSize()) {
                        itemsIndexed(list, key = { _, track -> track.id }) { index, track ->
                            TrackRow(track) { onPlay(list, index) }
                        }
                    }
                }
            }
            if (controller != null) NowPlayingBar(controller)
        }
    }
}

@Composable
private fun Message(text: String) {
    Text(text, color = MaterialTheme.colorScheme.onBackground)
}

@Composable
private fun TrackRow(track: Track, onClick: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 12.dp),
    ) {
        Text(
            track.title,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            track.artist ?: "Artista desconhecido",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun NowPlayingBar(player: Player) {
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
        Text(
            title ?: "Tocando",
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            TextButton(onClick = { player.seekToPrevious() }) { Text("Anterior") }
            TextButton(onClick = { if (playing) player.pause() else player.play() }) {
                Text(if (playing) "Pausar" else "Tocar")
            }
            TextButton(onClick = { player.seekToNext() }) { Text("Próxima") }
        }
    }
}
