package com.playerdemusica.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeState

/** Estado do desfoque; mantido para as telas que ainda o repassam. */
val LocalHaze = staticCompositionLocalOf<HazeState?> { null }

/** Superfícies do app: planas, opacas e separadas por um fio. Sem brilho, sem degradê. */
private fun surfaceColor(dark: Boolean, raised: Boolean): Color = when {
    dark && raised -> Color(0xFF26221E)
    dark -> Color(0xFF1D1A17)
    raised -> Color(0xFFFFFFFF)
    else -> Color(0xFFFCF9F3)
}

private fun hairline(dark: Boolean): Color =
    if (dark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.08f)

/** Barras que flutuam (navegação, mini player): superfície elevada e opaca com fio na borda. */
@Composable
fun Modifier.glass(haze: HazeState, shape: Shape): Modifier {
    val dark = LocalIsDark.current
    return this
        .clip(shape)
        .background(surfaceColor(dark, raised = true))
        .border(1.dp, hairline(dark), shape)
}

/** Cartões e botões dentro do conteúdo: superfície plana, um tom acima do fundo. */
@Composable
fun Modifier.frost(shape: Shape, strength: Float = 1f): Modifier {
    val dark = LocalIsDark.current
    return this
        .clip(shape)
        .background(surfaceColor(dark, raised = false))
        .border(1.dp, hairline(dark), shape)
}
