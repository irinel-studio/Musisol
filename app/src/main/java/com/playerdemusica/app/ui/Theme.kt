package com.playerdemusica.app.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.playerdemusica.app.data.ThemeMode

val Night = Color(0xFF0B0E1F)
val Mist = Color(0xFFF2F0FA)
val Violet = Color(0xFF9D8CFF)
val Amber = Color(0xFFFFC46B)

private val DarkColors = darkColorScheme(
    primary = Violet,
    secondary = Amber,
    background = Night,
    surface = Night,
    surfaceVariant = Color(0xFF262B52),
    onSurface = Color(0xFFF1EFFF),
    onSurfaceVariant = Color(0xFFB9B6D3),
)

private val LightColors = lightColorScheme(
    primary = Color(0xFF5B45D6),
    secondary = Color(0xFFB7791F),
    background = Mist,
    surface = Mist,
    surfaceVariant = Color(0xFFE1DDF5),
    onSurface = Color(0xFF15132B),
    onSurfaceVariant = Color(0xFF55516F),
)

val LocalIsDark = staticCompositionLocalOf { true }

@Composable
fun isDark(mode: ThemeMode): Boolean = when (mode) {
    ThemeMode.Dark -> true
    ThemeMode.Light -> false
    ThemeMode.System -> isSystemInDarkTheme()
}

@Composable
fun PlayerTheme(dark: Boolean, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalIsDark provides dark) {
        MaterialTheme(colorScheme = if (dark) DarkColors else LightColors, content = content)
    }
}
