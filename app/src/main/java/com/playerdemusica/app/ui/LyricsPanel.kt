package com.playerdemusica.app.ui

import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.core.animateFloatAsState
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Player
import com.playerdemusica.app.data.Track
import com.playerdemusica.app.data.lyrics.Lrc
import com.playerdemusica.app.data.lyrics.Lyrics
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun LyricsPanel(trackId: Long?, player: Player, playing: Boolean, modifier: Modifier = Modifier) {
    val viewModel = LocalLibrary.current
    val scope = rememberCoroutineScope()
    var track by remember(trackId) { mutableStateOf<Track?>(null) }
    var lyrics by remember(trackId) { mutableStateOf<Lyrics?>(null) }
    var loading by remember(trackId) { mutableStateOf(true) }
    var notFound by remember(trackId) { mutableStateOf(false) }

    LaunchedEffect(trackId) {
        loading = true
        track = trackId?.let { runCatching { viewModel.track(it) }.getOrNull() }
        lyrics = track?.let { runCatching { viewModel.lyrics(it) }.getOrNull() }
        loading = false
    }

    val importer = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val current = track
        if (uri != null && current != null) {
            scope.launch { lyrics = runCatching { viewModel.importLyrics(current, uri) }.getOrNull() ?: lyrics }
        }
    }

    Box(modifier, contentAlignment = Alignment.Center) {
        val current = lyrics
        when {
            loading -> CircularProgressIndicator()

            current != null -> LyricsLines(current, player, playing)

            else -> Column(
                Modifier.padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    if (notFound) "Nenhuma letra encontrada online." else "Sem letra para esta música.",
                    style = MaterialTheme.typography.bodyLarge,
                    textAlign = TextAlign.Center,
                )
                val target = track
                if (target != null) {
                    PillButton(
                        text = "Buscar letra online",
                        icon = null,
                        primary = true,
                        onClick = {
                            scope.launch {
                                loading = true
                                lyrics = runCatching { viewModel.lyricsOnline(target) }.getOrNull()
                                notFound = lyrics == null
                                loading = false
                            }
                        },
                    )
                    PillButton(
                        text = "Importar arquivo .lrc",
                        icon = null,
                        primary = false,
                        onClick = { importer.launch(arrayOf("*/*")) },
                    )
                }
            }
        }
    }
}

@Composable
private fun LyricsLines(lyrics: Lyrics, player: Player, playing: Boolean) {
    val listState = rememberLazyListState()
    var position by remember { mutableLongStateOf(player.currentPosition) }

    LaunchedEffect(player, playing, lyrics) {
        while (true) {
            position = player.currentPosition
            if (!playing || !lyrics.synced) break
            delay(150)
        }
    }

    val current = if (lyrics.synced) Lrc.currentIndex(lyrics.lines, position) else -1
    LaunchedEffect(current) {
        if (current >= 0) listState.animateScrollToItem((current - 2).coerceAtLeast(0))
    }

    LazyColumn(
        Modifier.fillMaxSize(),
        state = listState,
        contentPadding = PaddingValues(vertical = 32.dp),
    ) {
        itemsIndexed(lyrics.lines) { index, line ->
            val active = index == current
            // A linha cantada cresce um pouco.
            val tamanho by animateFloatAsState(if (active) 1.08f else 1f, Motion3.gentle(), label = "linha")
            Text(
                line.text.ifBlank { "♪" },
                Modifier
                    .fillMaxWidth()
                    .then(
                        // Só letras com tempo permitem pular para a linha.
                        if (lyrics.synced) {
                            Modifier.pressable(
                                onClick = { player.seekTo(line.timeMs) },
                                label = "Ir para esta linha",
                                role = null,
                                pressedScale = 0.98f,
                            )
                        } else {
                            Modifier
                        },
                    )
                    .graphicsLayer {
                        scaleX = tamanho
                        scaleY = tamanho
                    }
                    .padding(horizontal = 24.dp, vertical = 8.dp),
                style = MaterialTheme.typography.titleLarge.copy(fontSize = 22.sp, lineHeight = 30.sp),
                textAlign = TextAlign.Center,
                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                color = if (active) {
                    Grimorio.OuroClaro
                } else if (!lyrics.synced) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                },
            )
        }
        item {
            Text(
                "Letra: ${lyrics.source}",
                Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}
