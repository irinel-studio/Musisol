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
    // Tinta quente: o vidro herda o tom do céu ao entardecer.
    val tint = if (dark) Color(0xFF1E1228) else Color(0xFFFFF8F0)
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
    val fill = Color.White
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

/** Branco aquecido: o reflexo do vidro vem do sol, então puxa para o âmbar. */
private val SunlitWhite = Color(0xFFFFF1DC)

private fun Modifier.glassFinish(shape: Shape, dark: Boolean, strength: Float): Modifier {
    val highlight = (if (dark) 0.5f else 0.95f) * strength
    return this
        .drawWithContent {
            // Luz entrando pelo canto de cima, do lado do sol (direita).
            val glow = size.maxDimension
            drawRect(
                Brush.radialGradient(
                    listOf(SunlitWhite.copy(alpha = 0.13f * strength), Color.Transparent),
                    center = Offset(size.width * 0.8f, 0f),
                    radius = glow,
                ),
            )
            // Brilho que desce do topo e some na metade: a superfície parece lisa e curva.
            drawRect(
                Brush.verticalGradient(
                    listOf(SunlitWhite.copy(alpha = (if (dark) 0.1f else 0.3f) * strength), Color.Transparent),
                    endY = size.height * 0.5f,
                ),
            )
            drawContent()
            // Linha especular no topo: o brilho da borda do vidro.
            val top = 0.75.dp.toPx()
            drawLine(
                Brush.horizontalGradient(
                    listOf(Color.Transparent, SunlitWhite.copy(alpha = highlight), Color.Transparent),
                    startX = size.width * 0.06f,
                    endX = size.width * 0.94f,
                ),
                start = Offset(size.width * 0.06f, top),
                end = Offset(size.width * 0.94f, top),
                strokeWidth = 1.dp.toPx(),
            )
            // Sombra fina na base: dá espessura, como uma lâmina de vidro.
            val bottom = size.height - 0.75.dp.toPx()
            drawLine(
                Brush.horizontalGradient(
                    listOf(
                        Color.Transparent,
                        Color.Black.copy(alpha = (if (dark) 0.35f else 0.12f) * strength),
                        Color.Transparent,
                    ),
                    startX = size.width * 0.1f,
                    endX = size.width * 0.9f,
                ),
                start = Offset(size.width * 0.1f, bottom),
                end = Offset(size.width * 0.9f, bottom),
                strokeWidth = 1.dp.toPx(),
            )
        }
        .border(
            0.75.dp,
            // Borda mais clara no canto voltado para o sol e quase sumindo no oposto.
            Brush.linearGradient(
                listOf(
                    SunlitWhite.copy(alpha = highlight * 0.45f),
                    Color.White.copy(alpha = 0.03f),
                    SunlitWhite.copy(alpha = highlight),
                ),
                start = Offset(0f, Float.POSITIVE_INFINITY),
                end = Offset(Float.POSITIVE_INFINITY, 0f),
            ),
            shape,
        )
}
