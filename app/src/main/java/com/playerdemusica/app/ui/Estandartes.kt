package com.playerdemusica.app.ui

import android.graphics.Bitmap
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.roundToInt

// Os estandartes no alto do livro, como no modelo B de docs/mockups/fitas.html.

/** Largura da grade; a altura muda entre o estandarte solto e o escolhido. */
private const val LARGURA = 30
private const val SOLTO = 44
private const val ESCOLHIDO = 52

/** Altura da área dos estandartes: o escolhido inteiro, na largura máxima. */
internal val AlturaEstandartes = 100.dp

private fun cor(hex: Long) = hex.toInt()

private val PONTILHADO = intArrayOf(0, 8, 2, 10, 12, 4, 14, 6, 3, 11, 1, 9, 15, 7, 13, 5)

private fun pontilha(x: Int, y: Int, forca: Float) = forca > (PONTILHADO[(y and 3) * 4 + (x and 3)] + 0.5f) / 16f

/** Pano de cada capítulo: base, lado iluminado e lado na sombra. */
private fun tecido(fita: Fita): Triple<Int, Int, Int> = when (fita) {
    Fita.Cancoes -> Triple(cor(0xFF7D1C18), cor(0xFFA8322A), cor(0xFF4E0F0D))
    Fita.Albuns -> Triple(cor(0xFF23463A), cor(0xFF356B56), cor(0xFF122A22))
    Fita.Artistas -> Triple(cor(0xFF243561), cor(0xFF38508C), cor(0xFF141D3A))
    Fita.Listas -> Triple(cor(0xFF6B4A17), cor(0xFF946A25), cor(0xFF3F2B0C))
    Fita.Pastas -> Triple(cor(0xFF4A2550), cor(0xFF6F3A77), cor(0xFF2B1430))
}

/** O desenho de cada capítulo: nota, disco, pessoa, pergaminho e pasta. */
private fun desenho(fita: Fita): List<String> = when (fita) {
    Fita.Cancoes -> listOf(
        ".....WWWWWW", ".....WWWWWW", ".....W....W", ".....W....W", ".....W....W",
        ".....W....W", "..WWWW.WWWW", ".WWWWWWWWWW", ".WWWW..WWWW", "..WW....WW.",
    )
    Fita.Albuns -> listOf(
        "...WWWWW...", "..WWWWWWW..", ".WWKKKKKWW.", "WWKKWWWKKWW", "WWKKWRWKKWW",
        "WWKKWWWKKWW", ".WWKKKKKWW.", "..WWWWWWW..", "...WWWWW...",
    )
    Fita.Artistas -> listOf(
        "....WWW....", "...WWWWW...", "...WWWWW...", "...WWWWW...", "....WWW....",
        "..WWWWWWW..", ".WWWWWWWWW.", "WWWWWWWWWWW", "WWWWWWWWWWW",
    )
    Fita.Listas -> listOf(
        ".WWWWWWWWW.", "WKWWWWWWWKW", ".WWWWWWWWW.", "..WKKKKKW..", "..WWWWWWW..",
        "..WKKKKKW..", "..WWWWWWW..", ".WWWWWWWWW.", "WKWWWWWWWKW", ".WWWWWWWWW.",
    )
    Fita.Pastas -> listOf(
        ".WWWW......", "WWWWWW.....", "WWWWWWWWWWW", "WKKKKKKKKKW", "WWWWWWWWWWW",
        "WWWWWWWWWWW", "WWWWWWWWWWW", "WWWWWWWWWWW", ".WWWWWWWWW.",
    )
}

/** Um estandarte de [altura] pontos: lança, argolas, pano de ponta em V e o desenho. */
private fun pintar(fita: Fita, altura: Int, escolhida: Boolean): Bitmap {
    val pontos = IntArray(LARGURA * altura)
    fun caixa(tinta: Int, x: Int, y: Int, w: Int = 1, h: Int = 1) {
        for (j in y until y + h) {
            for (i in x until x + w) if (i in 0 until LARGURA && j in 0 until altura) pontos[j * LARGURA + i] = tinta
        }
    }

    val (base, claro, escuro) = tecido(fita)
    val contorno = cor(0xFF140C08)
    val ouro = cor(0xFFC9A24E)
    val ouroClaro = cor(0xFFF0CF7A)
    val ouroEscuro = cor(0xFF7D5F2A)

    // Pano, mais curto no meio para fazer a ponta em V.
    for (x in 2..27) {
        val fim = altura - 1 - max(0, (6f - abs(x - 14f) * 6f / 12.5f).roundToInt())
        for (y in 4 until fim) {
            var tinta = base
            if (x < 6 && pontilha(x, y, (6 - x) / 4f)) tinta = claro
            if (x > 19 && pontilha(x, y, (x - 19) / 8f)) tinta = escuro
            caixa(tinta, x, y)
        }
        caixa(contorno, x, fim)
    }
    caixa(contorno, 2, 4, 1, altura - 5)
    caixa(contorno, 27, 4, 1, altura - 5)
    // Barra dourada, argolas e lança.
    caixa(ouro, 2, 7, 26)
    caixa(ouroEscuro, 2, 8, 26)
    listOf(6, 21).forEach { x ->
        caixa(contorno, x, 0, 4, 6)
        caixa(ouro, x + 1, 1, 2, 4)
    }
    caixa(ouroEscuro, 0, 2, LARGURA, 2)
    caixa(ouroClaro, 0, 2, LARGURA)
    // O escolhido ganha luz de brasa e borda dourada.
    if (escolhida) {
        for (y in 9 until altura - 8) {
            for (x in 3 until 27) {
                if (pontilha(x, y, (1f - hypot(x - 14.5f, y - 17f) / 15f) * 0.55f)) caixa(cor(0xFFD9772F), x, y)
            }
        }
        caixa(ouroClaro, 2, 9, 1, altura - 10)
        caixa(ouroClaro, 27, 9, 1, altura - 10)
    }

    val linhas = desenho(fita)
    fun icone(dx: Int, dy: Int, unica: Int?) {
        linhas.forEachIndexed { y, linha ->
            linha.forEachIndexed { x, letra ->
                if (letra != '.') {
                    val tinta = unica ?: when (letra) {
                        'W' -> if (escolhida) cor(0xFFFFF0C8) else cor(0xFFD9C69A)
                        'R' -> cor(0xFFB32A26)
                        else -> cor(0xFF2A190E)
                    }
                    caixa(tinta, 9 + x + dx, 12 + y + dy)
                }
            }
        }
    }
    icone(1, 1, contorno)
    icone(0, 0, null)

    return Bitmap.createBitmap(pontos, LARGURA, altura, Bitmap.Config.ARGB_8888)
}

/** Estandartes pendurados no alto do livro: tocar num deles folheia até o capítulo. */
@Composable
internal fun Estandartes(escolhida: Int, onEscolher: (Int) -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(start = 26.dp, end = 18.dp).height(AlturaEstandartes),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Fita.entries.forEachIndexed { i, fita ->
            val ativa = i == escolhida
            val animada by animateIntAsState(if (ativa) ESCOLHIDO else SOLTO, Motion3.bouncy(), label = "estandarte")
            val linhas = animada.coerceAtLeast(SOLTO - 2)
            val bitmap = remember(fita, linhas, ativa) { pintar(fita, linhas, ativa).asImageBitmap() }
            Box(Modifier.weight(1f), contentAlignment = Alignment.TopCenter) {
                BoxWithConstraints(
                    Modifier
                        .semantics { this.selected = ativa }
                        .pressable({ onEscolher(i) }, label = fita.rotulo, role = Role.Tab, haptic = true)
                        .widthIn(max = 56.dp)
                        .fillMaxWidth()
                        .aspectRatio(LARGURA.toFloat() / linhas),
                ) {
                    val ponto = maxWidth / LARGURA
                    Canvas(Modifier.matchParentSize()) {
                        drawImage(
                            bitmap,
                            dstSize = IntSize(size.width.toInt(), size.height.toInt()),
                            filterQuality = FilterQuality.None,
                        )
                    }
                    Text(
                        fita.rotulo,
                        Modifier.fillMaxWidth().padding(top = ponto * (linhas - 18)),
                        style = TextStyle(
                            fontFamily = Titulo,
                            fontSize = 10.sp,
                            color = if (ativa) Color(0xFFF0CF7A) else Color(0xFFF3E6C4),
                            shadow = Shadow(Color.Black, Offset(0f, 2f)),
                        ),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }
    }
}
