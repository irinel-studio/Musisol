package com.playerdemusica.app.ui

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.media3.common.Player
import com.playerdemusica.app.R
import com.playerdemusica.app.playback.SLEEP_END_OF_TRACK
import kotlinx.coroutines.delay

@OptIn(ExperimentalFoundationApi::class)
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
    val playback = LocalPlayback.current
    val motion = LocalMotion.current
    var showLyrics by rememberSaveable { mutableStateOf(false) }
    var showTimer by remember { mutableStateOf(false) }

    // Lidos só nas fases de layout e desenho, sem recompor a tela a cada quadro.
    val scale = animateFloatAsState(
        targetValue = if (state.playing) 1f else 0.82f,
        animationSpec = spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessLow),
        label = "artScale",
    )
    // Sobre a capa desfocada o texto é sempre claro, em qualquer tema.
    PlayerTheme(dark = true) {
    ArtBackdrop(modifier, showSun = false) {
    Column(
        Modifier
            .fillMaxSize()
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
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Alça: avisa que dá para arrastar para baixo.
        Box(
            Modifier
                .padding(top = 8.dp, bottom = 4.dp)
                .size(width = 38.dp, height = 5.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.25f)),
        )
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            GlassIconButton(R.drawable.ic_down, "Fechar player", size = 48.dp, onClick = onClose)
            Column(Modifier.weight(1f).padding(horizontal = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    "Tocando de",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    state.album ?: "Sua biblioteca",
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
            }
            GlassIconButton(R.drawable.ic_equalizer, "Equalizador", onClick = onOpenEqualizer)
        }

        // Na letra o espaço é do texto; o arco volta com a capa.
        if (!showLyrics) {
            SunArc(state, player, colors.accent, Modifier.padding(top = 8.dp))
        }

        AnimatedContent(
            targetState = showLyrics,
            transitionSpec = {
                (fadeIn(tween(260)) + scaleIn(tween(260), initialScale = 0.98f)) togetherWith
                    (fadeOut(tween(160)) + scaleOut(tween(160), targetScale = 0.98f))
            },
            label = "lyrics",
            modifier = Modifier.weight(1f).fillMaxWidth(),
        ) { lyrics ->
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                if (lyrics) {
                    LyricsPanel(state.trackId, player, state.playing, Modifier.fillMaxSize())
                } else {
                    Box(
                        artworkModifier
                            .padding(vertical = 16.dp)
                            .aspectRatio(1f),
                    ) {
                        val shape = RoundedCornerShape(Radii.card)
                        Crossfade(artwork, animationSpec = tween(400), label = "art") { bitmap ->
                            Artwork(
                                bitmap,
                                shape,
                                Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        motion.tick.longValue
                                        val pulse = if (state.playing) 1f + motion.bass * 0.03f else 1f
                                        scaleX = scale.value * pulse
                                        scaleY = scale.value * pulse
                                        // Sombra firme sob a capa, para ela se destacar do fundo colorido.
                                        shadowElevation = scale.value * 32.dp.toPx()
                                        this.shape = shape
                                        clip = true
                                    }
                                    // Borda de vidro: vem depois da camada, então acompanha a escala.
                                    .border(1.dp, Color.White.copy(alpha = 0.22f), shape),
                            )
                        }
                    }
                }
            }
        }

        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    state.title,
                    Modifier.basicMarquee(),
                    style = MaterialTheme.typography.headlineMedium,
                    maxLines = 1,
                )
                Text(
                    state.artist,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            HeartButton(favorite) { state.trackId?.let(viewModel::toggleFavorite) }
        }

        if (motion.intensity > 0f) {
            Box(Modifier.fillMaxWidth().padding(top = 8.dp).height(28.dp).soundWave(motion, colors.accent))
        }

        SeekBar(state, player, colors.accent)

        Row(
            Modifier.fillMaxWidth().padding(vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PlainIconButton(R.drawable.ic_previous, "Anterior", size = 64.dp, iconSize = 34.dp) {
                player.seekToPrevious()
            }
            PlayButton(state.playing, colors.accent, Color(0xFF141210)) { player.togglePlayback() }
            PlainIconButton(R.drawable.ic_next, "Próxima", size = 64.dp, iconSize = 34.dp) {
                player.seekToNext()
            }
        }

        val sleeping = playback.sleepAt > 0 || playback.sleepAtEndOfTrack
        Row(
            Modifier
                .fillMaxWidth()
                .padding(top = 4.dp)
                .frost(RoundedCornerShape(Radii.pill))
                .padding(horizontal = 6.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Toggle(R.drawable.ic_shuffle, "Aleatório", state.shuffle, colors.accent) {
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
                colors.accent,
                player::cycleRepeat,
            )
            Toggle(R.drawable.ic_lyrics, "Letra", showLyrics, colors.accent) { showLyrics = !showLyrics }
            Toggle(R.drawable.ic_timer, "Temporizador", sleeping, colors.accent) { showTimer = true }
            Toggle(R.drawable.ic_playlist, "Fila", false, colors.accent, onOpenQueue)
        }
        SleepLabel(playback.sleepAt, playback.sleepAtEndOfTrack)
        Box(Modifier.height(12.dp))
    }
    }

    if (showTimer) SleepTimerDialog { showTimer = false }
    }
}

@Composable
private fun PlayButton(playing: Boolean, accent: Color, iconColor: Color, onClick: () -> Unit) {
    Box(
        Modifier
            .size(78.dp)
            .clip(CircleShape)
            .background(accent)
            .pressable(onClick, label = if (playing) "Pausar" else "Tocar", pressedScale = 0.9f, haptic = true),
        contentAlignment = Alignment.Center,
    ) {
        MorphIcon(
            if (playing) R.drawable.ic_pause else R.drawable.ic_play,
            if (playing) "Pausar" else "Tocar",
            tint = iconColor,
            size = 38.dp,
            // O triângulo parece deslocado quando centrado na geometria.
            modifier = Modifier.offset(x = if (playing) 0.dp else 2.dp),
        )
    }
}

@Composable
private fun HeartButton(favorite: Boolean, onClick: () -> Unit) {
    val bump by animateFloatAsState(if (favorite) 1f else 0f, Motion3.bouncy(), label = "heart")
    Box(
        Modifier
            .size(48.dp)
            .pressable(onClick, label = if (favorite) "Remover das favoritas" else "Adicionar às favoritas", pressedScale = 0.8f, haptic = true),
        contentAlignment = Alignment.Center,
    ) {
        MorphIcon(
            if (favorite) R.drawable.ic_heart else R.drawable.ic_heart_outline,
            if (favorite) "Favorita" else "Não favorita",
            tint = if (favorite) Color(0xFFE5574B) else MaterialTheme.colorScheme.onSurfaceVariant,
            size = 26.dp,
            modifier = Modifier.graphicsLayer {
                val extra = 1f + 0.15f * bump * (1f - bump) * 4f
                scaleX = extra
                scaleY = extra
            },
        )
    }
}

@Composable
private fun Toggle(@DrawableRes icon: Int, description: String, active: Boolean, accent: Color, onClick: () -> Unit) {
    Column(
        Modifier
            .size(width = 52.dp, height = 50.dp)
            .pressable(onClick, label = description, pressedScale = 0.85f),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        MorphIcon(
            icon,
            description,
            tint = if (active) accent else MaterialTheme.colorScheme.onSurfaceVariant,
            size = 22.dp,
        )
        val dot by animateDpAsState(if (active) 4.dp else 0.dp, Motion3.snappy(), label = "dot")
        Box(
            Modifier
                .padding(top = 4.dp)
                .size(dot)
                .clip(CircleShape)
                .background(accent),
        )
    }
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
    Text(
        text,
        Modifier.padding(top = 8.dp),
        style = MaterialTheme.typography.labelMedium.merge(Tabular),
        color = LocalArtColors.current.accent,
    )
}

@Composable
private fun SleepTimerDialog(onDismiss: () -> Unit) {
    val playback = LocalPlayback.current
    val active = playback.sleepAt > 0 || playback.sleepAtEndOfTrack

    @Composable
    fun option(text: String, minutes: Int) {
        Text(
            text,
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(Radii.row))
                .pressable({
                    playback.setSleepTimer(minutes)
                    onDismiss()
                }, label = text, pressedScale = 0.98f)
                .padding(horizontal = 8.dp, vertical = 14.dp),
            style = MaterialTheme.typography.bodyLarge,
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(Radii.bar),
        containerColor = MaterialTheme.colorScheme.surfaceVariant,
        title = { Text("Parar de tocar em…") },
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

/** Barra de progresso fina que engrossa ao arrastar; aceita toque e arraste. */
@Composable
private fun SeekBar(state: NowPlaying, player: Player, accent: Color) {
    var position by remember(state.mediaId) { mutableLongStateOf(player.currentPosition) }
    var dragging by remember(state.mediaId) { mutableStateOf<Float?>(null) }

    LaunchedEffect(player, state.mediaId, state.playing) {
        while (true) {
            position = player.currentPosition
            if (!state.playing) break
            delay(250)
        }
    }

    val duration = state.durationMs
    val fraction = dragging
        ?: if (duration > 0) (position.toFloat() / duration).coerceIn(0f, 1f) else 0f
    val thickness by animateDpAsState(if (dragging != null) 12.dp else 6.dp, Motion3.snappy(), label = "seek")
    val track = MaterialTheme.colorScheme.onSurface

    Column(Modifier.fillMaxWidth().padding(top = 8.dp)) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(40.dp)
                .pointerInput(duration) {
                    if (duration <= 0) return@pointerInput
                    detectHorizontalDragGestures(
                        onDragStart = { offset -> dragging = (offset.x / size.width).coerceIn(0f, 1f) },
                        onDragEnd = {
                            dragging?.let {
                                position = (it * duration).toLong()
                                player.seekTo(position)
                            }
                            dragging = null
                        },
                        onDragCancel = { dragging = null },
                    ) { change, _ ->
                        change.consume()
                        dragging = (change.position.x / size.width).coerceIn(0f, 1f)
                    }
                }
                .pointerInput(duration) {
                    if (duration <= 0) return@pointerInput
                    detectTapGestures { offset ->
                        position = ((offset.x / size.width).coerceIn(0f, 1f) * duration).toLong()
                        player.seekTo(position)
                    }
                },
            contentAlignment = Alignment.CenterStart,
        ) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(thickness)
                    .clip(CircleShape)
                    .background(track.copy(alpha = 0.16f)),
            )
            Box(
                Modifier
                    .fillMaxWidth(fraction)
                    .height(thickness)
                    .clip(CircleShape)
                    .background(accent),
            )
            // Sol na ponta do progresso.
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                val thumb = if (dragging != null) 22.dp else 14.dp
                Box(
                    Modifier
                        .offset(x = ((maxWidth - thumb) * fraction))
                        .size(thumb)
                        .clip(CircleShape)
                        .background(accent),
                )
            }
        }
        Row(Modifier.fillMaxWidth()) {
            val time = MaterialTheme.typography.labelMedium.merge(Tabular)
            Text(
                formatTime((fraction * duration).toLong()),
                Modifier.weight(1f),
                style = time,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                "-" + formatTime((duration - fraction * duration).toLong().coerceAtLeast(0)),
                style = time,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private fun formatTime(ms: Long): String {
    val seconds = ms / 1000
    return "%d:%02d".format(seconds / 60, seconds % 60)
}
