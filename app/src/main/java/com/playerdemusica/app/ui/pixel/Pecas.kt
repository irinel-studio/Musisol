package com.playerdemusica.app.ui.pixel

import android.graphics.Bitmap
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.sqrt

/* As peças pequenas das listas: capas sem arte, retratos dos músicos, livros, baús e ícones.
   Cada uma é desenhada uma vez e guardada. */

private class Peca(val w: Int, val h: Int) {
    val d = IntArray(w * h)

    fun r(c: Int, a: Int, b: Int, l: Int = 1, e: Int = 1) {
        for (y in b until b + e) for (x in a until a + l) if (x >= 0 && x < w && y >= 0 && y < h) d[y * w + x] = c or OPACO
    }

    fun disco(cx: Int, cy: Int, raio: Int, c: Int) {
        for (j in -raio..raio) {
            val m = floor(sqrt(raio * raio + raio * .8f - j * j)).toInt()
            r(c, cx - m, cy + j, m * 2 + 1, 1)
        }
    }

    fun imagem(): ImageBitmap = Bitmap.createBitmap(d, w, h, Bitmap.Config.ARGB_8888).asImageBitmap()
}

private val capas = HashMap<Int, ImageBitmap>()
private val livros = HashMap<Int, ImageBitmap>()
private val baus = HashMap<Boolean, ImageBitmap>()
private val retratos = HashMap<Int, ImageBitmap>()
private val icones = HashMap<String, ImageBitmap>()

/** Gravura em pixel para o álbum que não tem capa. São seis, sorteadas pela [semente]. */
internal fun capaEmPixel(semente: Int): ImageBitmap {
    val i = semente.mod(6)
    return capas.getOrPut(i) { pintarCapa(i) }
}

private fun pintarCapa(i: Int): ImageBitmap {
    val p = Peca(40, 40)
    fun faixa(vararg cores: Int) {
        val alt = (40 + cores.size - 1) / cores.size
        cores.forEachIndexed { n, c ->
            p.r(c, 0, n * alt, 40, alt)
            if (n > 0) for (x in (n and 1) until 40 step 2) p.r(c, x, n * alt - 1)
        }
    }
    fun estrelas(n: Int, s: Int, alt: Int) {
        for (k in 0 until n) p.r(0xe8e0f8, (acaso(k * 7 + s) * 40).toInt(), (acaso(k * 13 + s) * alt).toInt())
    }
    when (i) {
        0 -> {
            faixa(0x14081a, 0x2a0c22, 0x4a1028, 0x7a1c2c, 0xa8342c)
            estrelas(16, 2, 20)
            p.r(0xc8502c, 0, 29, 40, 4)
            p.r(0xe88040, 5, 31, 30, 5)
            p.disco(20, 12, 10, 0xc8502c)
            p.disco(20, 12, 9, 0xffd27a)
            p.disco(19, 11, 8, 0x12060e)
            for (x in 0 until 40) {
                val alt = 6 + kotlin.math.abs(x - 20) * -.25f + acaso(x / 4) * 3 + 5
                p.r(0x0c0610, x, (40 - alt).toInt(), 1, (alt + 1).toInt())
            }
            p.r(0x0c0610, 15, 24, 4, 9)
            p.r(0x0c0610, 20, 21, 4, 12)
            p.r(0x0c0610, 14, 23, 6, 1)
            p.r(0x0c0610, 21, 19, 2, 2)
            p.r(0xffd27a, 17, 28, 1, 2)
            p.r(0xffd27a, 22, 25, 1, 2)
        }
        1 -> {
            faixa(0x14303e, 0x1e4a56, 0x3a6e70, 0x8aa89a)
            p.disco(31, 9, 4, 0xe8ecd8)
            p.r(0xd8d0b8, 0, 29, 40, 11)
            for (x in 0 until 40) {
                val alt = Math.round(kotlin.math.sin(x * .22f) * 2 + 2)
                p.r(0xf0ead6, x, 29 - alt, 1, alt)
                p.r(0xa89c86, x, 36 + (x shr 2) % 2, 1, 4)
            }
            p.r(0x10141c, 18, 6, 4, 24)
            p.r(0xc2ccd8, 19, 7, 2, 23)
            p.r(0xeef4fa, 19, 7, 1, 22)
            p.r(0x10141c, 12, 26, 16, 4)
            p.r(0xc99a48, 13, 27, 14, 2)
            p.r(0x10141c, 17, 29, 6, 7)
            p.r(0x6a3a2a, 18, 29, 4, 5)
            p.r(0xc99a48, 18, 35, 4, 2)
            p.r(0xd8383c, 19, 27, 2, 2)
            p.r(0xa89c86, 10, 33, 9, 1)
            p.r(0xa89c86, 22, 34, 9, 1)
        }
        2 -> {
            faixa(0x20142c, 0x3a2040, 0x5a2c4a, 0x7c4058)
            p.disco(20, 17, 13, 0xe8a8b8)
            p.r(0xe8a8b8, 7, 17, 27, 19)
            p.disco(20, 17, 11, 0x2a4a38)
            p.r(0x2a4a38, 9, 17, 23, 19)
            for (k in 0 until 46) p.r(if (k % 3 != 0) 0x3e6a44 else 0x5c8c50, (10 + acaso(k) * 19).toInt(), (10 + acaso(k + 50) * 24).toInt(), 2, 2)
            for ((x, y) in listOf(13 to 16, 25 to 12, 21 to 24, 12 to 30, 27 to 29)) {
                p.disco(x, y, 2, 0xc02c48)
                p.r(0xff8a90, x - 1, y - 1)
                p.r(0x70122c, x, y)
            }
            for (x in 8 until 34 step 4) {
                p.r(0x10080e, x, 20, 1, 18)
                p.r(0xf0cf7a, x, 19)
            }
            p.r(0x10080e, 8, 23, 25, 1)
            p.r(0x10080e, 8, 34, 25, 1)
            p.r(0x140a14, 0, 36, 40, 4)
        }
        3 -> {
            faixa(0x2e7c84, 0x1c5a6c, 0x123e56, 0x0a2640, 0x061628)
            p.r(0x9ad8d0, 0, 3, 40, 1)
            for (x in 0 until 40 step 7) {
                p.r(0x6ab8b8, x, 4, 4, 1)
                p.r(0x4a98a0, x + 3, 6, 3, 1)
            }
            for (y in 5 until 34) {
                p.r(0x4a98a0, 10 + (y shr 2), y, 2, 1)
                if (y % 2 != 0) p.r(0x4a98a0, 24 + (y shr 2), y, 3, 1)
            }
            p.disco(17, 24, 6, 0x061420)
            for (k in 0 until 12) p.r(0x061420, 21 + k, 20 + (k shr 2), 2, maxOf(2, (9 - k * .7f).toInt()))
            p.r(0x061420, 33, 18, 3, 3)
            p.r(0x061420, 33, 26, 3, 3)
            p.r(0x061420, 32, 21, 2, 6)
            p.r(0x3a7080, 12, 21, 9, 1)
            p.r(0xe8f0d0, 13, 23)
            for ((x, y) in listOf(8 to 17, 9 to 13, 7 to 9)) p.r(0xc8f0e8, x, y, 2, 2)
            for (x in 0 until 40 step 3) p.r(0x04101c, x, 36 + (if (x % 9 < 4) 0 else 2), 3, 4)
        }
        4 -> {
            p.r(0x3a2418, 0, 0, 40, 40)
            for (y in 0 until 40 step 5) {
                var x = (if (y % 10 != 0) 4 else 0) - 4
                while (x < 40) {
                    p.r(0x4a3020, x, y, 8, 4)
                    x += 9
                }
            }
            for (x in intArrayOf(3, 15, 27)) {
                p.r(0xd8b070, x, 12, 10, 20)
                p.r(0xd8b070, x + 1, 10, 8, 2)
                p.r(0xd8b070, x + 3, 8, 4, 2)
                p.r(0xf2ca94, x + 1, 13, 8, 19)
                p.r(0xf2ca94, x + 3, 10, 4, 3)
                p.r(0x6a90a0, x + 2, 13, 6, 11)
                p.r(0x6a90a0, x + 4, 11, 2, 2)
                p.r(0x3e5c48, x + 2, 24, 6, 8)
                p.r(0x2a4030, x + 2, 28, 6, 4)
                p.r(0x8a6038, x, 12, 1, 20)
            }
            p.r(0x2a180f, 0, 32, 40, 8)
            for (x in -2 until 40 step 8) {
                p.r(0x6a4830, x + 3, 33, 4, 2)
                p.r(0x6a4830, x, 37, 5, 3)
            }
            p.r(0x140a0e, 18, 22, 4, 10)
            p.disco(20, 21, 2, 0x140a0e)
            p.r(0x140a0e, 17, 28, 6, 4)
        }
        else -> {
            faixa(0x16142a, 0x22203c, 0x302c4c, 0x3c3454)
            estrelas(14, 9, 16)
            for ((x, alt) in listOf(9 to 11, 30 to 17)) {
                val y = 38 - alt - 9
                p.disco(x, y + 2, 8, 0x4a3a40)
                p.disco(x, y + 2, 5, 0x7a5234)
                p.r(0x08060c, x, y + 9, 1, 40 - y)
                p.r(0x08060c, x - 3, y - 2, 7, 1)
                p.r(0xe8a040, x - 2, y - 1, 5, 7)
                p.r(0xfff0b0, x - 1, y, 3, 4)
                p.r(0x08060c, x - 3, y + 6, 7, 2)
                p.r(0x08060c, x, y - 4, 1, 2)
                p.r(0x08060c, x, y - 1, 1, 7)
            }
            p.r(0x0c0a14, 0, 36, 40, 4)
            p.r(0x8a5c38, 3, 37, 12, 1)
            p.r(0x8a5c38, 24, 37, 13, 1)
            p.r(0x0c0a14, 17, 30, 4, 6)
            p.r(0x0c0a14, 18, 27, 3, 3)
            p.r(0xc02c40, 17, 31, 1, 4)
        }
    }
    return p.imagem()
}

/** O livro das listas, em cinco couros. */
internal fun livroEmPixel(semente: Int): ImageBitmap {
    val i = semente.mod(5)
    return livros.getOrPut(i) {
        val cores = intArrayOf(0xa82f38, 0x2f7254, 0x3c58a4, 0x946c24, 0x72387c)
        val claras = intArrayOf(0xd2545a, 0x4c9c76, 0x5e7cc8, 0xc89a38, 0x9e58a8)
        val sombras = intArrayOf(0x641820, 0x1a4632, 0x223268, 0x58400e, 0x46204e)
        val p = Peca(22, 24)
        p.r(0x000000, 2, 1, 18, 22)
        p.r(sombras[i], 3, 2, 16, 20)
        p.r(cores[i], 5, 2, 14, 17)
        p.r(claras[i], 5, 2, 14, 1)
        p.r(0xefe2c2, 5, 19, 14, 2)
        p.r(0xf0cf7a, 8, 6, 8, 1)
        p.r(0xf0cf7a, 8, 13, 8, 1)
        p.r(0xf0cf7a, 11, 8, 2, 4)
        p.r(0xd8383c, 15, 19, 2, 5)
        p.imagem()
    }
}

/** O baú das pastas, aberto quando a música vem dela. */
internal fun bauEmPixel(aberto: Boolean): ImageBitmap = baus.getOrPut(aberto) {
    val p = Peca(24, 22)
    if (aberto) {
        p.r(0x000000, 2, 1, 20, 7)
        p.r(0x9a6832, 3, 2, 18, 5)
        p.r(0xd9b45c, 6, 2, 2, 5)
        p.r(0xd9b45c, 16, 2, 2, 5)
        p.r(0xffe08a, 3, 8, 18, 3)
        p.r(0xfff4c0, 6, 7, 3, 2)
        p.r(0xd8383c, 11, 8, 2, 2)
        p.r(0xfff4c0, 15, 7, 2, 2)
    } else {
        p.r(0x000000, 2, 4, 20, 7)
        p.r(0x9a6832, 3, 5, 18, 5)
        p.r(0xb8844a, 4, 5, 16, 1)
        p.r(0xd9b45c, 5, 5, 2, 6)
        p.r(0xd9b45c, 17, 5, 2, 6)
    }
    p.r(0x000000, 1, 10, 22, 11)
    p.r(0x8a582c, 2, 11, 20, 9)
    p.r(0xd9b45c, 2, 11, 20, 1)
    p.r(0xd9b45c, 5, 11, 2, 9)
    p.r(0xd9b45c, 17, 11, 2, 9)
    p.r(0xf2d58a, 10, 11, 4, 4)
    p.imagem()
}

/* ---------- o retrato dos músicos ---------- */

private fun bichoDeRosto(i: Int, passo: Boolean): Folha {
    val bicho = BICHOS[i]
    val f = Folha(32, 32)
    fun el(cx: Int, cy: Int, rx: Float, ry: Float, c: Int, sombra: Boolean = true) {
        f.oval(cx, cy, rx, ry) { _, _, u, v ->
            val k = u * .7f + v * .8f
            if (sombra && k > .55f) tom(c, .74f) else if (sombra && k < -.75f) tom(c, 1.18f) else c
        }
    }
    val pelo = bicho.pelo
    val claro = bicho.claro
    val roupa = bicho.roupa
    val b = if (passo) 1 else 0
    val ouro = cor(240, 194, 80)
    val tinta = cor(34, 20, 30)
    val rosa = cor(236, 150, 160)
    if (i == RAPOSA || i == GATO) {
        for (k in 0 until 8) {
            val l = (1 + k * .75f).toInt()
            f.rt(8 - (l shr 1), 3 + b + k, l, 1, pelo)
            f.rt(23 - (l shr 1), 3 + b + k, l, 1, pelo)
            if (k > 2) {
                f.rt(8 - ((l - 3) shr 1), 3 + b + k, maxOf(0, l - 3), 1, rosa)
                f.rt(23 - ((l - 3) shr 1), 3 + b + k, maxOf(0, l - 3), 1, rosa)
            }
        }
    }
    if (i == URSO) {
        el(8, 8 + b, 4f, 4f, pelo)
        el(23, 8 + b, 4f, 4f, pelo)
        el(8, 8 + b, 2f, 2f, claro, false)
        el(23, 8 + b, 2f, 2f, claro, false)
    }
    if (i == COELHO) {
        el(11, 5 + b, 2.4f, 7f, pelo)
        el(20, 5 + b, 2.4f, 7f, pelo)
        el(11, 5 + b, .9f, 5f, cor(240, 160, 175), false)
        el(20, 5 + b, .9f, 5f, cor(240, 160, 175), false)
    }
    if (i == CORUJA) {
        for (k in 0 until 5) {
            f.rt(6 + k, 6 + b + k, 3, 1, pelo)
            f.rt(23 - k, 6 + b + k, 3, 1, pelo)
        }
    }
    el(16, 26, 7.5f, 6f, roupa)
    f.rt(10, 29, 4, 3, tom(pelo, .8f))
    f.rt(18, 29, 4, 3, tom(pelo, .8f))
    el(16, 15 + b, 10.5f, 8.5f, pelo)
    if (i == SAPO) {
        el(10, 8 + b, 4f, 4f, pelo)
        el(22, 8 + b, 4f, 4f, pelo)
    }
    if (i == CORUJA) {
        el(12, 15 + b, 4.6f, 4.6f, claro, false)
        el(20, 15 + b, 4.6f, 4.6f, claro, false)
    } else {
        el(16, 19 + b, 7f, 4.2f, claro, false)
    }
    val olhos = if (i == SAPO) listOf(9 to 8, 21 to 8) else listOf(11 to 14, 20 to 14)
    for ((x, y) in olhos) {
        f.rt(x, y - 1 + b, 2, 3, tinta)
        f.p1(x, y - 1 + b, cor(255, 255, 255))
    }
    f.rt(8, 18 + b, 2, 1, cor(238, 128, 128))
    f.rt(22, 18 + b, 2, 1, cor(238, 128, 128))
    if (i == CORUJA) {
        f.rt(15, 18 + b, 2, 2, ouro)
        f.p1(15, 20 + b, ouro)
    } else if (i == SAPO) {
        f.rt(12, 20 + b, 8, 1, tinta)
        f.p1(11, 19 + b, tinta)
        f.p1(20, 19 + b, tinta)
    } else {
        f.rt(15, 17 + b, 2, 1, tinta)
        f.p1(15, 19 + b, tinta)
        f.p1(16, 19 + b, tinta)
        f.p1(14, 20 + b, tinta)
        f.p1(17, 20 + b, tinta)
    }
    when (i) {
        RAPOSA, URSO -> {
            el(12, 27, 4.5f, 3.8f, cor(206, 132, 62))
            el(12, 27, 1.3f, 1.3f, tinta, false)
            for (k in 0 until 11) f.rt(15 + k, 26 - (k shr 1), 1, 2, cor(110, 70, 40))
            f.rt(25, 19, 2, 3, cor(80, 50, 30))
            el(13 + b, 25, 1.8f, 1.6f, pelo)
            el(21, 23, 1.8f, 1.6f, pelo)
        }
        GATO, COELHO -> {
            f.rt(9, 23, 15, 2, cor(214, 220, 232))
            for (k in 12 until 22 step 3) f.p1(k, 23, tinta)
            el(12, 25 + b, 2f, 1.6f, pelo)
            el(20, 25 - b, 2f, 1.6f, pelo)
        }
        SAPO -> {
            el(16, 27, 7f, 4f, cor(170, 44, 48))
            el(16, 25, 7f, 1.6f, cor(240, 228, 200), false)
            for (k in 10 until 23 step 4) f.rt(k, 27, 1, 3, ouro)
            el(9, 21 + b * 3, 1.8f, 1.8f, pelo)
            el(23, 24 - b * 3, 1.8f, 1.8f, pelo)
        }
        else -> {
            for (k in 0 until 6) f.rt(14 - (k shr 1), 22 + k + b, 5 + (k shr 1) * 2, 1, ouro)
            f.rt(11, 28 + b, 11, 1, tom(ouro, .7f))
            f.rt(16, 29 + b, 2, 2, tom(ouro, .7f))
            el(16, 22 + b, 2f, 1.6f, pelo)
        }
    }
    f.contorna(cor(20, 12, 22), pulaContorno = false)
    return f
}

/** O músico num medalhão; [passo] alterna os dois desenhos enquanto a música toca. */
internal fun retratoEmPixel(semente: Int, passo: Boolean): ImageBitmap {
    val i = semente.mod(6)
    return retratos.getOrPut(i * 2 + if (passo) 1 else 0) {
        val fundo = intArrayOf(0x24503f, 0x5c1e30, 0x6b4a17, 0x2c3668, 0x46265a, 0x1d4a60)[i]
        val p = Peca(34, 34)
        for (j in -16..16) {
            val m = floor(sqrt(272f - j * j)).toInt()
            p.r(fundo, 17 - m, 17 + j, m * 2, 1)
        }
        val rosto = bichoDeRosto(i, passo)
        for (k in rosto.g.indices) if (rosto.g[k] != 0) p.r(rosto.g[k] and 0xFFFFFF, 1 + k % 32, 1 + k / 32)
        for (j in -17 until 17) for (x in -17 until 17) {
            val r = hypot(x + .5f, j + .5f)
            if (r > 14.4f && r < 17) p.r(if (r > 16 || r < 15) 0x1a0a10 else if (j < 0) 0xf4d993 else 0xa67c34, 17 + x, 17 + j)
        }
        p.imagem()
    }
}

/* ---------- ícones ---------- */

private val DESENHOS = mapOf(
    "busca" to listOf("...####.....", "..#....#....", ".#......#...", ".#......#...", ".#......#...", "..#....#....", "...#####....", ".......###..", "........###."),
    "ajustes" to listOf(".....##.....", ".##.####.##.", ".##########.", "..###..###..", "####....####", "..###..###..", ".##########.", ".##.####.##.", ".....##....."),
    "acaso" to listOf("##........#.", "..##....####", "....##....#.", "....##......", "..##....#...", "##....######", "........#..."),
    "voltar" to listOf("....#....", "...##....", "..###....", ".########", "..###....", "...##....", "....#...."),
)

/** Ícone creme com sombra preta: "busca", "ajustes", "acaso" ou "voltar". */
internal fun iconeEmPixel(nome: String): ImageBitmap = icones.getOrPut(nome) {
    val g = DESENHOS.getValue(nome)
    val p = Peca(14, 14)
    val oy = (14 - g.size) shr 1
    val ox = (13 - g[0].length) shr 1
    for ((s, c) in listOf(1 to 0x000000, 0 to 0xf7e6bb)) {
        g.forEachIndexed { j, linha -> linha.forEachIndexed { i, v -> if (v == '#') p.r(c, i + ox + s, j + oy + s) } }
    }
    p.imagem()
}
