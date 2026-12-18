package com.playerdemusica.app.ui.pixel

import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.atan2
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

private const val W = Cena.LARGURA
private const val H = Cena.ALTURA

/** Álbuns: a galeria, com os quadros parados e o gato passeando. */
internal class Galeria(private val mundo: Mundo = MUNDO) : Cena() {
    private val gato = Gato()
    private val musicos = Musicos()

    /** Luz do ambiente, que muda com a hora. */
    private var ambR = 1f
    private var ambG = 1f
    private var ambB = 1f

    private fun amb(c: Int): Int = cor(
        (((c shr 16) and 255) * ambR).toInt().coerceIn(0, 255),
        (((c shr 8) and 255) * ambG).toInt().coerceIn(0, 255),
        ((c and 255) * ambB).toInt().coerceIn(0, 255),
    )

    private fun amb(r: Int, g: Int, b: Int) = amb(cor(r, g, b))

    override fun pintar() {
        val c = paleta(p)
        val noite = noiteDe()
        val dia = clamp(sin(PIF * clamp((p + .03f) / .53f)))
        val luar = if (p > .45f) sin(PIF * clamp((p - .45f) / .55f)) else 0f
        ambR = lerp(1f, 1.14f, dia) * lerp(1f, .74f, noite)
        ambG = lerp(1f, 1.06f, dia) * lerp(1f, .76f, noite)
        ambB = lerp(1f, .96f, dia) * lerp(1f, .94f, noite)
        val sol = p < .5f
        val u = if (sol) clamp((p + .03f) / .53f) else clamp((p - .45f) / .55f)
        val forca = if (sol) .14f + dia * .2f else .08f + luar * .16f
        val feixe = if (sol) mistura(c[2], cor(255, 236, 190), .35f) else cor(140, 166, 236)
        // Parede de pedra: blocos grandes e calmos, mais escuros no alto.
        for (y in 0 until 90) {
            val l = y / 11
            val f = if (y < 11) .62f else if (y < 22) .82f else 1f
            val perto = amb(66, 54, 76)
            val longe = amb(56, 45, 68)
            for (x in 0 until W) {
                val bx = (x + (l % 2) * 14) % 28
                val n = ((x + (l % 2) * 14) / 28) * 5 + l * 11
                var k = if (acaso(n) < .3f) longe else perto
                if (y % 11 == 0 || bx == 0) {
                    k = amb(43, 33, 52)
                } else if (y % 11 == 1 || bx == 1) {
                    k = amb(72, 60, 83)
                } else if (acaso(x * 7 + y * 13) < .02f) {
                    k = amb(40, 31, 50)
                }
                px(x, y, tom(k, f))
            }
        }
        // Friso e trilho dos quadros.
        ret(0, 0, W, 5, amb(34, 24, 40))
        ret(0, 5, W, 1, amb(112, 92, 100))
        ret(0, 6, W, 2, cor(14, 8, 20), .5f)
        for (x in 3 until W step 8) ret(x, 1, 4, 3, amb(48, 36, 55))
        ret(0, 20, W, 1, amb(150, 116, 62))
        ret(0, 21, W, 1, amb(80, 56, 34))
        // Colunas que emolduram a janela.
        for (x in intArrayOf(62, 126)) {
            ret(x + 7, 8, 2, 82, cor(12, 6, 18), .4f)
            ret(x, 8, 7, 82, amb(96, 82, 104))
            ret(x + 1, 8, 2, 82, amb(132, 116, 134))
            ret(x + 5, 8, 2, 82, amb(62, 50, 74))
            ret(x + 3, 14, 1, 72, amb(74, 62, 86))
            for ((y, alt) in listOf(8 to 4, 84 to 6)) {
                ret(x - 2, y, 11, alt, amb(112, 96, 116))
                ret(x - 2, y, 11, 1, amb(168, 150, 160))
                ret(x - 2, y + alt - 1, 11, 1, amb(48, 38, 60))
            }
        }
        janela(c, noite, sol, u)
        // Lambri de madeira e rodapé.
        ret(0, 90, W, 14, amb(84, 50, 36))
        ret(0, 90, W, 1, amb(176, 124, 82))
        ret(0, 91, W, 1, amb(128, 84, 56))
        ret(0, 92, W, 1, amb(40, 22, 22))
        for (x in 2 until W step 24) {
            ret(x, 94, 20, 7, amb(66, 38, 30))
            ret(x, 94, 20, 1, amb(40, 22, 22))
            ret(x, 94, 1, 7, amb(40, 22, 22))
            ret(x + 1, 100, 19, 1, amb(128, 82, 54))
            ret(x + 19, 95, 1, 6, amb(128, 82, 54))
        }
        ret(0, 102, W, 2, amb(44, 26, 26))
        // Chão de mármore em perspectiva.
        for (y in 104 until H) {
            val d0 = y - 62
            val lin = floor((1f / d0) / .0033f).toInt()
            val ant = floor((1f / (d0 - 1)) / .0033f).toInt()
            for (x in 0 until W) {
                val col = floor((x - 97.5f) / d0 / .44f + 40).toInt()
                val colE = floor((x - 98.5f) / d0 / .44f + 40).toInt()
                val par = (col + lin) and 1 == 1
                var k = if (par) cor(68, 58, 84) else cor(44, 37, 60)
                if (lin != ant) k = cor(92, 80, 106) else if (col != colE) k = if (par) cor(84, 73, 100) else cor(56, 48, 74)
                px(x, y, amb(if (y < 106) tom(k, .5f) else if (y < 109) tom(k, .78f) else k))
            }
        }
        // A mancha de luz da janela no chão.
        for (y in 106 until 146) {
            val k = (y - 106) / 40f
            val cx = 97 + (.5f - u) * (26 + k * 86)
            val m = 15 + k * 14
            if (y in 123..124) continue
            var x = kotlin.math.ceil(cx - m).toInt()
            while (x < cx + m) {
                val v = (x - cx) / m
                if (!(abs(v) < .06f || abs(abs(v) - .5f) < .04f)) {
                    px(x, y, feixe, if (abs(v) > .88f || k > .9f) forca * .55f else forca)
                }
                x++
            }
        }
        if (sol && dia > .15f) {
            for ((dx, vidro) in listOf(-7 to cor(204, 60, 56), 0 to cor(232, 180, 70), 7 to cor(64, 140, 180))) {
                elipse((97 + (.5f - u) * 104 + dx * 1.4f).roundToInt(), 139, 4, 2, vidro, dia * .3f)
            }
        }
        // O facho no ar e a poeira dentro dele.
        for (y in 50 until 106) {
            val k = (y - 50) / 56f
            val cx = 97 + (.5f - u) * 26 * k
            val m = 15 + k * 3
            var x = kotlin.math.ceil(cx - m).toInt()
            while (x < cx + m) {
                px(x, y, feixe, forca * .22f * k)
                x++
            }
        }
        for (i in 0 until 16) {
            val k = (t * .015f + acaso(i)) % 1
            px(84 + acaso(i + 3) * 26 + sin(t * .4f + i) * 3 + (.5f - u) * 24 * k, 50 + k * 66, CLARO, .25f + forca)
        }
        // Banco de veludo sob o quadro grande.
        elipse(36, 111, 23, 3, cor(8, 4, 14), .5f)
        for (x in intArrayOf(17, 52)) {
            ret(x, 102, 3, 9, amb(92, 58, 36))
            ret(x, 102, 1, 9, amb(168, 120, 70))
        }
        ret(20, 105, 32, 2, amb(66, 40, 28))
        ret(14, 97, 44, 6, cor(40, 10, 20))
        ret(15, 97, 42, 4, amb(150, 34, 46))
        ret(15, 97, 42, 1, amb(206, 70, 70))
        ret(15, 101, 42, 1, amb(214, 166, 82))
        for (x in 19 until 56 step 7) px(x, 99, amb(96, 20, 34))
        val kv = mundo.k(Evento.VASO)
        // Pedestal com o vaso de rosas.
        elipse(153, 111, 13, 2, cor(8, 4, 14), .5f)
        ret(145, 92, 16, 19, cor(26, 18, 32))
        ret(147, 93, 12, 17, amb(118, 104, 124))
        ret(147, 93, 3, 17, amb(162, 148, 164))
        ret(155, 93, 4, 17, amb(78, 66, 90))
        ret(143, 89, 20, 4, amb(140, 124, 142))
        ret(143, 89, 20, 1, amb(196, 180, 188))
        ret(144, 108, 18, 3, amb(112, 98, 118))
        if (vasoNoLugar(kv)) {
            elipse(153, 84, 5, 5, amb(44, 92, 108))
            ret(151, 78, 5, 3, amb(44, 92, 108))
            ret(150, 77, 7, 1, amb(214, 166, 82))
            ret(150, 81, 2, 4, amb(108, 168, 180))
            ret(149, 86, 9, 1, amb(214, 166, 82))
        }
        for ((x, y) in if (vasoNoLugar(kv)) listOf(148 to 71, 153 to 67, 158 to 72, 154 to 73) else emptyList()) {
            linha(153, 78, x, y + 1, amb(60, 100, 60))
            disco2(x, y, 2, amb(168, 32, 48))
            px(x - 1, y - 1, amb(232, 92, 92))
            px(x, y, amb(104, 16, 34))
        }
        if (vasoNoLugar(kv)) {
            px(147, 76, amb(92, 140, 76))
            px(159, 77, amb(92, 140, 76))
        }
        // Castiçais: a chama se mexe, a luz na parede fica firme.
        val aceso = p > .36f && p < .95f
        val baixa = (clamp((p - .36f) / .55f) * 4).roundToInt()
        for ((n, x) in intArrayOf(68, 128).withIndex()) {
            elipse(x, 111, 7, 2, cor(8, 4, 14), .5f)
            ret(x, 82, 1, 28, cor(214, 166, 82))
            ret(x + 1, 82, 1, 28, cor(120, 86, 40))
            ret(x - 3, 109, 8, 2, cor(170, 128, 60))
            ret(x - 2, 108, 6, 1, cor(232, 190, 100))
            ret(x - 1, 95, 4, 2, cor(232, 190, 100))
            ret(x - 5, 84, 12, 1, cor(190, 146, 70))
            ret(x - 5, 81, 1, 3, cor(190, 146, 70))
            ret(x + 6, 81, 1, 3, cor(190, 146, 70))
            for ((i, braco) in listOf(-6 to 0, 0 to -3, 5 to 0).withIndex()) {
                val vx = x + braco.first
                val vy = 81 + braco.second
                ret(vx - 1, vy, 4, 1, cor(232, 190, 100))
                val alt = 8 - baixa
                ret(vx, vy - alt, 2, alt, cor(234, 224, 200))
                ret(vx + 1, vy - alt, 1, alt, cor(170, 154, 130))
                if (!aceso) {
                    px(vx, vy - alt - 1, cor(60, 44, 34))
                    continue
                }
                val fogo = if ((q + i * 3 + n * 5) % 7 < 2) 4 else 3
                ret(vx, vy - alt - fogo, 2, fogo, BRASA)
                ret(vx, vy - alt - fogo + 1, 1, fogo - 1, OURO)
                px(vx, vy - alt - 2, CLARO)
                px(vx + if ((q + i) % 9 < 3) 1 else 0, vy - alt - fogo - 1, BRASA)
            }
            if (aceso) lume(x, 76 - (8 - baixa) / 2f, 15, OURO, .3f, true)
        }
        // Os quadros, por último e sempre iguais: nada neles acompanha o tempo.
        moldura(14, 36, 44, 36, ::quadroDoVale)
        moldura(138, 34, 24, 34, ::quadroDoCavaleiro)
        moldura(175, 42, 14, 18, ::quadroDoCorvo)
        // O roteiro do gato começa e termina dormindo no mesmo lugar: repete sem salto.
        if (!gato.pintarVaso(this, kv, t, segundo)) gato.pintar(this, segundo % Gato.VOLTA)
        vasoDoEvento(kv) { c -> amb(c) }
        sapoNaGaleria(kv, musicos) { c -> amb(c) }
    }

    /** O vitral: rosácea de cores e duas lancetas por onde se vê a hora. */
    private fun janela(c: IntArray, noite: Float, sol: Boolean, u: Float) {
        fun arco(x: Int, y: Int, x0: Int, x1: Int, y0: Int, y1: Int): Boolean {
            val r = (x1 - x0).toFloat()
            return if (y >= y0) {
                x >= x0 && x <= x1 && y <= y1
            } else {
                hypot((x - x0).toFloat(), (y - y0).toFloat()) <= r && hypot((x - x1).toFloat(), (y - y0).toFloat()) <= r
            }
        }
        fun fora(x: Int, y: Int) = arco(x, y, 73, 121, 42, 90)
        fun vao(x: Int, y: Int) = arco(x, y, 77, 117, 42, 88)
        val chumbo = cor(24, 16, 28)
        for (y in 0 until 92) for (x in 72..122) {
            if (!fora(x, y) || vao(x, y)) continue
            var k = cor(150, 134, 150)
            if ((y >= 42 && y % 8 == 0) || (y < 42 && (x + y * 2) % 11 == 0)) {
                k = cor(84, 70, 94)
            } else if (!fora(x - 1, y) || !fora(x, y - 1)) {
                k = cor(190, 174, 182)
            } else if (x > 115) {
                k = cor(104, 90, 114)
            }
            px(x, y, amb(k))
        }
        ret(71, 89, 53, 4, amb(168, 150, 160))
        ret(71, 89, 53, 1, amb(212, 196, 200))
        ret(72, 93, 51, 2, cor(14, 8, 20), .55f)
        // Céu atrás do vidro: sol e lua passam devagar.
        val ax = 72 + u * 50
        val ay = 58 - sin(PIF * u) * 30
        val astro = if (sol) cor(255, 234, 170) else mistura(cor(232, 236, 250), cor(255, 170, 140), augeDe())
        for (y in 0..88) for (x in 77..117) {
            if (!vao(x, y)) continue
            val k = clamp(y / 88f) * 2
            val n = min(1, k.toInt())
            val f = floor((k - n) * 5 + bayer(x, y)) / 5
            var tinta = mistura(c[n], c[n + 1], clamp(f))
            val dd = hypot(x - ax, y - ay)
            if (dd <= (if (sol) 5.4f else 4.6f)) {
                tinta = astro
            } else if (dd <= 8) {
                tinta = mistura(tinta, astro, .3f)
            } else if (noite > .3f && acaso(x * 31 + y * 17) < .025f) {
                tinta = mistura(tinta, cor(236, 232, 255), noite)
            }
            px(x, y, tinta)
        }
        // Rosácea.
        val claro = .55f + .45f * max(1 - noite, .25f)
        val vidros = intArrayOf(
            cor(204, 50, 56), cor(236, 184, 72), cor(46, 128, 168), cor(80, 150, 98),
            cor(136, 74, 148), cor(232, 128, 50), cor(46, 128, 168), cor(236, 184, 72),
        )
        for (j in -13..13) for (i in -13..13) {
            val r = hypot(i.toFloat(), j.toFloat())
            if (r > 13.4f) continue
            val a = (atan2(j.toFloat(), i.toFloat()) + PIF) / (PIF / 4)
            val n = min(7, a.toInt())
            val x = 97 + i
            val y = 25 + j
            var k = tom(vidros[n], claro * (if (r < 9) 1.08f else .86f))
            if (r > 12 || abs(r - 9) < .6f || abs(r - 3.6f) < .6f || (r > 3.6f && min(a % 1, 1 - a % 1) * r * .785f < .6f)) {
                k = chumbo
            } else if (r < 3.6f) {
                k = tom(cor(255, 214, 110), claro)
            } else if (i < 0 && j < 0 && r > 5 && r < 7) {
                k = mistura(k, cor(255, 255, 240), .35f)
            }
            px(x, y, k)
        }
        // Lancetas com chumbo em losango e debrum colorido.
        for (y in 34..88) for (x in 77..117) {
            if (!vao(x, y) || hypot(x - 97f, y - 25f) <= 13.4f) continue
            val esq = x < 97
            val x0 = if (esq) 79 else 99
            val x1 = if (esq) 95 else 115
            val dentro = arco(x, y, x0, x1, 52, 86)
            val borda = dentro && arco(x, y, x0 + 3, x1 - 3, 52, 83)
            if (!dentro) {
                if (arco(x, y, x0 - 1, x1 + 1, 52, 87) || x == 97 || y > 86) {
                    px(x, y, chumbo)
                } else if (y < 52 && (x + y) % 5 == 0) {
                    px(x, y, chumbo)
                }
                continue
            }
            if (!borda) {
                px(x, y, if ((x + y) % 6 == 0) chumbo else tom(vidros[((y / 6) + (if (esq) 0 else 3)) % 8], claro), .92f)
            } else if (!arco(x, y, x0 + 4, x1 - 4, 52, 82)) {
                px(x, y, chumbo)
            } else if ((x + y) % 10 == 0 || (x - y + 200) % 10 == 0) {
                px(x, y, chumbo, .8f)
            }
        }
        ret(96, 38, 3, 51, chumbo)
        ret(97, 38, 1, 51, amb(130, 114, 132))
    }

    /** A moldura entalhada: sombra na parede, cordão, chanfro, contas, cantos, coroa e plaqueta. */
    private fun moldura(x: Int, y: Int, l: Int, alt: Int, pintura: (Int, Int, Int, Int) -> Unit) {
        val claro = cor(252, 224, 140)
        val medio = cor(196, 152, 72)
        val escuro = cor(124, 88, 40)
        val preto = cor(22, 12, 16)
        val pedra = cor(160, 40, 44)
        val mx = x - 6
        val my = y - 6
        val a = l + 12
        val b = alt + 12
        val cx = x + (l shr 1)
        ret(mx + 3, my + 4, a, b, cor(8, 4, 12), .45f)
        linha(cx - 1, 21, mx + 4, my, cor(120, 100, 70))
        linha(cx, 21, mx + a - 5, my, cor(120, 100, 70))
        ret(cx - 1, 20, 3, 3, claro)
        px(cx, 21, escuro)
        ret(mx, my, a, b, preto)
        for (k in 1..4) {
            val cima = intArrayOf(medio, claro, medio, escuro)[k - 1]
            val baixo = intArrayOf(escuro, medio, escuro, medio)[k - 1]
            ret(mx + k, my + k, a - 2 * k, 1, cima)
            ret(mx + k, my + k, 1, b - 2 * k, cima)
            ret(mx + k, my + b - 1 - k, a - 2 * k, 1, baixo)
            ret(mx + a - 1 - k, my + k, 1, b - 2 * k, baixo)
        }
        for (i in mx + 7 until mx + a - 7 step 3) {
            px(i, my + 2, claro)
            px(i, my + b - 3, medio)
        }
        for (j in my + 7 until my + b - 7 step 3) {
            px(mx + 2, j, claro)
            px(mx + a - 3, j, medio)
        }
        ret(x - 1, y - 1, l + 2, alt + 2, preto)
        pintura(x, y, l, alt)
        ret(x, y, l, 1, cor(10, 6, 12), .45f)
        ret(x, y, 1, alt, cor(10, 6, 12), .35f)
        for ((ca, ce) in listOf(mx - 1 to my - 1, mx + a - 4 to my - 1, mx - 1 to my + b - 4, mx + a - 4 to my + b - 4)) {
            ret(ca + 1, ce, 3, 5, preto)
            ret(ca, ce + 1, 5, 3, preto)
            ret(ca + 1, ce + 1, 3, 3, claro)
            px(ca + 2, ce + 2, pedra)
            px(ca + 3, ce + 3, escuro)
        }
        ret(cx - 4, my - 2, 9, 3, preto)
        ret(cx - 3, my - 1, 7, 2, medio)
        ret(cx - 2, my - 2, 5, 1, claro)
        ret(cx - 1, my - 3, 3, 1, claro)
        px(cx, my - 1, pedra)
        ret(cx - 6, my + b + 2, 12, 5, preto)
        ret(cx - 5, my + b + 3, 10, 3, medio)
        ret(cx - 5, my + b + 3, 10, 1, claro)
        for (i in -3 until 4 step 2) px(cx + i, my + b + 4, escuro)
    }

    /** Degradê pontilhado entre várias cores, de cima para baixo. */
    private fun faixas(x: Int, y: Int, l: Int, alt: Int, cores: IntArray) {
        for (j in 0 until alt) for (i in 0 until l) {
            val k = j / max(1f, alt - 1f) * (cores.size - 1)
            val n = min(cores.size - 2, k.toInt())
            px(x + i, y + j, if (k - n > bayer(x + i, y + j)) cores[n + 1] else cores[n])
        }
    }

    /** Quadro 1: o vale do castelo ao entardecer. */
    private fun quadroDoVale(x: Int, y: Int, l: Int, alt: Int) {
        fun r(a: Int, b: Int, c: Int, e: Int, k: Int) = ret(x + a, y + b, c, e, k)
        faixas(x, y, l, 22, intArrayOf(cor(58, 52, 100), cor(132, 70, 112), cor(216, 104, 96), cor(250, 168, 104), cor(255, 214, 140)))
        disco2(x + 31, y + 15, 4, cor(255, 238, 180))
        r(2, 5, 11, 1, cor(196, 110, 120))
        r(5, 4, 6, 1, cor(222, 134, 124))
        r(27, 8, 13, 1, cor(232, 140, 110))
        r(31, 7, 6, 1, cor(250, 172, 120))
        for (i in 0 until l) {
            val a = (19 - max(0f, 9 - abs(i - 10) * .7f) - max(0f, 6 - abs(i - 41) * .6f)).roundToInt()
            r(i, a, 1, 24 - a, cor(140, 82, 122))
            if (i <= 10 || i in 36..41) px(x + i, y + a, cor(232, 150, 130))
        }
        for (i in 0 until l) {
            val a = (24 - max(0f, 8 - abs(i - 18) * .55f) + sin(i * .5f)).roundToInt()
            r(i, a, 1, alt - a, cor(82, 52, 90))
            px(x + i, y + a, cor(134, 80, 108))
        }
        val k = cor(44, 26, 52)
        r(15, 11, 7, 7, k)
        r(13, 8, 3, 11, k)
        r(21, 6, 4, 13, k)
        tri(x + 12, y + 8, x + 14, y + 4, x + 16, y + 8, k)
        tri(x + 20, y + 6, x + 22, y + 1, x + 25, y + 6, k)
        r(16, 10, 1, 1, k)
        r(18, 10, 1, 1, k)
        for ((a, b) in listOf(14 to 11, 18 to 14, 22 to 9, 23 to 13)) r(a, b, 1, 2, cor(255, 214, 110))
        for (j in 25 until alt) {
            val meia = 1 + (j - 25) * .9f
            val meio = 27 + sin((j - 25) * .55f) * 4
            var i = (meio - meia).toInt()
            while (i < meio + meia) {
                if (i >= 0 && i < l) {
                    px(x + i, y + j, if (j % 3 == 0 && abs(i - meio) < meia * .5f) cor(255, 206, 136) else cor(198, 110, 112))
                }
                i++
            }
        }
        r(0, 31, 15, alt - 31, cor(48, 42, 58))
        r(36, 30, l - 36, alt - 30, cor(48, 42, 58))
        for ((a, b, c) in listOf(Triple(3, 21, 13), Triple(8, 25, 10), Triple(40, 20, 14), Triple(35, 26, 8))) {
            for (j in 0 until c) {
                val meia = (j * .34f + (j % 3) * .5f).toInt()
                r(a - meia, b + j, meia * 2 + 1, 1, cor(24, 28, 38))
                if (meia > 1) px(x + a - meia, y + b + j, cor(60, 66, 70))
            }
            r(a, b + c, 1, 2, cor(24, 18, 24))
        }
        for ((a, b) in listOf(18 to 6, 37 to 4)) {
            px(x + a, y + b, k)
            px(x + a - 1, y + b - 1, k)
            px(x + a + 1, y + b - 1, k)
        }
    }

    /** Quadro 2: o retrato do cavaleiro. */
    private fun quadroDoCavaleiro(x: Int, y: Int, l: Int, alt: Int) {
        fun r(a: Int, b: Int, c: Int, e: Int, k: Int) = ret(x + a, y + b, c, e, k)
        val aco = cor(150, 160, 182)
        val luz = cor(220, 228, 240)
        val som = cor(86, 92, 120)
        val preto = cor(24, 18, 28)
        val ouro = cor(232, 188, 90)
        val pluma = cor(176, 38, 46)
        val plumaE = cor(132, 24, 38)
        r(0, 0, l, alt, cor(30, 52, 50))
        disco2(x + 12, y + 12, 11, cor(44, 72, 66))
        disco2(x + 12, y + 11, 7, cor(58, 90, 78))
        r(0, 30, l, alt - 30, cor(24, 40, 40))
        tri(x + 9, y + 7, x + 3, y + 1, x + 17, y + 2, pluma)
        r(3, 2, 3, 9, pluma)
        r(2, 7, 2, 7, plumaE)
        r(8, 2, 6, 2, cor(222, 70, 62))
        r(4, 3, 2, 4, cor(222, 70, 62))
        tri(x + 1, y + alt - 1, x + 6, y + 22, x + 10, y + alt - 1, plumaE)
        tri(x + 23, y + alt - 1, x + 18, y + 22, x + 14, y + alt - 1, plumaE)
        elipse(x + 12, y + 13, 6, 7, aco)
        r(6, 13, 13, 8, aco)
        r(16, 9, 3, 12, som)
        r(8, 8, 2, 5, luz)
        r(12, 6, 1, 8, luz)
        r(6, 13, 13, 1, ouro)
        r(7, 15, 11, 2, preto)
        r(12, 14, 1, 8, ouro)
        px(x + 9, y + 15, cor(255, 214, 120))
        for (i in 8 until 17 step 2) {
            px(x + i, y + 19, preto)
            px(x + i, y + 21, som)
        }
        r(8, 22, 9, 2, som)
        r(5, 24, 15, alt - 24, aco)
        r(16, 24, 4, alt - 24, som)
        elipse(x + 4, y + 27, 4, 4, aco)
        elipse(x + 20, y + 27, 4, 4, som)
        r(2, 24, 4, 1, luz)
        px(x + 3, y + 27, ouro)
        px(x + 20, y + 27, ouro)
        r(5, 24, 15, 1, ouro)
        tri(x + 9, y + 25, x + 15, y + 25, x + 12, y + alt - 1, pluma)
        r(11, 27, 3, 1, ouro)
        r(12, 26, 1, 4, ouro)
        r(7, 25, 1, alt - 25, luz)
    }

    /** Quadro 3: o corvo e a lua. */
    private fun quadroDoCorvo(x: Int, y: Int, l: Int, alt: Int) {
        fun r(a: Int, b: Int, c: Int, e: Int, k: Int) = ret(x + a, y + b, c, e, k)
        val k = cor(14, 10, 22)
        faixas(x, y, l, alt, intArrayOf(cor(22, 26, 56), cor(38, 48, 92), cor(62, 78, 122)))
        disco2(x + 8, y + 7, 5, cor(228, 230, 214))
        disco2(x + 6, y + 5, 1, cor(190, 196, 190))
        px(x + 10, y + 9, cor(190, 196, 190))
        for ((a, b) in listOf(1 to 2, 12 to 1, 2 to 11, 13 to 13)) px(x + a, y + b, cor(240, 236, 255))
        elipse(x + 7, y + 10, 3, 3, k)
        disco2(x + 9, y + 7, 2, k)
        r(11, 7, 2, 1, cor(240, 190, 80))
        px(x + 9, y + 6, cor(255, 80, 60))
        tri(x + 6, y + 9, x + 1, y + 15, x + 6, y + 13, k)
        r(5, 9, 3, 1, cor(70, 70, 120))
        r(7, 13, 1, 2, k)
        r(9, 13, 1, 2, k)
        r(0, 15, l, 1, k)
        r(3, 16, 4, 1, k)
        r(10, 14, 4, 1, k)
        px(x + 13, y + 13, k)
        r(0, alt - 1, l, 1, cor(20, 18, 34))
    }
}
