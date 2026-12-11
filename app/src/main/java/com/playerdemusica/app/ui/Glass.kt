package com.playerdemusica.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Brush
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect
import dev.chrisbanes.haze.blur.hazeBlur
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeState

/** Estado do desfoque; mantido para as telas que ainda o repassam. */
val LocalHaze = staticCompositionLocalOf<HazeState?> { null }

/**
 * Vidro de verdade para o que flutua (barra, mini player): desfoca o conteúdo que passa atrás,
 * com uma película leve e um fio de luz na borda. Sem linha escura na base, sem brilho pintado.
 */
@Composable
fun Modifier.glass(haze: HazeState, shape: Shape): Modifier {
    val dark = LocalIsDark.current
    val tint = if (dark) Color(0xFF1D1A17) else Color(0xFFFCF9F3)
    val style = remember(dark) {
        HazeBlurStyle {
            blurRadius(24.dp)
            colorEffects(listOf(HazeColorEffect.tint(tint.copy(alpha = if (dark) 0.55f else 0.6f))))
            fallbackColorEffect(HazeColorEffect.tint(tint.copy(alpha = 0.95f)))
        }
    }
    return this
        .clip(shape)
        .hazeBlur(input = HazeInput.Backdrop(haze), style = style)
        .border(1.dp, rim(dark), shape)
}

/** Vidro dentro do conteúdo (botões redondos, cartões): película translúcida com fio de luz. */
@Composable
fun Modifier.frost(shape: Shape, strength: Float = 1f): Modifier {
    val dark = LocalIsDark.current
    val fill = if (dark) Color.White.copy(alpha = 0.08f * strength) else Color.White.copy(alpha = 0.6f * strength)
    return this
        .clip(shape)
        .background(fill)
        .border(1.dp, rim(dark), shape)
}

/** Fio de luz: mais claro no topo, quase some embaixo. Nunca escuro. */
private fun rim(dark: Boolean): Brush = Brush.verticalGradient(
    listOf(
        Color.White.copy(alpha = if (dark) 0.28f else 0.9f),
        Color.White.copy(alpha = if (dark) 0.06f else 0.25f),
    ),
)
