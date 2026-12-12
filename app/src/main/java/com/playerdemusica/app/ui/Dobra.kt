package com.playerdemusica.app.ui

import androidx.compose.ui.geometry.Offset
import kotlin.math.hypot

/**
 * Geometria da folha que dobra. O canto (largura, cantoY) é levado até `ponto`;
 * a dobra é a linha no meio do caminho entre os dois.
 */
internal class Dobra(
    /** Direção do ponto para o canto, com comprimento 1. */
    val nx: Float,
    val ny: Float,
    /** A dobra é a linha onde x*nx + y*ny == k. */
    val k: Float,
    val distancia: Float,
    private val largura: Float,
    private val altura: Float,
) {
    private fun lado(p: Offset) = p.x * nx + p.y * ny - k

    /** Parte da folha em um lado da dobra: -1 é o que continua deitado, 1 é o que levanta. */
    fun recorte(sinal: Int): List<Offset> {
        val cantos = listOf(Offset(0f, 0f), Offset(largura, 0f), Offset(largura, altura), Offset(0f, altura))
        val saida = ArrayList<Offset>(6)
        cantos.forEachIndexed { i, a ->
            val b = cantos[(i + 1) % cantos.size]
            val da = lado(a) * sinal
            val db = lado(b) * sinal
            if (da >= 0f) saida += a
            if (da * db < 0f) {
                val t = da / (da - db)
                saida += Offset(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t)
            }
        }
        return saida
    }

    /** O verso: a parte levantada, espelhada na dobra. */
    fun verso(): List<Offset> = recorte(1).map { p ->
        val d = lado(p)
        Offset(p.x - 2f * d * nx, p.y - 2f * d * ny)
    }

    /** Um ponto em cima da dobra, perto do meio da folha, para ancorar os degradês. */
    fun ancora(): Offset {
        val meio = Offset(largura / 2f, altura / 2f)
        val d = lado(meio)
        return Offset(meio.x - d * nx, meio.y - d * ny)
    }

    companion object {
        /** `null` quando o canto está no lugar: não há dobra para desenhar. */
        fun de(ponto: Offset, cantoY: Float, largura: Float, altura: Float): Dobra? {
            val dx = largura - ponto.x
            val dy = cantoY - ponto.y
            val distancia = hypot(dx, dy)
            if (distancia < 1f) return null
            val nx = dx / distancia
            val ny = dy / distancia
            val k = (largura + ponto.x) / 2f * nx + (cantoY + ponto.y) / 2f * ny
            return Dobra(nx, ny, k, distancia, largura, altura)
        }

        /** A folha é presa na lombada: o canto nunca se afasta dela mais que a largura. */
        fun limitar(ponto: Offset, cantoY: Float, largura: Float): Offset {
            val x = ponto.x.coerceIn(-largura, largura)
            val d = hypot(x, ponto.y - cantoY)
            return if (d <= largura) {
                Offset(x, ponto.y)
            } else {
                Offset(x * largura / d, cantoY + (ponto.y - cantoY) * largura / d)
            }
        }
    }
}
