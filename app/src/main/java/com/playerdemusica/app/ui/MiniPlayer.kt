package com.playerdemusica.app.ui

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.media3.common.Player
import com.playerdemusica.app.R
import dev.chrisbanes.haze.HazeState
import kotlinx.coroutines.delay

/** Raio externo 28 = capa 20 + espaçamento 8 (raios concêntricos). */
private val Outer = 28.dp
private val Inner = 20.dp

@Composable
fun MiniPlayer(
    state: NowPlaying,
    player: Player,
    artwork: Bitmap?,
    accent: Color,
    haze: HazeState,
    onExpand: () -> Unit,
    modifier: Modifier,
    artworkModifier: Modifier,
) {
    val motion = LocalMotion.current
    var progress by remember(state.mediaId) { mutableFloatStateOf(0f) }
    LaunchedEffect(player, state.mediaId, state.playing, state.durationMs) {
        while (true) {
            if (state.durationMs > 0) progress = (player.currentPosition.toFloat() / state.durationMs).coerceIn(0f, 1f)
            if (!state.playing) break
            delay(500)
        }
    }

    Box(
        modifier
            .fillMaxWidth()
            .glass(haze, RoundedCornerShape(Outer))
            .then(if (motion.intensity > 0f) Modifier.soundWave(motion, accent.copy(alpha = 0.3f), 1.5f) else Modifier)
            .pointerInput(onExpand) {
                var dragged = 0f
                detectVerticalDragGestures(
                    onDragStart = { dragged = 0f },
                    onDragEnd = { if (dragged < -40.dp.toPx()) onExpand() },
                ) { _, amount -> dragged += amount }
            }
            .pressable(onExpand, label = "Abrir player", pressedScale = 0.98f),
    ) {
        Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Artwork(artwork, RoundedCornerShape(Inner), artworkModifier.size(48.dp))
            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                Text(
                    state.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    state.artist,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            // Disco cheio com o ícone na cor de fundo: contraste alto em qualquer tema e capa.
            Box(
                Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.onSurface)
                    .pressable(player::togglePlayback, label = if (state.playing) "Pausar" else "Tocar", pressedScale = 0.88f, haptic = true),
                contentAlignment = Alignment.Center,
            ) {
                MorphIcon(
                    if (state.playing) R.drawable.ic_pause else R.drawable.ic_play,
                    if (state.playing) "Pausar" else "Tocar",
                    tint = MaterialTheme.colorScheme.surface,
                    size = 24.dp,
                )
            }
            PlainIconButton(R.drawable.ic_next, "Próxima", size = 48.dp, iconSize = 24.dp) { player.seekToNext() }
        }
        // Progresso discreto na base do vidro.
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 22.dp)
                .height(3.dp)
                .drawBehind {
                    val radius = CornerRadius(size.height / 2)
                    drawRoundRect(Color.White.copy(alpha = 0.12f), cornerRadius = radius)
                    drawRoundRect(
                        accent,
                        topLeft = Offset.Zero,
                        size = Size(size.width * progress, size.height),
                        cornerRadius = radius,
                    )
                },
        )
    }
}
