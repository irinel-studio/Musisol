package com.playerdemusica.app.ui.pixel

import kotlin.math.floor
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

/** A abertura: o castelo sob o eclipse, e o portão que se abre. */
internal class Portao : Tela(98, 194) {
    private fun r(c: Int, x: Int, y: Int, l: Int = 1, a: Int = 1) = ret(x, y, l, a, c)

    private fun d(cx: Int, cy: Int, raio: Int, c: Int) {
        for (j in -raio..raio) {
            val m = floor(sqrt(raio * raio + raio * .8f - j * j)).toInt()
            r(c, cx - m, cy + j, 2 * m + 1, 1)
        }
    }

    /** Pinta dentro do vão em arco, só entre as colunas pedidas. */
    private fun vao(c: (Int) -> Int, x0: Int, l: Int, y0: Int) {
        for (y in y0 until 194) {
            val t = min(1f, (y - y0) / 20f)
            val meia = 23f * sqrt(1f - (1f - t) * (1f - t))
            val de = maxOf(x0, (49 - meia).roundToInt())
            val ate = minOf(x0 + l, (49 + meia).roundToInt())
            if (ate > de) r(c(y), de, y, ate - de, 1)
        }
    }

    /** [abre] vai de 0 (fechado) a 1; [q] conta décimos de segundo, para as estrelas piscarem. */
    fun pintar(abre: Float, q: Int) {
        val ceu = intArrayOf(
            0x0d0a1e, 0x141030, 0x1b1638, 0x2a1c44, 0x45264c, 0x6a2f50, 0x96404e, 0xc4666a, 0xe88c70, 0xffb37a,
        )
        ceu.forEachIndexed { i, c ->
            r(c, 0, i * 19, 98, 20)
            if (i > 0) for (x in (i % 2) until 98 step 2) r(c, x, i * 19 - 1)
        }
        for (i in 0 until 34) {
            if ((q + i * 3) % 23 > 2) r(0xd8d0f4, (i * 37 + 11) % 98, (i * 23 + 5) % 70)
        }
        // O eclipse.
        d(49, 52, 17, 0x4a1830)
        d(49, 52, 15, 0x8a2c30)
        d(49, 52, 13, 0xe86030)
        d(49, 52, 12, 0xffd27a)
        d(48, 51, 11, 0x12060e)
        r(0xffd27a, 25, 52, 6, 1)
        r(0xffd27a, 68, 52, 6, 1)
        r(0xffd27a, 49, 28, 1, 6)
        r(0xffd27a, 32, 35, 2, 2)
        r(0xffd27a, 65, 35, 2, 2)
        val pedra = 0x2c2438
        val luz = 0x4a3e5c
        val sombra = 0x1b1526
        // As duas torres.
        for (bx in intArrayOf(2, 72)) {
            r(pedra, bx, 86, 24, 108)
            r(luz, bx, 86, 3, 108)
            r(sombra, bx + 20, 86, 4, 108)
            r(luz, bx - 2, 82, 28, 5)
            for (i in -2 until 24 step 7) r(pedra, bx + i, 76, 4, 6)
            for (j in 0 until 16) {
                val e = (j * .9f).roundToInt()
                val largo = (j * 1.8f).roundToInt()
                r(0x4a1830, bx + 12 - e - 1, 60 + j, largo + 2, 1)
                r(if (j % 4 != 0) 0x7e1e34 else 0xa8323c, bx + 12 - e, 60 + j, largo + 1, 1)
            }
            r(0xffd27a, bx + 10, 100, 4, 8)
            r(sombra, bx + 10, 100)
            r(sombra, bx + 13, 100)
            r(0xffd27a, bx + 10, 126, 4, 8)
        }
        // A muralha.
        r(pedra, 26, 104, 46, 90)
        for (y in 110 until 194 step 7) {
            for (x in (26 + if (y % 14 != 0) 4 else 0) until 72 step 10) {
                r(sombra, x, y, 1, 6)
                r(sombra, 26, y + 6, 46, 1)
            }
        }
        r(luz, 26, 102, 46, 3)
        for (x in 27 until 72 step 8) r(pedra, x, 96, 5, 6)
        // O vão dourado, o que há lá dentro e as duas folhas do portão.
        vao({ 0xd9a860 }, 23, 52, 122)
        vao({ y -> if (y < 150) 0xe88c70 else if (y < 172) 0xffb37a else 0xffd9a0 }, 26, 46, 125)
        r(0x5a3c5c, 26, 172, 46, 22)
        r(0x3a2848, 44, 166, 10, 28)
        r(0x3a2848, 42, 174, 3, 20)
        r(0xffd27a, 47, 170, 1, 2)
        r(0xffd27a, 51, 176, 1, 2)
        val meia = (23 * (1 - abre)).roundToInt()
        for (ini in intArrayOf(26, 72 - meia)) {
            vao({ 0x6a3a26 }, ini, meia, 125)
            for (x in ini + 4 until ini + meia step 6) vao({ 0x4a2618 }, x, 1, 126)
            if (meia > 6) {
                for (y in intArrayOf(146, 176)) {
                    r(0xd9a860, ini, y, meia, 3)
                    r(0x8a6038, ini, y + 3, meia, 1)
                    for (x in ini + 2 until ini + meia step 5) r(0xfff0c0, x, y + 1)
                }
            }
        }
    }
}
