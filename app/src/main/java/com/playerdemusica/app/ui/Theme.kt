package com.playerdemusica.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Night = Color(0xFF0B0E1F)
val Violet = Color(0xFF9D8CFF)
val Amber = Color(0xFFFFC46B)

private val Colors = darkColorScheme(
    primary = Violet,
    secondary = Amber,
    background = Night,
    surface = Night,
    onSurface = Color(0xFFF1EFFF),
    onSurfaceVariant = Color(0xFFB9B6D3),
)

@Composable
fun PlayerTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Colors, content = content)
}
