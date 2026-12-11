package com.playerdemusica.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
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

private val GlassTint = Color(0xFF1A1F3D)

/** Superfície de vidro: desfoca o que está atrás e ganha reflexo nas bordas. */
@Composable
fun Modifier.glass(haze: HazeState, shape: Shape): Modifier {
    val style = remember {
        HazeBlurStyle {
            blurRadius(24.dp)
            colorEffects(listOf(HazeColorEffect.tint(GlassTint.copy(alpha = 0.55f))))
            fallbackColorEffect(HazeColorEffect.tint(GlassTint.copy(alpha = 0.92f)))
        }
    }
    return this
        .clip(shape)
        .hazeBlur(input = HazeInput.Backdrop(haze), style = style)
        .background(
            Brush.verticalGradient(
                listOf(Color.White.copy(alpha = 0.10f), Color.White.copy(alpha = 0.02f)),
            ),
        )
        .border(
            1.dp,
            Brush.linearGradient(
                listOf(
                    Color.White.copy(alpha = 0.45f),
                    Color.White.copy(alpha = 0.04f),
                    Color.White.copy(alpha = 0.18f),
                ),
            ),
            shape,
        )
}

/** Fundo com manchas de luz. A cor principal acompanha a capa atual. */
fun Modifier.aurora(accent: () -> Color): Modifier = this
    .background(Night)
    .drawBehind {
        fun glow(color: Color, center: Offset, radius: Float) {
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(color, Color.Transparent),
                    center = center,
                    radius = radius,
                ),
                radius = radius,
                center = center,
            )
        }
        glow(accent().copy(alpha = 0.42f), Offset(0f, size.height * 0.08f), size.width)
        glow(Violet.copy(alpha = 0.22f), Offset(size.width, size.height * 0.55f), size.width * 0.9f)
        glow(Amber.copy(alpha = 0.16f), Offset(size.width * 0.2f, size.height), size.width * 0.8f)
    }
