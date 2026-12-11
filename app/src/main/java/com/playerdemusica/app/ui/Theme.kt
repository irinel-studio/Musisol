package com.playerdemusica.app.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.playerdemusica.app.data.ThemeMode

val Night = Color(0xFF07091A)
val Mist = Color(0xFFF2F0FA)
val Violet = Color(0xFFA594FF)
val Amber = Color(0xFFFFC46B)

/** Raios concêntricos: externo = interno + espaçamento. */
object Radii {
    val inner = 16.dp
    val card = 24.dp
    val row = 14.dp
    val bar = 32.dp
    val pill = 50.dp
}

/** Molas usadas em todo o app. */
object Motion3 {
    fun <T> snappy() = spring<T>(dampingRatio = 0.75f, stiffness = 600f)
    fun <T> gentle() = spring<T>(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow)
    fun <T> bouncy() = spring<T>(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow)
}

/** Números que mudam sem empurrar o layout. */
val Tabular = TextStyle(fontFeatureSettings = "tnum")

private val DarkColors = darkColorScheme(
    primary = Violet,
    onPrimary = Color(0xFF120B3A),
    secondary = Amber,
    background = Night,
    surface = Night,
    surfaceVariant = Color(0xFF1E2244),
    onSurface = Color(0xFFF4F2FF),
    onSurfaceVariant = Color(0xFFA9A6C8),
    outline = Color(0x33FFFFFF),
)

private val LightColors = lightColorScheme(
    primary = Color(0xFF5B45D6),
    onPrimary = Color.White,
    secondary = Color(0xFFB7791F),
    background = Mist,
    surface = Mist,
    surfaceVariant = Color(0xFFE4E0F7),
    onSurface = Color(0xFF14122A),
    onSurfaceVariant = Color(0xFF5A5675),
    outline = Color(0x22000000),
)

private val AppTypography = Typography().let { base ->
    base.copy(
        displaySmall = base.displaySmall.copy(
            fontSize = 34.sp,
            lineHeight = 40.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.8).sp,
        ),
        headlineMedium = base.headlineMedium.copy(
            fontSize = 28.sp,
            lineHeight = 34.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.5).sp,
        ),
        headlineSmall = base.headlineSmall.copy(
            fontSize = 24.sp,
            lineHeight = 30.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.4).sp,
        ),
        titleLarge = base.titleLarge.copy(fontSize = 20.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.2).sp),
        titleMedium = base.titleMedium.copy(fontSize = 16.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.sp),
        bodyLarge = base.bodyLarge.copy(fontSize = 16.sp, letterSpacing = 0.sp),
        bodyMedium = base.bodyMedium.copy(fontSize = 14.5.sp, letterSpacing = 0.sp),
        bodySmall = base.bodySmall.copy(fontSize = 13.sp, letterSpacing = 0.sp),
        labelLarge = base.labelLarge.copy(fontSize = 14.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.sp),
        labelMedium = base.labelMedium.copy(fontSize = 12.5.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.1.sp),
        labelSmall = base.labelSmall.copy(fontSize = 11.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.2.sp),
    )
}

val LocalIsDark = staticCompositionLocalOf { true }

/** Cores da capa atual, para destaques que acompanham a música. */
val LocalArtColors = compositionLocalOf { ArtColors(Violet, Color(0xFF3B5BDB), Amber) }

@Composable
fun isDark(mode: ThemeMode): Boolean = when (mode) {
    ThemeMode.Dark -> true
    ThemeMode.Light -> false
    ThemeMode.System -> isSystemInDarkTheme()
}

@Composable
fun PlayerTheme(dark: Boolean, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalIsDark provides dark) {
        MaterialTheme(
            colorScheme = if (dark) DarkColors else LightColors,
            typography = AppTypography,
            content = content,
        )
    }
}
