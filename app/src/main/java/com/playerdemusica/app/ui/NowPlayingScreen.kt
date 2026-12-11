package com.playerdemusica.app.ui

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.media3.common.Player
import com.playerdemusica.app.R
import kotlinx.coroutines.delay

@Composable
fun NowPlayingScreen(
    state: NowPlaying,
    player: Player,
    artwork: Bitmap?,
    accent: State<Color>,
    onClose: () -> Unit,
    modifier: Modifier,
    artworkModifier: Modifier,
) {
    BackHandler(onBack = onClose)

    // Lidos só nas fases de layout e desenho, sem recompor a tela a cada quadro.
    val scale = animateFloatAsState(
        targetValue = if (state.playing) 1f else 0.8f,
        animationSpec = spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessLow),
        label = "artScale",
    )
    val glow = animateFloatAsState(
        targetValue = if (state.playing) 0.75f else 0.15f,
        animationSpec = spring(stiffness = Spring.StiffnessVeryLow),
        label = "artGlow",
    )

    Column(
        modifier
            .fillMaxSize()
            .aurora { accent.value }
            // Impede que toques atravessem para a biblioteca.
            .pointerInput(Unit) { detectTapGestures {} }
            .pointerInput(onClose) {
                var dragged = 0f
                detectVerticalDragGestures(
                    onDragStart = { dragged = 0f },
                    onDragEnd = { if (dragged > 120.dp.toPx()) onClose() },
                ) { _, amount -> dragged += amount }
            }
            .safeDrawingPadding()
            .padding(horizontal = 28.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        IconButton(onClick = onClose, modifier = Modifier.align(Alignment.Start)) {
            Icon(painterResource(R.drawable.ic_down), contentDescription = "Fechar player")
        }

        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            Box(
                artworkModifier
                    .padding(12.dp)
                    .aspectRatio(1f)
                    .drawBehind {
                        val radius = size.maxDimension * 0.85f
                        drawCircle(
                            Brush.radialGradient(
                                listOf(accent.value.copy(alpha = glow.value), Color.Transparent),
                                center = center,
                                radius = radius,
                            ),
                            radius = radius,
                        )
                    },
            ) {
                val shape = RoundedCornerShape(32.dp)
                Artwork(
                    artwork,
                    shape,
                    Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = scale.value
                            scaleY = scale.value
                            shadowElevation = (scale.value - 0.75f).coerceAtLeast(0f) * 120.dp.toPx()
                            this.shape = shape
                        },
                )
            }
        }

        Text(
            state.title,
            style = MaterialTheme.typography.headlineSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            state.artist,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )

        SeekBar(state, player)

        Row(
            Modifier.fillMaxWidth().padding(vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = { player.seekToPrevious() }, modifier = Modifier.size(64.dp)) {
                Icon(
                    painterResource(R.drawable.ic_previous),
                    contentDescription = "Anterior",
                    modifier = Modifier.size(36.dp),
                )
            }
            IconButton(
                onClick = player::togglePlayback,
                modifier = Modifier
                    .size(80.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.16f)),
            ) {
                Icon(
                    painterResource(if (state.playing) R.drawable.ic_pause else R.drawable.ic_play),
                    contentDescription = if (state.playing) "Pausar" else "Tocar",
                    modifier = Modifier.size(40.dp),
                )
            }
            IconButton(onClick = { player.seekToNext() }, modifier = Modifier.size(64.dp)) {
                Icon(
                    painterResource(R.drawable.ic_next),
                    contentDescription = "Próxima",
                    modifier = Modifier.size(36.dp),
                )
            }
        }
    }
}

@Composable
private fun SeekBar(state: NowPlaying, player: Player) {
    var position by remember(state.mediaId) { mutableLongStateOf(player.currentPosition) }
    var dragging by remember(state.mediaId) { mutableStateOf<Float?>(null) }

    LaunchedEffect(player, state.mediaId, state.playing) {
        while (true) {
            position = player.currentPosition
            if (!state.playing) break
            delay(500)
        }
    }

    val duration = state.durationMs
    val fraction = dragging
        ?: if (duration > 0) (position.toFloat() / duration).coerceIn(0f, 1f) else 0f

    Column(Modifier.fillMaxWidth().padding(top = 16.dp)) {
        Slider(
            value = fraction,
            enabled = duration > 0,
            onValueChange = { dragging = it },
            onValueChangeFinished = {
                dragging?.let {
                    position = (it * duration).toLong()
                    player.seekTo(position)
                }
                dragging = null
            },
        )
        Row(Modifier.fillMaxWidth()) {
            Text(
                formatTime((fraction * duration).toLong()),
                Modifier.weight(1f),
                style = MaterialTheme.typography.bodySmall,
            )
            Text(formatTime(duration), style = MaterialTheme.typography.bodySmall)
        }
    }
}

private fun formatTime(ms: Long): String {
    val seconds = ms / 1000
    return "%d:%02d".format(seconds / 60, seconds % 60)
}
