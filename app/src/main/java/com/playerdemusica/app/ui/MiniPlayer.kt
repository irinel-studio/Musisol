package com.playerdemusica.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.Player
import kotlinx.coroutines.delay

/** Altura do mini player, sem contar a barra de navegação do sistema. */
internal val AlturaFogueira = 86.dp

@Composable
fun MiniPlayer(
    state: NowPlaying,
    player: Player,
    onExpand: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var progress by remember(state.mediaId) { mutableFloatStateOf(0f) }
    LaunchedEffect(player, state.mediaId, state.playing, state.durationMs) {
        while (true) {
            if (state.durationMs > 0) progress = (player.currentPosition.toFloat() / state.durationMs).coerceIn(0f, 1f)
            if (!state.playing) break
            delay(500)
        }
    }
    val lifecycle by LocalLifecycleOwner.current.lifecycle.currentStateFlow.collectAsStateWithLifecycle()
    val acesa = state.playing && lifecycle.isAtLeast(Lifecycle.State.RESUMED) && !LocalMotionReduced.current

    Box(
        modifier
            .fillMaxWidth()
            .background(Grimorio.Noite)
            .drawBehind { drawRect(Grimorio.Ouro, size = Size(size.width, 1.dp.toPx())) }
            .pointerInput(onExpand) {
                var dragged = 0f
                detectVerticalDragGestures(
                    onDragStart = { dragged = 0f },
                    onDragEnd = { if (dragged < -40.dp.toPx()) onExpand() },
                ) { _, amount -> dragged += amount }
            }
            .pressable(onExpand, label = "Abrir player", pressedScale = 0.99f)
            .navigationBarsPadding(),
    ) {
        Row(
            Modifier.fillMaxWidth().height(AlturaFogueira).padding(start = 10.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Fogueira(viva = state.playing, mexe = acesa, Modifier.size(58.dp, 61.dp))
            Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                Text(
                    state.title,
                    style = TextStyle(fontFamily = Texto, fontWeight = FontWeight.SemiBold, fontSize = 19.sp, color = Grimorio.Osso),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    state.artist,
                    style = TextStyle(fontFamily = Texto, fontStyle = FontStyle.Italic, fontSize = 15.sp, color = Grimorio.Cinza),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Box(
                    Modifier
                        .padding(top = 6.dp)
                        .fillMaxWidth()
                        .height(3.dp)
                        .drawBehind {
                            drawRect(Grimorio.Osso.copy(alpha = 0.13f))
                            drawRect(Grimorio.Sangue, size = Size(size.width * progress, size.height))
                        },
                )
            }
            Box(
                Modifier
                    .size(52.dp, 60.dp)
                    .pressable(player::togglePlayback, label = if (state.playing) "Pausar" else "Tocar", pressedScale = 0.88f, haptic = true),
                contentAlignment = Alignment.Center,
            ) {
                Escudo(state.playing, Modifier.size(42.5.dp, 51.dp))
            }
            Box(
                Modifier.size(52.dp, 60.dp).pressable({ player.seekToNext() }, label = "Próxima", pressedScale = 0.88f, haptic = true),
                contentAlignment = Alignment.Center,
            ) {
                Espada(state.playing, Modifier.size(45.dp, 24.dp))
            }
        }
    }
}
