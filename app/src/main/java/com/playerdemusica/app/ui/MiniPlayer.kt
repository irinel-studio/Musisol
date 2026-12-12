package com.playerdemusica.app.ui

import androidx.compose.foundation.Canvas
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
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
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.random.Random
import kotlinx.coroutines.delay

/** Altura do mini player, sem contar a barra de navegação do sistema. */
internal val AlturaFogueira = 86.dp

/** Desenha um bloco numa grade de pixels. */
private fun DrawScope.bloco(cor: Long, x: Int, y: Int, largura: Int, altura: Int, lado: Float) {
    drawRect(Color(cor), Offset(x * lado, y * lado), Size(largura * lado, altura * lado))
}

/** A fogueira com a espada cravada; as chamas só se mexem tocando e com o app à vista. */
@Composable
private fun Fogueira(acesa: Boolean, modifier: Modifier) {
    var quadro by remember { mutableIntStateOf(0) }
    LaunchedEffect(acesa) {
        while (acesa) {
            delay(110)
            quadro++
        }
    }
    Canvas(modifier) {
        val lado = size.width / 20f
        bloco(0xFF5A4632, 4, 18, 12, 2, lado)
        bloco(0xFF7A5A3A, 6, 17, 8, 1, lado)
        bloco(0xFFC9CFD8, 10, 2, 1, 14, lado)
        bloco(0xFFC9A24E, 8, 5, 5, 1, lado)
        val random = Random(quadro)
        for (x in 5..14) {
            val alto = (8 - abs(x - 9) + random.nextInt(4)).coerceAtLeast(1)
            bloco(0xFF8F1F22, x, 17 - alto, 1, alto, lado)
            bloco(0xFFE0662F, x, 17 - alto * 2 / 3, 1, alto * 2 / 3, lado)
            bloco(0xFFF6C453, x, 17 - alto / 3, 1, alto / 3, lado)
        }
        repeat(4) { bloco(0xFFF6C453, 4 + random.nextInt(12), random.nextInt(8), 1, 1, lado) }
    }
}

/** Escudo que toca e pausa. */
@Composable
internal fun Escudo(tocando: Boolean, modifier: Modifier) {
    Canvas(modifier) {
        val lado = size.width / 20f
        for (y in 0 until 23) {
            val meio = if (y < 13) 10 else (10 - ((y - 12) * 0.95f).roundToInt()).coerceAtLeast(1)
            bloco(0xFFC9A24E, 10 - meio, y, meio * 2, 1, lado)
            if (y > 1 && meio > 2) bloco(if (y % 2 == 1) 0xFF6D1418 else 0xFF7D1C1F, 12 - meio, y, meio * 2 - 4, 1, lado)
        }
        if (tocando) {
            bloco(0xFFF3E6C4, 6, 6, 3, 9, lado)
            bloco(0xFFF3E6C4, 11, 6, 3, 9, lado)
        } else {
            for (i in 0 until 7) {
                bloco(0xFFF3E6C4, 7 + i, 5 + (i * 3 + 3) / 4, 1, (11 - (i * 1.5f).roundToInt()).coerceAtLeast(1), lado)
            }
        }
    }
}

/** Espada apontando para a direita. */
@Composable
internal fun Espada(modifier: Modifier) {
    Canvas(modifier) {
        val lado = size.width / 30f
        val sobra = (size.height - 16 * lado) / 2f
        fun peca(cor: Long, x: Int, y: Int, w: Int, h: Int) =
            drawRect(Color(cor), Offset(x * lado, sobra + y * lado), Size(w * lado, h * lado))
        peca(0xFFC9A24E, 0, 6, 3, 4)
        peca(0xFF5A3A22, 3, 7, 6, 2)
        peca(0xFFC9A24E, 9, 2, 3, 12)
        peca(0xFF8E96A3, 12, 5, 12, 6)
        peca(0xFFDFE4EA, 12, 6, 12, 2)
        peca(0xFF8E96A3, 24, 6, 2, 4)
        peca(0xFFDFE4EA, 26, 7, 3, 2)
    }
}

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
            Fogueira(acesa, Modifier.size(58.dp, 61.dp))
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
                Escudo(state.playing, Modifier.size(44.dp, 51.dp))
            }
            Box(
                Modifier.size(52.dp, 60.dp).pressable({ player.seekToNext() }, label = "Próxima", pressedScale = 0.88f, haptic = true),
                contentAlignment = Alignment.Center,
            ) {
                Espada(Modifier.size(45.dp, 24.dp))
            }
        }
    }
}
