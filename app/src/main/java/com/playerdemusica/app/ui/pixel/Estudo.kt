package com.playerdemusica.app.ui.pixel

import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

private const val W = Cena.LARGURA
private const val H = Cena.ALTURA

internal val COURO = intArrayOf(
    cor(168, 44, 50), cor(46, 108, 80), cor(56, 84, 160), cor(152, 108, 38),
    cor(112, 54, 128), cor(150, 92, 56), cor(40, 100, 116), cor(122, 40, 62),
)

/** A vela só gasta cera entre estes dois momentos da música. */
private const val ACENDE = .36f
private const val APAGA = .95f

/** Listas: a biblioteca, com a coruja, a vela e, no auge, os livros voando. */
internal class Estudo : Cena() {
    private val coruja = Folha(34, 40)
    private val corujaCabeca = Folha(34, 40)
    private val livroAberto = Folha(44, 14)
    private val voador = Folha(26, 18)

    private fun livroDeLado(x: Int, y: Int, l: Int, a: Int, c: Int, filete: Boolean = true) {
        ret(x, y, l, a, c)
        ret(x, y, l, 1, tom(c, 1.4f))
        ret(x, y + a - 1, l, 1, tom(c, .6f))
        ret(x, y, 1, a, tom(c, .75f))
        ret(x + l - 2, y + 1, 2, a - 2, cor(228, 214, 180))
        if (filete) {
            ret(x + 3, y, 1, a, cor(232, 196, 110))
            ret(x + l - 5, y, 1, a, cor(232, 196, 110))
        }
    }

    override fun pintar() {
        val auge = augeDe()
        val noite = noiteDe()
        val c = paleta(p)
        val voa = suave(.6f, .74f, p) * (1 - suave(.9f, .97f, p))
        val acesa = p >= ACENDE && p < APAGA
        val dia = clamp(sin(PIF * clamp((p + .03f) / .53f)))
        blocos(0, 126, cor(62, 52, 76))
        janelaDoEstudo(c, noite)
        // A luz da janela desce sobre a mesa.
        val sol = p < .5f
        val u = if (sol) clamp((p + .03f) / .53f) else clamp((p - .45f) / .55f)
        for (y in 80 until 126) {
            val k = (y - 80) / 46f
            val cx = 97 + (.5f - u) * 30 * k
            val m = 20 + k * 12
            var x = ceil(cx - m).toInt()
            while (x < cx + m) {
                px(x, y, if (sol) cor(255, 224, 160) else cor(140, 166, 236), if (sol) .05f + dia * .12f else .08f * noite)
                x++
            }
        }
        // Assoalho e tapete.
        for (y in 126 until H) {
            val d0 = y - 92f
            for (x in 0 until W) {
                val col = floor((x - 97.5f) / d0 / .36f + 40).toInt()
                val ant = floor((x - 98.5f) / d0 / .36f + 40).toInt()
                var tinta = if (col and 1 == 1) cor(96, 60, 40) else cor(84, 52, 36)
                if (col != ant) tinta = cor(46, 28, 22)
                px(x, y, if (y < 129) tom(tinta, .55f) else tinta)
            }
        }
        elipse(97, 143, 66, 10, cor(96, 28, 40))
        elipse(97, 143, 62, 9, cor(214, 166, 88))
        elipse(97, 143, 60, 8, cor(132, 34, 48))
        elipse(97, 143, 40, 5, cor(52, 56, 104))
        estante(0, 56, 3, voa)
        estante(139, 56, 91, voa)
        // Escada encostada na estante.
        for (dx in intArrayOf(0, 11)) linha(30 + dx, 142, 43 + dx, 30, cor(176, 120, 70), 2)
        for (k in 1 until 9) {
            val y = 142 - k * 13
            val x = 30 + k * 1.5f
            ret(x + 1, y, 11, 2, cor(140, 92, 56))
            ret(x + 1, y, 11, 1, cor(200, 144, 88))
        }
        mesa()
        // Livro aberto, com as páginas curvas.
        val lv = livroAberto
        lv.limpa()
        lv.poli(pts(1, 11, 3, 4, 12, 2, 21, 5, 30, 2, 39, 4, 42, 11), cor(120, 30, 44))
        lv.poli(pts(3, 10, 5, 3, 13, 1, 21, 5, 21, 10, 12, 8)) { _, y -> if (y > 8) cor(214, 196, 160) else cor(244, 234, 208) }
        lv.poli(pts(22, 10, 22, 5, 30, 1, 38, 3, 40, 10, 31, 8)) { _, y -> if (y > 8) cor(196, 176, 144) else cor(232, 218, 190) }
        for (k in 0 until 3) {
            for (x in 7 until 19) if ((x * 3 + k) % 7 != 0) lv.p1(x, 4 + k * 2 - (if (x > 9 && x < 17) 1 else 0), cor(138, 118, 104))
            for (x in 24 until 37) if ((x * 5 + k) % 8 != 0) lv.p1(x, 4 + k * 2 - (if (x > 26 && x < 35) 1 else 0), cor(132, 112, 100))
        }
        if (tocando && (t % 5) < .9f) {
            val f = (t % 5) / .9f
            val xp = lerp(38f, 6f, f)
            val sobe = sin(f * PIF) * 7
            lv.poli(pts(21, 5, xp, 4 - sobe, xp, 9 - sobe * .5f, 21, 10), cor(252, 244, 222))
        }
        lv.contorna()
        lv.poe(this, 72, 99)
        ret(94, 108, 2, 7, cor(190, 44, 54))
        // Tinteiro arrolhado.
        disco2(121, 107, 3, cor(30, 26, 44))
        ret(119, 102, 5, 2, cor(60, 56, 84))
        ret(120, 100, 3, 2, cor(164, 112, 66))
        px(119, 106, cor(150, 160, 220))
        vela(acesa)
        // Pilha de livros que serve de poleiro, e a coruja.
        livroDeLado(36, 134, 34, 8, COURO[2])
        livroDeLado(39, 127, 30, 7, COURO[0])
        livroDeLado(37, 121, 32, 6, COURO[1])
        desenhaCoruja(36, 84)
        // Globo ao pé da estante.
        ret(160, 136, 12, 3, cor(130, 86, 48))
        ret(165, 130, 2, 6, cor(190, 146, 70))
        disco2(166, 122, 10, cor(46, 100, 140))
        disco2(163, 119, 3, cor(88, 142, 90))
        disco2(169, 125, 3, cor(88, 142, 90))
        disco2(171, 117, 1, cor(88, 142, 90))
        px(161, 116, cor(190, 230, 250))
        var a = -1.9f
        while (a < 1.9f) {
            px(166 + cos(a) * 12, 122 + sin(a) * 12, cor(232, 190, 100))
            a += .09f
        }
        // No auge os livros saem das estantes e rodam pela sala.
        if (voa > 0) livrosVoando(voa)
        // Poeira dourada no ar.
        var i = 0
        while (i < 12 + auge * 24) {
            val k = (t * .04f + acaso(i)) % 1
            px(
                60 + acaso(i + 2) * 76 + sin(t * .7f + i) * 5, 112 - k * (60 + auge * 40),
                if (i % 2 != 0) CLARO else cor(168, 196, 255), (1 - k) * (.35f + noite * .4f),
            )
            i++
        }
    }

    private fun vela(acesa: Boolean) {
        val vx = 131
        val base = 104
        val alt = 24 - (clamp((p - ACENDE) / (APAGA - ACENDE)) * 17).roundToInt()
        val gasto = 24 - alt
        val cera = cor(236, 228, 204)
        elipse(vx + 1, 109, 8, 2, cor(150, 110, 48))
        ret(vx - 6, 108, 15, 1, cor(240, 202, 120))
        ret(vx - 3, 105, 9, 3, cor(176, 132, 58))
        ret(vx - 4, 104, 11, 1, cor(240, 202, 120))
        disco2(vx + 10, 106, 3, cor(200, 154, 72))
        disco2(vx + 10, 106, 1, cor(60, 40, 30))
        val topo = base - alt
        ret(vx - 2, topo, 6, alt, cera)
        ret(vx - 2, topo, 1, alt, cor(252, 246, 228))
        ret(vx + 2, topo, 2, alt, cor(184, 166, 140))
        ret(vx - 2, topo, 6, 1, cor(255, 250, 232))
        if (gasto > 0) {
            ret(vx - 3, topo + 1, 1, min(alt - 1, 2 + (gasto shr 1)), cera)
            ret(vx + 4, topo + 2, 1, min(alt - 2, 1 + (gasto shr 2) * 2), cor(200, 184, 156))
            ret(vx - 1, topo + 1, 1, min(alt - 1, gasto shr 2), cor(255, 250, 232))
            elipse(vx + 1, base, 3 + (gasto shr 2), 1, cera)
        }
        ret(vx, topo - 2, 1, 2, cor(44, 30, 26))
        if (acesa) {
            lume(vx, topo - 5, 38, OURO, .3f, true)
            lume(vx, topo - 5, 13, CLARO, .3f, true)
            chama(vx, topo - 2, (3 + 4 * clamp((p - ACENDE) / .02f)).roundToInt(), 2)
        } else if (p >= APAGA) {
            for (i in 0 until 10) {
                val k = i / 10f
                px(vx + sin(k * 7 + t * 2) * (1 + k * 3), topo - 3 - i * 2, cor(196, 188, 206), (1 - k) * (1 - suave(.97f, 1f, p)) * .8f)
            }
        }
    }

    /** A mesa: tampo, saia com gaveta, pés torneados e passadeira. */
    private fun mesa() {
        elipse(97, 142, 46, 3, cor(8, 4, 12), .5f)
        for (x in intArrayOf(56, 133)) {
            ret(x, 118, 5, 24, cor(92, 54, 34))
            ret(x, 118, 1, 24, cor(158, 104, 62))
            for ((y, l) in listOf(121 to 7, 130 to 8, 140 to 7)) {
                ret(x - (l - 5) / 2f, y, l, 2, cor(132, 84, 52))
                ret(x - (l - 5) / 2f, y, l, 1, cor(178, 122, 76))
            }
        }
        ret(52, 110, 90, 4, cor(176, 122, 76))
        ret(52, 110, 90, 1, cor(224, 170, 110))
        ret(52, 114, 90, 1, cor(82, 46, 30))
        ret(55, 115, 84, 8, cor(124, 76, 46))
        ret(55, 122, 84, 1, cor(66, 36, 26))
        ret(80, 116, 34, 5, cor(104, 62, 38))
        ret(80, 116, 34, 1, cor(60, 32, 24))
        ret(95, 117, 5, 2, cor(232, 190, 100))
        px(95, 117, CLARO)
        for (x in 62 until 72 step 3) linha(x, 110, x + 2, 113, cor(150, 100, 62))
        ret(66, 108, 28, 2, cor(150, 34, 48))
        ret(66, 110, 8, 11, cor(132, 28, 44))
        ret(66, 110, 1, 11, cor(196, 60, 66))
        ret(66, 119, 8, 1, cor(232, 190, 100))
        for (x in 66 until 74 step 2) ret(x, 121, 1, 2, cor(232, 190, 100))
    }

    private fun livrosVoando(voa: Float) {
        lume(97, 100, 70, cor(132, 112, 255), .26f * voa, true)
        for (i in 0 until 60) {
            val a = i / 60f * 6.283f + t * .25f
            if (i % 3 != 0) px(97 + cos(a) * 56 * voa, 106 + sin(a) * 13, cor(255, 214, 130), voa * .8f)
        }
        for (i in 0 until 9) {
            val a = t * .32f + i * .698f
            val r = 34 + acaso(i) * 46
            val x = lerp(if (i % 2 != 0) 26f else 168f, 97 + cos(a) * r, voa).roundToInt()
            val y = lerp(40 + acaso(i + 9) * 60, 44 + sin(a * 1.6f + i) * 26 + acaso(i + 4) * 18, voa).roundToInt()
            val bate = (sin(t * 5 + i * 2) * 3).roundToInt()
            val c = COURO[i % 8]
            val b = voador
            b.limpa()
            b.poli(pts(13, 9, 2, 6 - bate, 1, 11 - bate, 13, 14), c)
            b.poli(pts(13, 9, 24, 6 - bate, 25, 11 - bate, 13, 14), tom(c, .8f))
            b.poli(pts(13, 8, 4, 4 - bate, 3, 9 - bate, 13, 12), cor(244, 234, 206))
            b.poli(pts(13, 8, 22, 4 - bate, 23, 9 - bate, 13, 12), cor(224, 210, 180))
            for (k in 0 until 2) {
                b.p1(7 + k * 3, 7 - (bate * (.6f - k * .25f)).roundToInt() + k, cor(138, 118, 104))
                b.p1(16 + k * 3, 9 - (bate * (.2f + k * .3f)).roundToInt() - k, cor(138, 118, 104))
            }
            b.rt(13, 8, 1, 7, cor(120, 86, 44))
            b.contorna()
            b.poe(this, x - 13, y - 9)
            for (k in 1 until 6) px(x - cos(a + 1.57f) * k * 3, y - sin(a + 1.57f) * k * 3 + k, cor(255, 222, 150), voa * (1 - k / 6f))
        }
    }

    private fun estante(x0: Int, l: Int, semente: Int, voa: Float) {
        val madeira = cor(92, 54, 34)
        val clara = cor(158, 104, 62)
        val escura = cor(52, 28, 22)
        val latao = cor(214, 166, 88)
        ret(x0, 0, l, 124, cor(26, 15, 14))
        for (andar in 0 until 5) {
            val base = 28 + andar * 23
            ret(x0 + 3, base - 20, l - 6, 3, cor(16, 9, 10))
            var x = x0 + 4
            var i = 0
            while (x < x0 + l - 6) {
                val k = semente + andar * 31 + i * 7
                val a = acaso(k)
                val c = COURO[(acaso(k + 3) * COURO.size).toInt()]
                if (a < .07f && x < x0 + l - 16) {
                    // Pilha deitada.
                    for (n in 0 until 3) livroDeLado(x + (n % 2), base - 4 - n * 4, 11 - n, 4, COURO[(k + n * 3) % 8], false)
                    x += 13
                } else if (a < .12f && x < x0 + l - 13) {
                    // Vidro de poção.
                    ret(x + 3, base - 13, 3, 4, cor(180, 200, 205))
                    ret(x + 2, base - 14, 5, 1, cor(120, 84, 50))
                    disco2(x + 4, base - 5, 4, cor(140, 190, 196))
                    disco2(x + 4, base - 4, 3, intArrayOf(cor(86, 190, 150), cor(186, 92, 190), cor(220, 120, 60))[((k % 3) + 3) % 3])
                    px(x + 2, base - 7, cor(236, 252, 255))
                    x += 11
                } else if (a < .16f && x < x0 + l - 13) {
                    // Ampulheta.
                    ret(x + 1, base - 13, 8, 2, cor(170, 124, 60))
                    ret(x + 1, base - 2, 8, 2, cor(170, 124, 60))
                    for (j in 0 until 9) {
                        val meia = abs(j - 4) * .7f + .5f
                        val teto = ceil(meia).toInt()
                        ret(x + 5 - teto, base - 11 + j, teto * 2, 1, if (j > 5) cor(232, 190, 110) else cor(150, 180, 196))
                    }
                    x += 12
                } else {
                    val la = 3 + (acaso(k + 1) * 3).toInt()
                    val al = 12 + (acaso(k + 2) * 7).toInt()
                    val saiu = voa > .05f && acaso(k + 5) < .18f
                    val torto = a > .93f && x < x0 + l - 14
                    if (torto) {
                        for (j in 0 until al - 2) ret(x + (j * .4f).roundToInt(), base - 1 - j, 4, 1, if (j % 9 == 3) cor(232, 196, 110) else c)
                        x += 10
                    } else {
                        if (!saiu) {
                            ret(x, base - al, la, al, c)
                            ret(x, base - al, 1, al, tom(c, 1.35f))
                            ret(x + la - 1, base - al, 1, al, tom(c, .62f))
                            ret(x, base - al, la, 1, tom(c, 1.2f))
                            ret(x + 1, base - al + 3, la - 2, 1, cor(236, 204, 124))
                            ret(x + 1, base - 5, la - 2, 1, cor(236, 204, 124))
                            if (la > 3) ret(x + 1, base - al + 6, la - 2, 3, tom(c, .72f))
                        }
                        x += la
                    }
                }
                i++
            }
            ret(x0, base, l, 1, clara)
            ret(x0, base + 1, l, 2, madeira)
            ret(x0, base + 3, l, 1, escura)
            ret(x0, base + 4, l, 2, cor(10, 6, 8), .45f)
        }
        // Montantes entalhados e cornija.
        for (x in intArrayOf(x0, x0 + l - 4)) {
            ret(x, 0, 4, 124, madeira)
            ret(x, 0, 1, 124, clara)
            ret(x + 3, 0, 1, 124, escura)
            for (y in 8 until 124 step 23) ret(x + 1, y + 22, 2, 3, latao)
        }
        ret(x0 - 2, 0, l + 4, 4, madeira)
        ret(x0 - 2, 3, l + 4, 1, clara)
        ret(x0 - 1, 4, l + 2, 2, escura)
        for (x in x0 + 1 until x0 + l step 5) ret(x, 1, 2, 2, latao)
        ret(x0 - 2, 122, l + 4, 5, madeira)
        ret(x0 - 2, 122, l + 4, 1, clara)
    }

    /** A janela de pedra, com o mesmo sol e a mesma lua de Canções. */
    private fun janelaDoEstudo(c: IntArray, noite: Float) {
        val sol = p < .5f
        val u = if (sol) clamp((p + .03f) / .53f) else clamp((p - .45f) / .55f)
        fun arco(x: Int, y: Int, x0: Int, x1: Int, y0: Int, y1: Int): Boolean {
            val r = (x1 - x0).toFloat()
            return if (y >= y0) {
                x >= x0 && x <= x1 && y <= y1
            } else {
                hypot((x - x0).toFloat(), (y - y0).toFloat()) <= r && hypot((x - x1).toFloat(), (y - y0).toFloat()) <= r
            }
        }
        fun vao(x: Int, y: Int) = arco(x, y, 77, 117, 42, 78)
        fun borda(x: Int, y: Int) = arco(x, y, 72, 122, 42, 83)
        for (y in 0..83) for (x in 72..122) {
            if (!borda(x, y) || vao(x, y)) continue
            var tinta = cor(138, 122, 142)
            if ((y >= 42 && y % 9 == 0) || (y < 42 && (x + y * 2) % 12 == 0)) {
                tinta = cor(76, 62, 88)
            } else if (!borda(x - 1, y) || !borda(x, y - 1)) {
                tinta = cor(186, 170, 180)
            } else if (vao(x - 1, y) || vao(x, y - 1)) {
                tinta = cor(178, 160, 166)
            } else if (x > 117) {
                tinta = cor(96, 82, 108)
            }
            px(x, y, tinta)
        }
        val ax = 74 + u * 46
        val ay = 62 - sin(PIF * u) * 42
        val astro = if (sol) cor(255, 234, 170) else mistura(cor(232, 236, 250), cor(255, 170, 140), augeDe())
        for (y in 0..78) for (x in 77..117) {
            if (!vao(x, y)) continue
            val k = clamp(y / 78f) * 2
            val n = min(1, k.toInt())
            val f = floor((k - n) * 5 + bayer(x, y)) / 5
            var tinta = mistura(c[n], c[n + 1], clamp(f))
            val dd = hypot(x - ax, y - ay)
            if (dd <= (if (sol) 5.4f else 5f)) {
                tinta = if (!sol && hypot(x - ax + 2, y - ay + 1) < 1.5f) tom(astro, .86f) else astro
            } else if (dd <= 8) {
                tinta = mistura(tinta, astro, .3f)
            } else if (noite > .3f && acaso(x * 31 + y * 17) < .03f) {
                tinta = mistura(tinta, cor(236, 232, 255), noite)
            }
            // Serras e um castelinho ao longe.
            val serra = 68 - max(0f, 9 - abs(x - 84) * .7f) - max(0f, 7 - abs(x - 112) * .6f) + sin(x * .5f)
            if (y > serra) tinta = c[3]
            if (y > 73 + sin(x * .3f) * 1.5f) tinta = c[5]
            if ((x in 108..110 && y in 56..68) || (x in 111..113 && y in 61..68) || (x == 109 && y >= 52)) tinta = c[5]
            if (noite > .4f && x == 109 && y == 60) tinta = cor(255, 200, 110)
            px(x, y, tinta)
        }
        val ferro = cor(34, 22, 30)
        for (y in 2..78) for (x in 77..117) {
            if (!vao(x, y)) continue
            if (x == 97 || y == 42 || (y > 42 && (y - 42) % 18 == 0)) {
                px(x, y, ferro)
            } else if (y < 42 && (
                    abs(hypot(x - 87f, y - 42f) - 10) < .6f ||
                        abs(hypot(x - 107f, y - 42f) - 10) < .6f ||
                        abs(hypot(x - 97f, y - 22f) - 8) < .6f
                    )
            ) {
                px(x, y, ferro)
            } else if (x == 87 || x == 107) {
                px(x, y, ferro, .45f)
            }
        }
        // Peitoril com um vaso e um livro esquecido.
        ret(68, 79, 59, 5, cor(160, 142, 160))
        ret(68, 79, 59, 1, cor(208, 192, 198))
        ret(68, 83, 59, 1, cor(76, 62, 88))
        ret(70, 84, 55, 2, cor(12, 8, 18), .5f)
        ret(80, 74, 7, 5, cor(164, 88, 56))
        ret(79, 73, 9, 2, cor(196, 112, 70))
        for ((x, y) in listOf(81 to 68, 85 to 69, 83 to 65, 79 to 70, 87 to 71)) {
            linha(83, 73, x, y, cor(54, 104, 66))
            disco2(x, y, 1, cor(96, 150, 88))
        }
        livroDeLado(105, 76, 14, 3, COURO[0], false)
    }

    /** A coruja: rosto em disco, tufos, penas em camadas e garras no poleiro de livros. */
    private fun desenhaCoruja(x0: Int, y0: Int) {
        val voa = suave(.62f, .72f, p) * (1 - suave(.9f, .96f, p))
        val pisca = (t * 10).toInt() % 47 < 2
        val olha = if ((t % 9) < 1.6f) -1 else if ((t % 9) > 6 && (t % 9) < 7.4f) 1 else 0
        val ar = if ((t / 3.4f) % 1 < .45f) 1 else 0
        val pena = cor(140, 90, 54)
        val escura = cor(96, 56, 38)
        val clara = cor(184, 130, 76)
        val creme = cor(240, 218, 170)
        val creme2 = cor(214, 180, 130)
        val olho = cor(255, 196, 70)
        val bico = cor(232, 170, 70)
        val f = coruja
        f.limpa()
        if (voa > .3f) {
            val bate = (sin(t * 4) * 3).roundToInt()
            for (s in intArrayOf(-1, 1)) {
                val b = 17 + s * 7
                f.poli(pts(b, 20, b + s * 10, 12 + bate, b + s * 9, 19 + bate, b + s * 11, 22 + bate, b + s * 7, 24, b + s * 8, 28, b, 29)) { x, y ->
                    if ((y + abs(x - 17)) % 5 < 2) escura else pena
                }
            }
            f.contorna()
        }
        f.poli(pts(12, 32, 22, 32, 20, 39, 17, 36, 14, 39)) { x, _ -> if (x % 3 == 0) escura else pena }
        f.oval(17, 25 - ar / 2f, 9.5f, 10 + ar / 2f) { _, _, u, v -> if (u < -.55f && v < .2f) clara else if (u > .6f) escura else pena }
        f.oval(17, 27, 6, 7.5f) { x, y, _, _ ->
            if ((x + (y shr 1) * 2) % 4 == 0 && y % 3 == 0) escura else if ((x + y) % 2 == 0 && y % 3 == 1) creme2 else creme
        }
        if (voa <= .3f) {
            for (s in intArrayOf(-1, 1)) {
                f.poli(pts(17 + s * 6, 19, 17 + s * 10, 24, 17 + s * 9, 33, 17 + s * 6, 35, 17 + s * 5, 28)) { x, y ->
                    if ((y + (x and 1)) % 4 == 0) clara else if (s > 0) escura else tom(escura, 1.15f)
                }
            }
        }
        f.contorna()
        val h = corujaCabeca
        h.limpa()
        val hx = 17 + olha
        h.poli(pts(hx - 10, 3 - ar, hx - 4, 7, hx - 9, 11), escura)
        h.poli(pts(hx + 10, 3 - ar, hx + 4, 7, hx + 9, 11), escura)
        h.oval(hx, 13 - ar, 10, 8.5f) { x, _, u, v -> if (v < -.6f && (x - hx + 30) % 3 == 0) escura else if (u < -.5f) clara else pena }
        h.oval(hx - 4, 14 - ar, 4.6f, 4.8f, creme)
        h.oval(hx + 4, 14 - ar, 4.6f, 4.8f, creme)
        h.contorna()
        for (dx in intArrayOf(-4, 4)) {
            if (pisca) {
                h.rt(hx + dx - 2, 14 - ar, 5, 1, escura)
                h.rt(hx + dx - 1, 15 - ar, 3, 1, creme2)
            } else {
                h.oval(hx + dx, 14 - ar, 2.6f, 2.6f, olho)
                h.oval(hx + dx + olha * .6f, 14 - ar, 1.4f, 1.6f, cor(20, 10, 14))
                h.p1(hx + dx - 1 + olha, 13 - ar, cor(255, 252, 235))
            }
        }
        h.rt(hx - 7, 9 - ar, 5, 1, escura)
        h.rt(hx + 3, 9 - ar, 5, 1, escura)
        h.p1(hx - 2, 10 - ar, escura)
        h.p1(hx + 2, 10 - ar, escura)
        h.rt(hx, 10 - ar, 1, 6, creme2)
        h.rt(hx - 1, 17 - ar, 3, 2, bico)
        h.p1(hx, 19 - ar, bico)
        h.p1(hx, 20 - ar, cor(150, 100, 40))
        f.junta(h)
        f.poe(this, x0, y0)
        // Garras por cima da borda do livro.
        for (dx in intArrayOf(12, 20)) {
            ret(x0 + dx - 1, y0 + 35, 5, 2, bico)
            for (k in intArrayOf(0, 2, 4)) ret(x0 + dx - 1 + k, y0 + 37, 1, 2, cor(80, 50, 26))
        }
    }
}
