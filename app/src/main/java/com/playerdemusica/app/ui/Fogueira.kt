package com.playerdemusica.app.ui

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.IntSize
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.delay

private const val L = 40
private const val A = 42

private fun cor(hex: Long) = hex.toInt()

private val BAYER = intArrayOf(0, 8, 2, 10, 12, 4, 14, 6, 3, 11, 1, 9, 15, 7, 13, 5)

/** Camadas do fogo, de fora para dentro: cor, altura e largura. */
private val CAMADAS = listOf(
    Triple(cor(0xFF8F1F22), 1.0, 1.0),
    Triple(cor(0xFFE0662F), 0.7, 0.74),
    Triple(cor(0xFFF6C453), 0.42, 0.5),
    Triple(cor(0xFFFFF0C8), 0.2, 0.26),
)

/** Pontas das línguas de fogo: posição, altura e o momento do balanço. */
private val PONTAS = listOf(
    Triple(-0.55, 0.62, 0.0),
    Triple(0.0, 1.0, 2.1),
    Triple(0.5, 0.72, 4.2),
    Triple(-0.2, 0.8, 5.5),
)

/** Número "sorteado" que se repete: o mesmo [n] dá sempre o mesmo resultado. */
private fun acaso(n: Int): Double {
    val s = sin(n * 127.1 + 31.7) * 43758.5453
    return s - floor(s)
}

/** A fogueira em pixel da amostra C: espada cravada, lenha, pedras e luz pontilhada. */
private class Desenho {
    private val pontos = IntArray(L * A)
    private val bitmap = Bitmap.createBitmap(L, A, Bitmap.Config.ARGB_8888)
    val imagem = bitmap.asImageBitmap()

    private fun caixa(cor: Int, x: Int, y: Int, w: Int = 1, h: Int = 1) {
        for (j in y until y + h) {
            for (i in x until x + w) if (i in 0 until L && j in 0 until A) pontos[j * L + i] = cor
        }
    }

    fun pintar(quadro: Int, viva: Boolean) {
        pontos.fill(0)
        luz(viva)
        espada(x = 19, topo = 1, pe = 35)
        chamas(quadro, base = 31, altura = if (viva) 21 else 9)
        lenha(cx = 20, y = 31)
        pedras(y = 37)
        if (viva) faiscas(quadro)
        bitmap.setPixels(pontos, 0, L, 0, 0, L, A)
    }

    private fun luz(viva: Boolean) {
        val forca = if (viva) 0.85f else 0.45f
        for (y in 0 until A) {
            for (x in 0 until L) {
                val f = (1f - hypot(x - 20f, y - 31f) / 23f) * forca
                if (f > (BAYER[(y and 3) * 4 + (x and 3)] + 0.5f) / 16f) caixa(cor(0x42BE5023), x, y)
            }
        }
    }

    private fun espada(x: Int, topo: Int, pe: Int) {
        val ouro = cor(0xFFC9A24E)
        val sombra = cor(0xFF7D5F2A)
        caixa(cor(0xFF1F140C), x - 1, topo, 4, 4)
        caixa(ouro, x - 1, topo + 1, 4, 2)
        caixa(ouro, x, topo, 2, 4)
        caixa(cor(0xFFB32A26), x, topo + 1, 2, 2)
        for (y in topo + 4 until topo + 9) caixa(if (y % 2 == 1) cor(0xFF4A2F1C) else cor(0xFF8A6238), x, y, 2)
        caixa(cor(0xFFF0CF7A), x - 5, topo + 9, 12)
        caixa(ouro, x - 5, topo + 10, 12)
        caixa(sombra, x - 5, topo + 11, 2)
        caixa(sombra, x + 5, topo + 11, 2)
        caixa(ouro, x - 6, topo + 8, 1, 2)
        caixa(ouro, x + 7, topo + 8, 1, 2)
        caixa(cor(0xFFF3F6FA), x, topo + 11, 1, pe - topo - 11)
        caixa(cor(0xFF8E96A3), x + 1, topo + 11, 1, pe - topo - 11)
    }

    private fun chamas(quadro: Int, base: Int, altura: Int) {
        val meiaLargura = 11
        CAMADAS.forEach { (tinta, escala, largura) ->
            for (x in -meiaLargura..meiaLargura) {
                var h = 0.0
                PONTAS.forEach { (posicao, alta, fase) ->
                    val balanco = sin(quadro * 0.55 + fase) * 1.4
                    val d = abs(x - (posicao * meiaLargura * largura + balanco * escala)) /
                        (meiaLargura * 0.55 * largura)
                    val pulso = 0.82 + 0.18 * sin(quadro * 0.9 + fase * 2)
                    if (d < 1) h = max(h, altura * alta * pulso * escala * (1 - d).pow(0.85))
                }
                val borda = 1 - (abs(x) / (meiaLargura + 1.0)).pow(2)
                val alto = max(h, altura * 0.22 * escala * borda).roundToInt()
                if (alto > 0 && abs(x) <= meiaLargura * largura + 1) caixa(tinta, 20 + x, base - alto, 1, alto)
            }
        }
    }

    private fun lenha(cx: Int, y: Int) {
        fun tora(x0: Int, direcao: Int) {
            for (i in 0 until 22) {
                val x = x0 + i * direcao
                val alto = y + (i * 0.18).roundToInt()
                caixa(cor(0xFF1F120B), x, alto - 1, 1, 5)
                caixa(cor(0xFF5A3D24), x, alto, 1, 3)
                caixa(cor(0xFF8A5F38), x, alto)
            }
            caixa(cor(0xFFB08456), x0, y, 2, 3)
            caixa(cor(0xFF5A3D24), x0, y + 1)
        }
        tora(cx - 13, 1)
        tora(cx + 12, -1)
    }

    private fun pedras(y: Int) {
        // Começo, quanto desce e largura de cada pedra.
        listOf(Triple(3, 0, 7), Triple(10, 2, 8), Triple(18, 3, 9), Triple(27, 2, 8), Triple(35, 0, 7))
            .forEach { (x, desce, w) ->
                caixa(cor(0xFF15101A), x, y + desce - 1, w, 5)
                caixa(cor(0xFF3B3542), x + 1, y + desce, w - 2, 3)
                caixa(cor(0xFF6A6372), x + 1, y + desce, w - 3)
                caixa(cor(0xFFA0632F), x + 2, y + desce - 1, w - 5)
            }
    }

    private fun faiscas(quadro: Int) {
        for (i in 0 until 8) {
            val v = (quadro * (0.035 + acaso(i) * 0.04) + acaso(i + 9)) % 1.0
            caixa(
                if (v < 0.5) cor(0xFFF6C453) else cor(0xFFE0662F),
                (20 + (acaso(i + 3) - 0.5) * 26 + sin(quadro * 0.3 + i) * 2).roundToInt(),
                (29 - v * 29 * 0.9).roundToInt(),
            )
        }
    }
}

/**
 * A fogueira do mini player. [viva] é o fogo alto de quando há música;
 * [mexe] liga a animação, que para com o app fora de vista ou com movimento reduzido.
 */
@Composable
internal fun Fogueira(viva: Boolean, mexe: Boolean, modifier: Modifier) {
    var quadro by remember { mutableIntStateOf(0) }
    val desenho = remember { Desenho() }
    LaunchedEffect(mexe) {
        while (mexe) {
            delay(110)
            quadro++
        }
    }
    Canvas(modifier) {
        desenho.pintar(quadro, viva)
        drawImage(
            desenho.imagem,
            dstSize = IntSize(size.width.toInt(), size.height.toInt()),
            filterQuality = FilterQuality.None,
        )
    }
}
