package com.playerdemusica.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect
import dev.chrisbanes.haze.blur.hazeBlur

/** Superfície de vidro: desfoca o que está atrás e ganha reflexo nas bordas. */
@Composable
fun Modifier.glass(haze: HazeState, shape: Shape): Modifier {
    val dark = LocalIsDark.current
    val tint = if (dark) Color(0xFF1A1F3D) else Color(0xFFFFFFFF)
    val style = remember(dark) {
        HazeBlurStyle {
            blurRadius(24.dp)
            colorEffects(listOf(HazeColorEffect.tint(tint.copy(alpha = if (dark) 0.55f else 0.5f))))
            fallbackColorEffect(HazeColorEffect.tint(tint.copy(alpha = 0.92f)))
        }
    }
    val highlight = if (dark) 0.45f else 0.9f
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
            // Reflexo de luz mais forte no canto superior esquerdo.
            Brush.linearGradient(
                listOf(
                    Color.White.copy(alpha = highlight),
                    Color.White.copy(alpha = 0.04f),
                    Color.White.copy(alpha = highlight * 0.4f),
                ),
            ),
            shape,
        )
}
