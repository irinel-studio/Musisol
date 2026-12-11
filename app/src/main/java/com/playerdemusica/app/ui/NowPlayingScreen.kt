package com.playerdemusica.app.ui

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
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
import com.playerdemusica.app.playback.SLEEP_END_OF_TRACK
import kotlinx.coroutines.delay

@Composable
fun NowPlayingScreen(
    state: NowPlaying,
    player: Player,
    artwork: Bitmap?,
    colors: ArtColors,
    background: Color,
    favorite: Boolean,
    onClose: () -> Unit,
    onOpenQueue: () -> Unit,
    onOpenEqualizer: () -> Unit,
    modifier: Modifier,
    artworkModifier: Modifier,
) {
    BackHandler(onBack = onClose)
    val viewModel = LocalLibrary.current
    val motion = LocalMotion.current
    var showLyrics by rememberSaveable { mutableStateOf(false) }
    var showTimer by remember { mutableStateOf(false) }

    // Lidos só nas fases de layout e desenho, sem recompor a tela a cada quadro.
    val scale = animateFloatAsState(
        targetValue = if (state.playing) 1f else 0.8f,
        animationSpec = spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessLow),
        label = "artScale",
    )
    val glow = animateFloatAsState(
        targetValue = if (state.playing) 0.7f else 0.12f,
        animationSpec = spring(stiffness = Spring.StiffnessVeryLow),
        label = "artGlow",
    )

    Column(
        modifier
            .fillMaxSize()
            .fluidBackground(colors, background, motion)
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
            .padding(horizontal = 24.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            ActionIcon(R.drawable.ic_down, "Fechar player", onClick = onClose)
            Text(
                state.album.orEmpty(),
                Modifier.weight(1f),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            ActionIcon(R.drawable.ic_equalizer, "Equalizador", onClick = onOpenEqualizer)
        }

        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            if (showLyrics) {
                LyricsPanel(state.trackId, player, state.playing, Modifier.fillMaxSize())
            } else {
                Box(
                    artworkModifier
                        .padding(12.dp)
                        .aspectRatio(1f)
                        .drawBehind {
                            motion.tick.longValue
                            val radius = size.maxDimension * (0.8f + motion.bass * 0.12f)
                            val alpha = (glow.value + motion.level * 0.2f).coerceAtMost(0.9f)
                            drawCircle(
                                Brush.radialGradient(
                                    listOf(colors.accent.copy(alpha = alpha), Color.Transparent),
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
                                motion.tick.longValue
                                val pulse = if (state.playing) 1f + motion.bass * 0.035f else 1f
                                scaleX = scale.value * pulse
                                scaleY = scale.value * pulse
                                shadowElevation = (scale.value - 0.75f).coerceAtLeast(0f) * 120.dp.toPx()
                                this.shape = shape
                            },
                    )
                }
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

        if (motion.intensity > 0f) {
            Box(Modifier.fillMaxWidth().height(36.dp).soundWave(motion, colors.accent))
        }

        SeekBar(state, player)

        Row(
            Modifier.fillMaxWidth().padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = { player.seekToPrevious() }, modifier = Modifier.size(64.dp)) {
                Icon(painterResource(R.drawable.ic_previous), "Anterior", Modifier.size(36.dp))
            }
            IconButton(
                onClick = player::togglePlayback,
                modifier = Modifier
                    .size(80.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f)),
            ) {
                Icon(
                    painterResource(if (state.playing) R.drawable.ic_pause else R.drawable.ic_play),
                    contentDescription = if (state.playing) "Pausar" else "Tocar",
                    modifier = Modifier.size(40.dp),
                )
            }
            IconButton(onClick = { player.seekToNext() }, modifier = Modifier.size(64.dp)) {
                Icon(painterResource(R.drawable.ic_next), "Próxima", Modifier.size(36.dp))
            }
        }

        val playback = LocalPlayback.current
        val sleeping = playback.sleepAt > 0 || playback.sleepAtEndOfTrack
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Toggle(R.drawable.ic_shuffle, "Aleatório", state.shuffle) {
                player.shuffleModeEnabled = !state.shuffle
            }
            Toggle(
                if (state.repeatMode == Player.REPEAT_MODE_ONE) R.drawable.ic_repeat_one else R.drawable.ic_repeat,
                when (state.repeatMode) {
                    Player.REPEAT_MODE_ONE -> "Repetir uma"
                    Player.REPEAT_MODE_ALL -> "Repetir todas"
                    else -> "Repetição desligada"
                },
                state.repeatMode != Player.REPEAT_MODE_OFF,
                player::cycleRepeat,
            )
            Toggle(
                if (favorite) R.drawable.ic_heart else R.drawable.ic_heart_outline,
                if (favorite) "Remover das favoritas" else "Adicionar às favoritas",
                favorite,
            ) { state.trackId?.let(viewModel::toggleFavorite) }
            Toggle(R.drawable.ic_lyrics, "Letra", showLyrics) { showLyrics = !showLyrics }
            Toggle(R.drawable.ic_timer, "Temporizador", sleeping) { showTimer = true }
            Toggle(R.drawable.ic_playlist, "Fila", false, onOpenQueue)
        }
        SleepLabel(playback.sleepAt, playback.sleepAtEndOfTrack)
    }

    if (showTimer) SleepTimerDialog { showTimer = false }
}

@Composable
private fun Toggle(@DrawableRes icon: Int, description: String, active: Boolean, onClick: () -> Unit) {
    ActionIcon(
        icon,
        description,
        tint = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        onClick = onClick,
    )
}

@Composable
private fun SleepLabel(sleepAt: Long, endOfTrack: Boolean) {
    val minutes by produceState(0L, sleepAt) {
        while (sleepAt > 0) {
            value = ((sleepAt - System.currentTimeMillis()) / 60_000L + 1).coerceAtLeast(0)
            delay(15_000)
        }
        value = 0
    }
    val text = when {
        endOfTrack -> "Pausa ao fim desta música"
        sleepAt > 0 -> "Pausa em $minutes min"
        else -> return
    }
    Text(text, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
}

@Composable
private fun SleepTimerDialog(onDismiss: () -> Unit) {
    val playback = LocalPlayback.current
    val active = playback.sleepAt > 0 || playback.sleepAtEndOfTrack

    @Composable
    fun option(text: String, minutes: Int) {
        TextButton(
            onClick = {
                playback.setSleepTimer(minutes)
                onDismiss()
            },
            modifier = Modifier.fillMaxWidth(),
        ) { Text(text, Modifier.fillMaxWidth()) }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Temporizador") },
        text = {
            Column {
                listOf(15, 30, 45, 60, 90).forEach { option("$it minutos", it) }
                option("Ao fim da música atual", SLEEP_END_OF_TRACK)
                if (active) option("Desligar temporizador", 0)
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Fechar") } },
    )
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

    Column(Modifier.fillMaxWidth().padding(top = 4.dp)) {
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
