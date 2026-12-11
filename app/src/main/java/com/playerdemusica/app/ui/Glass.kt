package com.playerdemusica.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect
import dev.chrisbanes.haze.blur.hazeBlur

/** Estado do desfoque; só superfícies que flutuam sobre o conteúdo o usam. */
val LocalHaze = staticCompositionLocalOf<HazeState?> { null }

/**
 * Vidro líquido que flutua: desfoca o que está atrás, ganha brilho no topo
 * e um reflexo especular nas bordas.
 */
@Composable
fun Modifier.glass(haze: HazeState, shape: Shape): Modifier {
    val dark = LocalIsDark.current
    val tint = if (dark) Color(0xFF151935) else Color.White
    val style = remember(dark) {
        HazeBlurStyle {
            blurRadius(28.dp)
            colorEffects(listOf(HazeColorEffect.tint(tint.copy(alpha = if (dark) 0.5f else 0.55f))))
            fallbackColorEffect(HazeColorEffect.tint(tint.copy(alpha = 0.94f)))
        }
    }
    return this
        .clip(shape)
        .hazeBlur(input = HazeInput.Backdrop(haze), style = style)
        .glassFinish(shape, dark, strength = 1f)
}

/**
 * Vidro dentro do conteúdo: translúcido sobre o fundo fluido, sem desfoque
 * (desfocar a própria camada de origem não é possível nem barato).
 */
@Composable
fun Modifier.frost(shape: Shape, strength: Float = 1f): Modifier {
    val dark = LocalIsDark.current
    val fill = if (dark) Color.White else Color.White
    return this
        .clip(shape)
        .background(
            Brush.verticalGradient(
                listOf(
                    fill.copy(alpha = (if (dark) 0.09f else 0.55f) * strength),
                    fill.copy(alpha = (if (dark) 0.035f else 0.35f) * strength),
                ),
            ),
        )
        .glassFinish(shape, dark, strength)
}

private fun Modifier.glassFinish(shape: Shape, dark: Boolean, strength: Float): Modifier {
    val highlight = (if (dark) 0.42f else 0.95f) * strength
    return this
        .background(
            Brush.verticalGradient(
                listOf(Color.White.copy(alpha = 0.08f * strength), Color.Transparent),
            ),
        )
        .drawWithContent {
            drawContent()
            // Linha de luz no topo, mais forte no centro: o "reflexo" do vidro.
            val y = 0.75.dp.toPx()
            drawLine(
                Brush.horizontalGradient(
                    listOf(Color.Transparent, Color.White.copy(alpha = highlight * 0.9f), Color.Transparent),
                    startX = size.width * 0.08f,
                    endX = size.width * 0.92f,
                ),
                start = Offset(size.width * 0.08f, y),
                end = Offset(size.width * 0.92f, y),
                strokeWidth = 1.dp.toPx(),
            )
        }
        .border(
            0.75.dp,
            Brush.linearGradient(
                listOf(
                    Color.White.copy(alpha = highlight),
                    Color.White.copy(alpha = 0.03f),
                    Color.White.copy(alpha = highlight * 0.35f),
                ),
            ),
            shape,
        )
}
