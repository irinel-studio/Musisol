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
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.IntSize
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

// As espadas e o escudo em pixel, como na amostra B de docs/mockups/botoes.html.

private fun cor(hex: Long) = hex.toInt()

private val PONTILHADO = intArrayOf(0, 8, 2, 10, 12, 4, 14, 6, 3, 11, 1, 9, 15, 7, 13, 5)

private fun pontilha(x: Int, y: Int, forca: Float) = forca > (PONTILHADO[(y and 3) * 4 + (x and 3)] + 0.5f) / 16f

/** Grade de pontos; zero é vazio. */
private class Grade(val largura: Int, val altura: Int) {
    val pontos = IntArray(largura * altura)

    fun caixa(cor: Int, x: Int, y: Int, w: Int = 1, h: Int = 1) {
        for (j in y until y + h) {
            for (i in x until x + w) if (i in 0 until largura && j in 0 until altura) pontos[j * largura + i] = cor
        }
    }

    private fun cheio(x: Int, y: Int) = x in 0 until largura && y in 0 until altura && pontos[y * largura + x] != 0

    /** Os pontos com uma linha escura em volta do desenho. */
    fun contornada(): IntArray {
        val saida = pontos.copyOf()
        for (y in 0 until altura) {
            for (x in 0 until largura) {
                if (!cheio(x, y) && (cheio(x + 1, y) || cheio(x - 1, y) || cheio(x, y + 1) || cheio(x, y - 1))) {
                    saida[y * largura + x] = cor(0xFF140C08)
                }
            }
        }
        return saida
    }
}

private const val ESPADA_L = 60
private const val ESPADA_A = 32

/** Espada apontando para a direita: pomo com rubi, couro, guarda e lâmina com runas. */
private fun desenharEspada(): Grade {
    val g = Grade(ESPADA_L, ESPADA_A)
    val meio = 16
    val ouro = cor(0xFFC9A24E)
    val claro = cor(0xFFF0CF7A)
    val sombra = cor(0xFF7D5F2A)
    val rubi = cor(0xFFB32A26)
    val reflexo = cor(0xFFFF8A70)
    // Pomo redondo.
    for (y in -5..5) {
        for (x in -4..4) {
            if (x * x * 1.3f + y * y <= 24f) g.caixa(if (y < -1) claro else if (y < 3) ouro else sombra, 5 + x, meio + y)
        }
    }
    g.caixa(rubi, 4, meio - 1, 3, 3)
    g.caixa(reflexo, 4, meio - 1)
    // Punho enrolado em couro.
    for (x in 10 until 20) {
        for (y in meio - 3 until meio + 3) g.caixa(if ((x + y) % 4 < 2) cor(0xFF8A6238) else cor(0xFF4A2F1C), x, y)
    }
    g.caixa(ouro, 9, meio - 4, 2, 8)
    // Guarda com as pontas viradas para a lâmina.
    g.caixa(ouro, 20, 4, 4, 24)
    g.caixa(claro, 20, 4, 1, 24)
    g.caixa(sombra, 23, 4, 1, 24)
    listOf(4 to 1, 27 to -1).forEach { (y, lado) ->
        g.caixa(ouro, 24, y, 3, 2)
        g.caixa(claro, 27, y - lado, 2, 2)
        g.caixa(ouro, 19, y - lado, 2, 2)
    }
    g.caixa(cor(0xFF1F140C), 20, meio - 3, 4, 6)
    g.caixa(rubi, 21, meio - 2, 2, 4)
    g.caixa(reflexo, 21, meio - 2)
    // Lâmina: fio claro em cima, escuro embaixo, sulco no meio e ponta.
    for (x in 24..58) {
        val metade = if (x <= 47) 5 else max(1, (5 - (x - 47) * 0.42f).roundToInt())
        g.caixa(cor(0xFFDFE4EA), x, meio - metade, 1, metade)
        g.caixa(cor(0xFF8E96A3), x, meio, 1, metade)
        g.caixa(cor(0xFFFFFFFF), x, meio - metade)
        g.caixa(cor(0xFF5F6675), x, meio + metade - 1)
    }
    g.caixa(cor(0xFFAAB1BD), 24, meio - 1, 20)
    g.caixa(cor(0xFF5F6675), 24, meio, 20)
    // Runas.
    val runa = cor(0xFFD9B45C)
    listOf(28, 33, 38).forEach { x ->
        g.caixa(runa, x, meio - 2, 1, 4)
        g.caixa(runa, x + 1, meio - 1)
        g.caixa(runa, x + 2, meio - 2)
    }
    return g
}

private const val ESCUDO_L = 40
private const val ESCUDO_A = 48

/** Escudo vermelho de borda dourada, com o sinal de pausar ou tocar. */
private fun desenharEscudo(tocando: Boolean): IntArray {
    val g = Grade(ESCUDO_L, ESCUDO_A)

    fun metade(y: Int) = if (y < 24) 19 else max(1, (19 - ((y - 23) / 22f).pow(1.6f) * 18).roundToInt())

    for (y in 1 until 46) {
        val m = metade(y)
        g.caixa(if (y < 16) cor(0xFFF0CF7A) else if (y < 32) cor(0xFFC9A24E) else cor(0xFF7D5F2A), 20 - m, y, m * 2)
        if (y >= 4 && m > 4) {
            val i = m - 3
            g.caixa(cor(0xFF8F1F22), 20 - i, y, i)
            g.caixa(cor(0xFF6D1418), 20, y, i)
            for (x in 20 - i until 20 + i) if (pontilha(x, y, (y - 18) / 34f)) g.caixa(cor(0xFF4A0E12), x, y)
        }
    }
    // Filete interno e rebites.
    val filete = cor(0xFF2A0A0C)
    for (y in 4 until 44) {
        val i = metade(y) - 3
        if (i > 1) {
            g.caixa(filete, 20 - i, y)
            g.caixa(filete, 19 + i, y)
        }
    }
    g.caixa(filete, 4, 4, 32)
    listOf(3 to 3, 18 to 2, 34 to 3, 3 to 21, 34 to 21, 18 to 41).forEach { (x, y) ->
        g.caixa(cor(0xFF4A3414), x, y, 3, 3)
        g.caixa(cor(0xFFFFF0C8), x, y)
        g.caixa(cor(0xFFC9A24E), x + 1, y + 1)
    }

    fun sinal(tinta: Int, dx: Int, dy: Int) {
        if (tocando) {
            g.caixa(tinta, 12 + dx, 12 + dy, 6, 18)
            g.caixa(tinta, 22 + dx, 12 + dy, 6, 18)
        } else {
            for (x in 0 until 16) {
                val alto = max(2, (20 - x * 1.2f).roundToInt())
                g.caixa(tinta, 14 + x + dx, 21 - floor(alto / 2f).toInt() + dy, 1, alto)
            }
        }
    }
    sinal(filete, 1, 2)
    sinal(cor(0xFFF3E6C4), 0, 0)
    if (tocando) {
        g.caixa(cor(0xFFFFFFFF), 12, 12, 6)
        g.caixa(cor(0xFFFFFFFF), 22, 12, 6)
        g.caixa(cor(0xFFB9A98A), 17, 13, 1, 17)
        g.caixa(cor(0xFFB9A98A), 27, 13, 1, 17)
    }

    val saida = g.contornada()
    // Luz de brasa em volta, enquanto toca.
    if (tocando) {
        for (y in 0 until ESCUDO_A) {
            for (x in 0 until ESCUDO_L) {
                val i = y * ESCUDO_L + x
                if (saida[i] == 0 && pontilha(x, y, (1f - hypot(x - 19.5f, y - 22f) / 30f) * 0.8f)) saida[i] = cor(0x52BE5023)
            }
        }
    }
    return saida
}

private fun DrawScope.ampliar(bitmap: Bitmap) {
    drawImage(
        bitmap.asImageBitmap(),
        dstSize = IntSize(size.width.toInt(), size.height.toInt()),
        filterQuality = FilterQuality.None,
    )
}

/** Escudo que toca e pausa. */
@Composable
internal fun Escudo(tocando: Boolean, modifier: Modifier) {
    val bitmap = remember(tocando) {
        Bitmap.createBitmap(desenharEscudo(tocando), ESCUDO_L, ESCUDO_A, Bitmap.Config.ARGB_8888)
    }
    Canvas(modifier) { ampliar(bitmap) }
}

/** Espada apontando para a direita; um brilho corre pela lâmina enquanto há música à vista. */
@Composable
internal fun Espada(tocando: Boolean, modifier: Modifier) {
    val lifecycle by LocalLifecycleOwner.current.lifecycle.currentStateFlow.collectAsStateWithLifecycle()
    val brilha = tocando && lifecycle.isAtLeast(Lifecycle.State.RESUMED) && !LocalMotionReduced.current
    var quadro by remember { mutableIntStateOf(0) }
    LaunchedEffect(brilha) {
        while (brilha) {
            delay(90)
            quadro++
        }
    }
    val base = remember { desenharEspada() }
    val contornada = remember { base.contornada() }
    val pontos = remember { IntArray(ESPADA_L * ESPADA_A) }
    val bitmap = remember { Bitmap.createBitmap(ESPADA_L, ESPADA_A, Bitmap.Config.ARGB_8888) }
    Canvas(modifier) {
        contornada.copyInto(pontos)
        val inicio = 24 + quadro % 40
        if (brilha && inicio < 54) {
            for (i in 0 until 8) {
                val y = 12 + i
                for (x in inicio + i / 2..inicio + i / 2 + 1) {
                    if (x < ESPADA_L && base.pontos[y * ESPADA_L + x] != 0) pontos[y * ESPADA_L + x] = cor(0xFFFFFFFF)
                }
            }
        }
        bitmap.setPixels(pontos, 0, ESPADA_L, 0, 0, ESPADA_L, ESPADA_A)
        ampliar(bitmap)
    }
}
