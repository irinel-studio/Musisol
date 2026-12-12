package com.playerdemusica.app.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Destaque padrão quando a música não tem capa. */
val Ember = Color(0xFFB9954A)

/** Raios: o livro tem cantos quase retos. */
object Radii {
    val row = 2.dp
    val card = 3.dp
    val bar = 4.dp
    val pill = 3.dp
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

private val Noite = darkColorScheme(
    primary = Grimorio.OuroClaro,
    onPrimary = Grimorio.Noite,
    secondary = Grimorio.Ouro,
    background = Grimorio.Noite,
    surface = Grimorio.Noite,
    surfaceVariant = Color(0xFF221D24),
    onSurface = Grimorio.Osso,
    onSurfaceVariant = Grimorio.Cinza,
    outline = Color(0x55D9B45C),
)

private val Papel = lightColorScheme(
    primary = Grimorio.Rubrica,
    onPrimary = Color(0xFFF3E6C4),
    secondary = Color(0xFF6B4A17),
    background = Color(0xFFD9C295),
    surface = Color(0xFFD9C295),
    surfaceVariant = Color(0xFFE4D0A0),
    surfaceContainer = Color(0xFFE4D0A0),
    surfaceContainerHigh = Color(0xFFE4D0A0),
    surfaceContainerHighest = Color(0xFFD2B985),
    onSurface = Grimorio.Tinta,
    onSurfaceVariant = Grimorio.TintaFraca,
    outline = Color(0x802A190E),
)

private val Letras = Typography().let { base ->
    fun titulo(estilo: TextStyle, tamanho: Int) =
        estilo.copy(fontFamily = Titulo, fontWeight = FontWeight.Bold, fontSize = tamanho.sp, letterSpacing = 0.sp)
    fun texto(estilo: TextStyle, tamanho: Int, peso: FontWeight = FontWeight.Normal) =
        estilo.copy(fontFamily = Texto, fontWeight = peso, fontSize = tamanho.sp, letterSpacing = 0.sp)
    base.copy(
        displaySmall = titulo(base.displaySmall, 30),
        headlineLarge = titulo(base.headlineLarge, 26),
        headlineMedium = titulo(base.headlineMedium, 24),
        headlineSmall = titulo(base.headlineSmall, 22),
        titleLarge = titulo(base.titleLarge, 18),
        titleMedium = texto(base.titleMedium, 18, FontWeight.Bold),
        titleSmall = texto(base.titleSmall, 16, FontWeight.Bold),
        bodyLarge = texto(base.bodyLarge, 18),
        bodyMedium = texto(base.bodyMedium, 16),
        bodySmall = texto(base.bodySmall, 14),
        labelLarge = titulo(base.labelLarge, 13),
        labelMedium = texto(base.labelMedium, 14).copy(fontFeatureSettings = "tnum"),
        labelSmall = texto(base.labelSmall, 12).copy(fontFeatureSettings = "tnum"),
    )
}

/** Cores da capa atual, para destaques que acompanham a música. */
val LocalArtColors = compositionLocalOf { ArtColors(Ember, Color(0xFFD9B98C), Color(0xFF8A7F72)) }

/** [dark] é a noite do player; sem ele, o pergaminho do livro. */
@Composable
fun PlayerTheme(dark: Boolean, content: @Composable () -> Unit) {
    val cores = if (dark) Noite else Papel
    MaterialTheme(colorScheme = cores, typography = Letras) {
        CompositionLocalProvider(LocalContentColor provides cores.onSurface, content = content)
    }
}
