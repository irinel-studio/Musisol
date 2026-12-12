package com.playerdemusica.app.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.unit.dp
import androidx.media3.common.Player
import kotlin.math.PI
import kotlin.math.sin
import kotlinx.coroutines.delay

/**
 * O dia da música: o sol nasce no começo da faixa, fica a pino na metade e se põe no fim.
 * O caminho já percorrido é um traço cheio; o que falta, pontilhado.
 */
@Composable
fun SunArc(state: NowPlaying, player: Player, color: Color, modifier: Modifier = Modifier) {
    var position by remember(state.mediaId) { mutableLongStateOf(player.currentPosition) }
    LaunchedEffect(player, state.mediaId, state.playing) {
        while (true) {
            position = player.currentPosition
            delay(if (state.playing) 250L else 500L)
        }
    }
    val duration = state.durationMs

    Box(
        modifier
            .fillMaxWidth()
            .height(64.dp)
            .drawWithCache {
                val radius = 11.dp.toPx()
                val left = radius * 2.5f
                val right = size.width - radius * 2.5f
                val horizon = size.height - radius
                val top = radius * 1.8f

                fun point(t: Float) = Offset(
                    left + (right - left) * t,
                    horizon - sin(PI * t).toFloat() * (horizon - top),
                )

                val arc = Path().apply {
                    moveTo(left, horizon)
                    for (i in 1..48) point(i / 48f).let { lineTo(it.x, it.y) }
                }
                val dotted = Stroke(
                    width = 1.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(2.dp.toPx(), 6.dp.toPx())),
                )
                val solid = Stroke(width = 1.5.dp.toPx())
                val ring = Stroke(width = 1.dp.toPx())

                onDrawBehind {
                    // A posição é lida só aqui: redesenha sem recompor.
                    val t = if (duration > 0) (position.toFloat() / duration).coerceIn(0f, 1f) else 0f
                    val sun = point(t)
                    drawLine(
                        color.copy(alpha = 0.25f),
                        Offset(0f, horizon),
                        Offset(size.width, horizon),
                        1.dp.toPx(),
                    )
                    drawPath(arc, color.copy(alpha = 0.4f), style = dotted)
                    clipRect(right = sun.x) { drawPath(arc, color, style = solid) }
                    drawCircle(color.copy(alpha = 0.2f), radius * 2.3f, sun, style = ring)
                    drawCircle(color.copy(alpha = 0.4f), radius * 1.6f, sun, style = ring)
                    drawCircle(color, radius, sun)
                    drawCircle(Color(0xFFFFF1DC).copy(alpha = 0.35f), radius * 0.55f, sun)
                }
            },
    )
}
