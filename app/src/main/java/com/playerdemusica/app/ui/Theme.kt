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
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import com.playerdemusica.app.R
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.playerdemusica.app.data.ThemeMode

val Night = Color(0xFF141210)
val Mist = Color(0xFFF5F0E6)
val Ember = Color(0xFFEE9B4D)
val Terracotta = Color(0xFFB8461B)
val Amber = Ember

private fun newsreader(weight: Int) = Font(
    R.font.newsreader,
    FontWeight(weight),
    variationSettings = FontVariation.Settings(
        FontVariation.weight(weight),
        FontVariation.Setting("opsz", 32f),
    ),
)

/** Serifa dos títulos: Newsreader (licença OFL, em docs/OFL-Newsreader.txt). */
val SerifFamily = FontFamily(newsreader(400), newsreader(500), newsreader(600), newsreader(700))

/** Raios concêntricos: externo = interno + espaçamento. Use [inside] para o raio de dentro. */
object Radii {
    val inner = 10.dp
    val card = 16.dp
    val row = 10.dp
    val bar = 22.dp
    val pill = 50.dp

    /** Raio do elemento interno que fica a [gap] da borda de um contorno de raio [outer]. */
    fun inside(outer: Dp, gap: Dp): Dp = (outer - gap).coerceAtLeast(0.dp)
}

/** Molas usadas em todo o app. */
object Motion3 {
    fun <T> snappy() = spring<T>(dampingRatio = 0.75f, stiffness = 600f)
    fun <T> gentle() = spring<T>(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow)
    fun <T> bouncy() = spring<T>(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow)

    /** Troca rápida sem oscilar: fades e ícones que mudam de estado. */
    fun <T> quick() = spring<T>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium)
}

/** Números que mudam sem empurrar o layout. Use com `style.merge(Tabular)` em contagens e tempos. */
val Tabular = TextStyle(fontFeatureSettings = "tnum")

private val DarkColors = darkColorScheme(
    primary = Ember,
    onPrimary = Color(0xFF2A1400),
    secondary = Color(0xFFD9B98C),
    background = Night,
    surface = Night,
    surfaceVariant = Color(0xFF26221E),
    onSurface = Color(0xFFF3ECE1),
    onSurfaceVariant = Color(0xFFA89E92),
    outline = Color(0x24FFFFFF),
)

private val LightColors = lightColorScheme(
    primary = Terracotta,
    onPrimary = Color.White,
    secondary = Color(0xFF7A5A3A),
    background = Mist,
    surface = Mist,
    surfaceVariant = Color(0xFFEAE2D3),
    onSurface = Color(0xFF1C1814),
    onSurfaceVariant = Color(0xFF6B6157),
    outline = Color(0x1F000000),
)

private val AppTypography = Typography().let { base ->
    base.copy(
        displaySmall = base.displaySmall.copy(
            fontFamily = SerifFamily,
            fontSize = 36.sp,
            lineHeight = 42.sp,
            fontWeight = FontWeight.Medium,
            letterSpacing = (-0.6).sp,
        ),
        headlineLarge = base.headlineLarge.copy(
            fontFamily = SerifFamily,
            fontSize = 32.sp,
            lineHeight = 38.sp,
            fontWeight = FontWeight.Medium,
            letterSpacing = (-0.4).sp,
        ),
        headlineMedium = base.headlineMedium.copy(
            fontFamily = SerifFamily,
            fontSize = 28.sp,
            lineHeight = 34.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = (-0.3).sp,
        ),
        headlineSmall = base.headlineSmall.copy(
            fontFamily = SerifFamily,
            fontSize = 24.sp,
            lineHeight = 30.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = (-0.2).sp,
        ),
        titleLarge = base.titleLarge.copy(fontSize = 20.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.2).sp),
        titleMedium = base.titleMedium.copy(fontSize = 16.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.sp),
        bodyLarge = base.bodyLarge.copy(fontSize = 16.sp, letterSpacing = 0.sp),
        bodyMedium = base.bodyMedium.copy(fontSize = 14.5.sp, letterSpacing = 0.sp),
        bodySmall = base.bodySmall.copy(fontSize = 13.sp, letterSpacing = 0.sp),
        labelLarge = base.labelLarge.copy(fontSize = 14.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.sp),
        // Rótulos com contagens e tempos usam algarismos tabulares: não tremem ao mudar.
        labelMedium = base.labelMedium.copy(
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Medium,
            letterSpacing = 0.1.sp,
            fontFeatureSettings = "tnum",
        ),
        labelSmall = base.labelSmall.copy(
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            letterSpacing = 0.2.sp,
            fontFeatureSettings = "tnum",
        ),
    )
}

val LocalIsDark = staticCompositionLocalOf { true }

/** Cores da capa atual, para destaques que acompanham a música. */
val LocalArtColors = compositionLocalOf { ArtColors(Ember, Color(0xFFD9B98C), Color(0xFF8A7F72)) }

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
