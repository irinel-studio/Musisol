package com.playerdemusica.app.ui.pixel

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

private const val W = Cena.LARGURA
private const val H = Cena.ALTURA
private const val AGUA = 124

private const val CEU = 0
private const val SERRA1 = 1
private const val SERRA2 = 2
private const val MATA = 3
private const val ROCHA = 4
private const val ROCHA_L = 5
private const val PEDRA = 6
private const val PEDRA_L = 7
private const val PEDRA_E = 8
private const val TELHA = 9
private const val TELHA_L = 10
private const val PONTE = 11
private const val PONTE_L = 12
private const val FRENTE = 13
private const val FRENTE_L = 14

private class Janela(val x: Int, val y: Int, val alta: Int, val ordem: Float, val larga: Int = 2)

/** Canções: o castelo à beira da água, do amanhecer à noite. */
internal class Castelo : Cena() {
    private val mapa = ByteArray(W * H)
    private val janelas = ArrayList<Janela>()

    init {
        desenharMapa()
    }

    private fun m(x: Int, y: Int): Int = if (x in 0 until W && y in 0 until H) mapa[y * W + x].toInt() else -1

    override fun ehCeu(x: Int, y: Int): Boolean = m(x, y) == CEU

    private fun soCeu(x: Float, y: Float): Boolean = x >= 0 && x < W && y >= 0 && y < H && m(x.toInt(), y.toInt()) == CEU

    private fun poe(x: Int, y: Int, v: Int) {
        if (x in 0 until W && y in 0 until H) mapa[y * W + x] = v.toByte()
    }

    private fun caixa(x: Int, y: Int, l: Int, a: Int, v: Int) {
        for (j in 0 until a) for (i in 0 until l) poe(x + i, y + j, v)
    }

    private class Rng(private var s: Long) {
        fun proximo(): Float {
            s = s * 16807L % 2147483647L
            return (s / 2147483647.0).toFloat()
        }
    }

    private fun serra(base: Float, amp: Float, passo: Float, semente: Long, v: Int) {
        val g = Rng(semente)
        val n = ceil(W / passo).toInt() + 2
        val picos = FloatArray(n) { base - g.proximo() * amp }
        var ruido = 0f
        for (x in 0 until W) {
            val k = x / passo
            val i = k.toInt()
            ruido = (ruido + (g.proximo() - .5f) * 1.6f).coerceIn(-2f, 2f)
            var y = (lerp(picos[i], picos[i + 1], k - i) + ruido).roundToInt()
            while (y < AGUA) {
                poe(x, y, v)
                y++
            }
        }
    }

    private fun torre(x: Int, topo: Int, l: Int, base: Int, telhado: Int, ameia: Boolean = false) {
        caixa(x, topo, l, base - topo, PEDRA)
        caixa(x, topo, max(1, l shr 2), base - topo, PEDRA_L)
        val terco = max(1, l / 3)
        caixa(x + l - terco, topo, terco, base - topo, PEDRA_E)
        var y = topo + 5
        while (y < base - 2) {
            var i = x + 1 + ((y shr 2) % 2) * 3
            while (i < x + l - 2) {
                if (acaso(i * y) < .6f) caixa(i, y, 2, 1, PEDRA_E)
                i += 6
            }
            y += 4
        }
        caixa(x - 1, topo, l + 2, 2, PEDRA_L)
        caixa(x - 1, topo + 2, l + 2, 1, PEDRA_E)
        if (telhado > 0) {
            val cx = x + (l - 1) / 2f
            for (i in 0 until telhado) {
                val k = (i + 1f) / telhado
                val meia = (l / 2f + 1.6f) * k.pow(1.25f)
                val linha = topo - telhado + i
                for (ponto in (cx - meia).roundToInt()..(cx + meia).roundToInt()) {
                    poe(ponto, linha, if (ponto < cx - meia * .25f) TELHA_L else TELHA)
                }
            }
            caixa(cx.roundToInt(), topo - telhado - 4, 1, 4, PEDRA_L)
        }
        if (ameia) {
            var i = x - 1
            while (i < x + l) {
                caixa(i, topo - 2, 2, 2, PEDRA_L)
                i += 4
            }
        }
    }

    private fun jan(x: Int, y: Int, alta: Boolean = false) {
        janelas += Janela(x, y, if (alta) 5 else 3, acaso(x * 13 + y))
    }

    private fun desenharMapa() {
        serra(104f, 46f, 34f, 11, SERRA1)
        serra(114f, 26f, 23f, 47, SERRA2)
        // Mata baixa ao longe.
        val g = Rng(91)
        var x = 0
        while (x < W) {
            val alt = (3 + g.proximo() * 7).toInt()
            for (i in 0 until alt) {
                val meia = ceil(i / 3f).toInt()
                caixa(x - meia, AGUA - alt - 2 + i, meia * 2 + 1, 1, MATA)
            }
            x += 2
        }
        caixa(0, AGUA - 3, W, 3, MATA)
        // Rochedo do castelo.
        for (px0 in 92 until 190) {
            val borda = min(1f, min((px0 - 92) / 10f, (190 - px0) / 14f))
            val topo = (AGUA - borda * (27 + 3 * sin(px0 * .19f)) - acaso(px0) * 2).roundToInt()
            for (y in topo until AGUA) poe(px0, y, ROCHA)
            poe(px0, topo, ROCHA_L)
        }
        for (i in 0 until 34) {
            val rx = (96 + acaso(i * 3) * 86).toInt()
            val ry = (100 + acaso(i * 7) * 20).toInt()
            val c = (3 + acaso(i) * 6).toInt()
            for (j in 0 until c) if (m(rx, ry + j) == ROCHA) poe(rx - (j shr 2), ry + j, ROCHA_L)
        }
        torre(101, 80, 9, 100, 13)
        jan(104, 85)
        jan(104, 92)
        torre(174, 70, 10, 104, 20)
        jan(178, 76, true)
        jan(178, 87)
        caixa(108, 82, 68, 22, PEDRA)
        caixa(108, 82, 68, 1, PEDRA_L)
        for (i in 108 until 176 step 5) caixa(i, 79, 3, 3, PEDRA_L)
        for (y in 87 until 101 step 4) {
            var i = 110 + ((y shr 2) % 2) * 4
            while (i < 174) {
                caixa(i, y, 3, 1, PEDRA_E)
                i += 8
            }
        }
        torre(118, 66, 14, 100, 0, true)
        jan(122, 72, true)
        jan(127, 72, true)
        jan(122, 85)
        torre(154, 58, 13, 100, 26)
        jan(159, 64, true)
        jan(159, 76, true)
        jan(163, 88)
        torre(134, 44, 19, 100, 31)
        jan(139, 50, true)
        jan(146, 50, true)
        jan(139, 63, true)
        jan(146, 63, true)
        jan(142, 76)
        torre(130, 56, 5, 76, 11)
        jan(132, 60)
        torre(169, 62, 4, 80, 9)
        // Portão e escada.
        for (y in 88 until 101) for (px0 in 139 until 149) {
            if (y > 92 || hypot(px0 - 143.5f, y - 93f) < 5.2f) poe(px0, y, PEDRA_E)
        }
        janelas += Janela(141, 93, 8, .05f, 6)
        for (i in 0 until 9) caixa(139 - i * 3, 101 + i * 2, 10, 1, PONTE_L)
        // Ponte de arcos.
        caixa(0, 111, 104, AGUA - 111, PONTE)
        caixa(0, 111, 104, 1, PONTE_L)
        for (px0 in 2 until 102 step 5) {
            caixa(px0, 108, 2, 3, PONTE)
            poe(px0, 108, PONTE_L)
            poe(px0 + 1, 108, PONTE_L)
        }
        caixa(0, 109, 104, 1, PONTE)
        for (cx in intArrayOf(15, 43, 71, 95)) {
            for (y in 114 until AGUA) for (px0 in cx - 10..cx + 10) {
                val r = if (cx == 95) 7f else 10f
                val u = (px0 - cx) / r
                val v = (y - AGUA) / 10f
                if (u * u + v * v <= 1f && m(px0, y) == PONTE) poe(px0, y, CEU)
            }
        }
        // Primeiro plano: árvore seca à esquerda e pedras.
        val r = Rng(8)
        fun galho(gx: Float, gy: Float, c: Float, a: Float, grosso: Float) {
            if (c < 4) return
            val x2 = gx + kotlin.math.cos(a) * c
            val y2 = gy + sin(a) * c
            var i = 0
            while (i <= c) {
                caixa(
                    (lerp(gx, x2, i / c) - grosso / 2).roundToInt(),
                    lerp(gy, y2, i / c).roundToInt(),
                    max(1, grosso.roundToInt()), 1, FRENTE,
                )
                i++
            }
            galho(x2, y2, c * (.68f + r.proximo() * .12f), a - .3f - r.proximo() * .55f, grosso * .62f)
            galho(x2, y2, c * (.6f + r.proximo() * .14f), a + .25f + r.proximo() * .55f, grosso * .62f)
        }
        galho(3f, 146f, 30f, -1.42f, 7f)
        for ((cx, cy, rx, ry) in listOf(intArrayOf(6, 150, 26, 12), intArrayOf(190, 150, 30, 15), intArrayOf(170, 151, 14, 7)).map { Pedra(it) }) {
            for (y in cy - ry until H) for (px0 in cx - rx until cx + rx) {
                val u = (px0 - cx) / rx.toFloat()
                val v = (y - cy) / ry.toFloat()
                if (u * u + v * v < 1 + acaso(px0 * y) * .12f) {
                    poe(px0, y, FRENTE)
                    if (m(px0, y - 1) != FRENTE && px0 >= 0 && px0 < W) poe(px0, y, FRENTE_L)
                }
            }
        }
        // Acabamento: pedras marcadas, fiadas de telha, chaminé, hera, pinheiros e gruta da cascata.
        fun troca(tx: Int, ty: Int, de: Int, para: Int) {
            if (m(tx, ty) == de) poe(tx, ty, para)
        }
        for (y in 40 until 112) for (px0 in 100 until 186) {
            val a = acaso(px0 * 3.1 + y * 17.7)
            if (a < .045f) {
                troca(px0, y, PEDRA, PEDRA_L)
                troca(px0 + 1, y, PEDRA, PEDRA_L)
            } else if (a > .965f) {
                troca(px0, y, PEDRA, PEDRA_E)
                troca(px0 + 1, y, PEDRA, PEDRA_E)
            }
            if ((y + ((px0 shr 2) and 1)) % 3 == 0) {
                troca(px0, y, TELHA, PEDRA_E)
                troca(px0, y, TELHA_L, TELHA)
            }
        }
        caixa(112, 73, 4, 7, PEDRA)
        caixa(112, 73, 1, 7, PEDRA_L)
        caixa(111, 72, 6, 1, PEDRA_E)
        for (h in listOf(intArrayOf(110, 99, 5, 6), intArrayOf(174, 100, 3, 9), intArrayOf(153, 101, 4, 4), intArrayOf(134, 99, 2, 7), intArrayOf(96, 108, 4, 3))) {
            val (cx, cy, rx, ry) = Pedra(h)
            for (y in cy - ry..cy + ry) for (px0 in cx - rx..cx + rx) {
                val u = (px0 - cx) / rx.toFloat()
                val v = (y - cy) / ry.toFloat()
                if (u * u + v * v < 1 && acaso(px0 * 7 + y * 3) < .68f && m(px0, y) > CEU) poe(px0, y, MATA)
            }
        }
        for (pinho in listOf(intArrayOf(95, 110, 11), intArrayOf(101, 106, 8), intArrayOf(157, 113, 13), intArrayOf(151, 117, 9), intArrayOf(185, 104, 12), intArrayOf(180, 112, 9), intArrayOf(122, 116, 7))) {
            val (cx, base, alt) = pinho
            for (i in 0 until alt) {
                val meia = floor(i * .34f + (i % 3) * .4f).toInt()
                caixa(cx - meia, base - alt + i, meia * 2 + 1, 1, MATA)
            }
        }
        for (y in 107 until AGUA) {
            val meia = if (y < 111) y - 106 else 4
            caixa(167 - meia, y, meia * 2, 1, PEDRA_E)
        }
    }

    private data class Pedra(val cx: Int, val cy: Int, val rx: Int, val ry: Int) {
        constructor(v: IntArray) : this(v[0], v[1], v[2], v[3])
    }

    private fun nuvem(x0: Int, y0: Int, l: Int, alt: Int, n: Int, c: Int, borda: Int) {
        val x = ((x0 + t * (1.2f + n * .4f)) % (W + l * 2)) - l
        for (j in -alt..alt) {
            val meia = l / 2f * (1 - (j * j).toFloat() / (alt * alt + 2)) * (if (j < 0) .75f else 1f)
            var i = (-meia).toInt()
            while (i < meia) {
                val fx = x + i + sin(j * 1.7f + n) * 4
                val fy = y0 + j
                if (fx >= 0 && fx < W && fy >= 0 && fy < H && m(fx.toInt(), fy) == CEU) {
                    val dz = bayer(fx.toInt(), fy)
                    if (abs(i) / meia < .75f || dz > .5f) px(fx, fy, if (j >= alt - 1) borda else c, .55f)
                }
                i++
            }
        }
    }

    override fun pintar() {
        val c = paleta(p)
        val alto = c[0]
        val meio = c[1]
        val horiz = c[2]
        val noite = noiteDe()
        val auge = augeDe()
        // Céu e materiais.
        var i = 0
        for (y in 0 until H) {
            val k = clamp(y / 112f) * 2
            for (x in 0 until W) {
                val v = mapa[i].toInt()
                var cores: Int
                if (v == CEU) {
                    val f = floor(k * 7 + bayer(x, y)) / 7
                    cores = if (f < 1) mistura(alto, meio, f) else mistura(meio, horiz, clamp(f - 1))
                } else {
                    cores = c[v + 2]
                    // Bruma que separa os planos.
                    if ((v == SERRA1 || v == SERRA2) && y > 84) {
                        val n = floor(clamp((y - 84) / 36f) * 4 + bayer(x, y)) / 4
                        if (n > 0) cores = mistura(cores, horiz, n * (if (v == SERRA1) .55f else .32f))
                    }
                }
                d[i] = cores or OPACO
                i++
            }
        }
        // No auge: um véu de aurora e, de vez em quando, uma estrela cadente.
        if (auge > 0) {
            for (x in 0 until W) {
                val topo = 14 + sin(x * .031f + t * .22f) * 9 + sin(x * .083f - t * .13f) * 4
                val alt = 20 + sin(x * .05f + t * .17f) * 7
                val raio = .75f + .25f * sin(x * .55f + sin(x * .09f + t * .4f) * 3)
                var j = 0
                while (j < alt + 16) {
                    val y = (topo + j).roundToInt()
                    if (soCeu(x.toFloat(), y.toFloat())) {
                        val f = if (j < alt) (j / alt).pow(1.6f) else 1 - (j - alt) / 16
                        val n = floor(f * raio * 4 + bayer(x, y) * .8f) / 4
                        if (n > 0) px(x, y, if (j < alt * .55f) cor(150, 110, 220) else cor(96, 226, 190), n * .34f * auge)
                    }
                    j++
                }
            }
            for (k in 0 until 2) {
                val fase = (t * .16f + k * .5f) % 1
                val n = floor(t * .16f + k * .5f).toInt()
                if (fase < .22f) {
                    val x = 30 + acaso(n * 3 + k) * 140 - fase * 150
                    val y = 8 + acaso(n * 5 + k) * 30 + fase * 75
                    for (j in 0 until 14) {
                        if (soCeu(x + j * 1.4f, y - j * .7f)) px(x + j * 1.4f, y - j * .7f, cor(255, 240, 214), auge * (1 - j / 14f))
                    }
                }
            }
        }
        // Estrelas, sol e lua.
        for (n in 0 until 110) {
            val x = (acaso(n) * W).toInt()
            val y = (acaso(n + 200) * 80).toInt()
            val v = noite * (.35f + .65f * abs(sin(t * 1.3f + n)))
            if (soCeu(x.toFloat(), y.toFloat()) && v > .2f) {
                px(x, y, cor(236, 232, 255), v)
                if (n % 17 == 0 && v > .8f) {
                    val halo = cor(170, 176, 230)
                    px(x - 1, y, halo, .6f)
                    px(x + 1, y, halo, .6f)
                    px(x, y - 1, halo, .6f)
                    px(x, y + 1, halo, .6f)
                }
            }
        }
        fun astroX(u: Float) = lerp(6f, W - 6f, u)
        fun astroY(u: Float) = 112 - sin(PIF * u) * 88
        // O sol faz a primeira metade da música; a lua, a segunda.
        val uSol = (p + .03f) / .53f
        if (uSol < 1) {
            val sx = astroX(uSol)
            val sy = astroY(uSol)
            val alt = sin(PIF * uSol)
            val disco = cor(255, lerp(186f, 246f, alt).toInt(), lerp(116f, 196f, alt).toInt().coerceIn(0, 255))
            lume(sx, sy, 30 + batida * 3, cor(255, lerp(150f, 230f, alt).toInt().coerceIn(0, 255), lerp(90f, 170f, alt).toInt().coerceIn(0, 255)), .34f, true)
            for (j in -10..10) for (z in -10..10) {
                if (z * z + j * j <= 105 && soCeu(sx + z, sy + j)) px(sx + z, sy + j, disco)
            }
        }
        val uLua = (p - .45f) / .55f
        if (uLua > 0) {
            val lx = astroX(uLua)
            val ly = astroY(uLua)
            val raio = 15
            val luz = mistura(cor(232, 236, 250), cor(255, 188, 160), auge)
            val sombra = mistura(cor(190, 198, 228), cor(220, 140, 128), auge)
            lume(lx, ly, 42 + batida * 3, mistura(cor(110, 128, 200), cor(190, 60, 60), auge), .3f * noite, true)
            for (j in -raio..raio) for (z in -raio..raio) {
                val r = hypot(z.toFloat(), j.toFloat())
                if (r > raio + .3f || !soCeu(lx + z, ly + j)) continue
                px(lx + z, ly + j, if (z + j * .6f > raio * .55f && bayer(z, j) < .6f) sombra else luz)
            }
            for (cratera in CRATERAS) {
                val (a, b, r) = cratera
                for (j in -r..r) for (z in -r..r) {
                    if (z * z + j * j <= r * r && soCeu(lx + a + z, ly + b + j)) px(lx + a + z, ly + b + j, sombra, .85f)
                }
            }
        }
        nuvem(20, 26, 44, 4, 0, meio, horiz)
        nuvem(92, 44, 58, 5, 1, meio, horiz)
        nuvem(150, 18, 36, 3, 2, meio, horiz)
        nuvem(60, 66, 70, 4, 3, meio, horiz)
        // A borda virada para o astro fica acesa.
        run {
            val deSol = uSol < 1 && p < .5f
            val u = if (deSol) uSol else uLua
            val cx = lerp(6f, W - 6f, clamp(u))
            val corLuz = if (deSol) mistura(horiz, cor(255, 232, 180), .45f) else mistura(cor(150, 170, 236), cor(240, 130, 120), auge)
            for (y in 30 until AGUA) for (x in 1 until W - 1) {
                val v = m(x, y)
                if (v < ROCHA || v > TELHA_L) continue
                val lado = if (x < cx) 1 else -1
                if (m(x + lado, y) == CEU) {
                    px(x, y, corLuz, if (deSol) .6f else .5f)
                } else if (m(x, y - 1) == CEU) {
                    px(x, y, corLuz, .3f)
                } else if (m(x + lado * 2, y) == CEU) {
                    px(x, y, corLuz, .18f)
                }
            }
            for (x in 0 until W) {
                for (y in 40 until AGUA) {
                    if (m(x, y) == SERRA1) {
                        px(x, y, corLuz, .3f)
                        px(x, y + 1, corLuz, .14f)
                        break
                    }
                }
            }
        }
        // Fumaça calma da chaminé.
        val fumo = mistura(meio, cor(214, 206, 220), .55f)
        for (n in 0 until 6) {
            val k = (t * .09f + n / 6f) % 1
            val x = 113 + k * k * 16 + sin(k * 7 + n) * 2
            val y = 71 - k * 26
            val r = (1 + k * 2.6f).toInt()
            for (j in -r..r) for (z in -r..r) {
                if (z * z + j * j <= r * r && soCeu(x + z, y + j)) px(x + z, y + j, fumo, .5f * (1 - k))
            }
        }
        // Janelas: acendem uma a uma.
        janelas.forEachIndexed { n, j ->
            val acesa = p > .4f + j.ordem * .16f && p < .89f + j.ordem * .1f
            if (!acesa) {
                ret(j.x, j.y, j.larga, j.alta, c[10])
            } else {
                val pisca = acaso(n * 31 + q / 4) < .07f
                lume(j.x + j.larga / 2f, j.y + j.alta / 2f, if (j.larga > 2) 17 else 8, OURO, (.28f + batida * .16f) * (if (pisca) .6f else 1f))
                ret(j.x, j.y, j.larga, j.alta, if (pisca) cor(196, 120, 60) else cor(255, 186, 86))
                ret(j.x, j.y, j.larga, max(1, j.alta shr 1), if (pisca) cor(228, 160, 90) else cor(255, 228, 150))
                if (j.larga == 2 && j.alta > 4) ret(j.x, j.y + 2, j.larga, 1, cor(150, 80, 48))
            }
        }
        // Bandeiras no alto das torres.
        for ((n, b) in BANDEIRAS.withIndex()) {
            val (x, y) = b
            for (k in 0 until 11) {
                val o = if (tocando) (sin(t * 5 - k * .7f + n) * (k / 5f)).roundToInt() else 0
                ret(x + 1 + k, y + o, 1, if (k > 8) 2 else 4, if (k < 5) cor(190, 52, 60) else cor(138, 30, 46))
            }
        }
        // Lampiões da ponte: o acendedor passa e acende.
        val anda = clamp((p - .39f) / .15f)
        val ax = anda * 96
        for ((n, x) in intArrayOf(12, 36, 60, 84).withIndex()) {
            val aceso = ax > x - 2 && p > .39f && p < .92f + n * .015f
            ret(x, 100, 1, 8, c[14])
            ret(x - 1, 97, 3, 3, cor(20, 16, 28))
            if (aceso) {
                val treme = acaso(q + n) * 1.5f
                lume(x, 99, 15 + batida * 5 + treme, OURO, .5f, true)
                ret(x - 1, 98, 3, 2, CLARO)
                px(x, 97, OURO)
            } else {
                px(x, 98, c[14])
            }
        }
        if (p > .385f && p < .66f) {
            val x = if (anda < 1) ax else 96 + (p - .54f) * 130
            val passo = (q shr 1) and 1
            val escuro = cor(14, 9, 20)
            ret(x - 2, 103, 5, 7, escuro)
            ret(x - 1, 100, 3, 3, escuro)
            px(x - 3, 104, escuro)
            ret(x - 2, 103, 1, 6, cor(132, 40, 54))
            px(x + 1, 101, cor(214, 160, 128))
            ret(x - 1 + passo, 110, 1, 1, escuro)
            ret(x + 1 - passo, 110, 1, 1, escuro)
            linha(x + 2, 106, x + 5, 97, cor(120, 90, 60))
            lume(x + 5, 96, 6, OURO, .7f, true)
            px(x + 5, 96, CLARO)
        }
        // A cascata que sai da gruta do rochedo.
        run {
            val agua = mistura(horiz, cor(214, 234, 250), .6f)
            val funda = mistura(meio, cor(120, 150, 200), .5f)
            for (y in 109 until AGUA) for (x in 165 until 169) {
                val f = (y - t * 16 + x * 5) % 7
                px(x, y, if ((f + 7) % 7 < 3) agua else funda, if (y < 111) .6f else .95f)
            }
            ret(165, 109, 4, 1, CLARO, .6f)
        }
        // Água: o mundo de cima, de cabeça para baixo, tremendo.
        for (y in AGUA until H) {
            val j = y - AGUA
            val sy = max(0, AGUA - 1 - (j * 1.7f).roundToInt())
            val tremor = (sin(j * .9f + t * 2.2f) * (j * .11f + .4f) + sin(j * .37f - t * 1.3f) * 1.4f).roundToInt()
            for (x in 0 until W) {
                val v = m(x, y)
                if (v == FRENTE || v == FRENTE_L) continue
                val origem = d[sy * W + (x + tremor).coerceIn(0, W - 1)]
                val f = .66f - j * .008f
                d[y * W + x] = OPACO or cor(
                    (((origem shr 16) and 255) * f + ((alto shr 16) and 255) * .12f).toInt().coerceIn(0, 255),
                    (((origem shr 8) and 255) * f + ((alto shr 8) and 255) * .14f).toInt().coerceIn(0, 255),
                    ((origem and 255) * f + (alto and 255) * .22f + 6).toInt().coerceIn(0, 255),
                )
                if (j % 4 == 1 && sin(x * .21f + j * 2.1f + t * 1.8f) > .93f - batida * .12f) ret(x, y, 3, 1, horiz, .55f)
            }
        }
        ret(0, AGUA, W, 1, horiz, .35f)
        // O caminho de luz do sol ou da lua sobre a água.
        run {
            val deSol = uSol < 1 && p < .5f
            val u = if (deSol) uSol else uLua
            if (u > 0 && u < 1) {
                val cx = lerp(6f, W - 6f, u)
                val brilho = if (deSol) cor(255, 222, 160) else mistura(cor(214, 224, 255), cor(255, 160, 140), auge)
                for (j in 1 until H - AGUA step 2) {
                    val meia = (2 + j * .28f + sin(t * 2.4f + j * 1.9f) * 2).roundToInt()
                    val dx = (sin(t * 1.7f + j * 1.3f) * (1 + j * .1f)).roundToInt()
                    ret(cx.roundToInt() + dx - meia, AGUA + j, meia * 2, 1, brilho, .6f - j * .012f)
                }
            }
        }
        // Espuma onde a cascata cai.
        for (k in 0 until 9) {
            val a = (t * 1.3f + acaso(k)) % 1
            px(167 + (acaso(k + 3) - .5f) * (4 + a * 9), AGUA - 1 + sin(a * PIF) * -3 + a * 2, cor(232, 244, 255), 1 - a)
        }
        for (k in 0 until 3) {
            val a = (t * .5f + k / 3f) % 1
            val meia = 3 + a * 9
            ret((167 - meia).roundToInt(), AGUA + 2 + k, 3, 1, cor(214, 232, 250), .6f * (1 - a))
            ret((167 + meia - 3).roundToInt(), AGUA + 2 + k, 3, 1, cor(214, 232, 250), .6f * (1 - a))
        }
        // Juncos na margem.
        for ((n, junco) in JUNCOS.withIndex()) {
            val (x, alt) = junco
            for (j in 0 until alt) {
                val o = (sin(t * 1.1f + n) * j / alt * 1.6f).roundToInt()
                px(x + o, 147 - j, cor(14, 9, 18))
            }
            val o = (sin(t * 1.1f + n) * 1.6f).roundToInt()
            ret(x + o, 147 - alt - 2, 1 + (n % 2), 3, cor(62, 34, 38))
        }
        // Barco com lanterna.
        run {
            val x = ((t * 4 + 30) % (W + 60)) - 30
            val y = 135 + sin(t * 1.8f).roundToInt()
            val casco = cor(8, 5, 14)
            for (n in 0 until 3) ret(x + n, y + n, 22 - n * 2, 1, casco)
            ret(x - 1, y - 1, 2, 1, casco)
            ret(x + 20, y - 1, 3, 1, casco)
            ret(x + 8, y - 6, 4, 6, casco)
            ret(x + 9, y - 9, 2, 3, casco)
            val remo = sin(t * 3) * 3
            linha(x + 11, y - 4, x + 17 + remo, y + 6, cor(110, 80, 60))
            ret(x + 19, y - 6, 1, 5, casco)
            if (noite > .3f) {
                lume(x + 19, y - 7, 11 + batida * 3, OURO, .55f, true)
                ret(x + 18, y - 8, 3, 2, CLARO)
                for (k in 0 until 5) ret(x + 18 + sin(t * 4 + k) * 1.5f, y + 5 + k * 2, 3, 1, OURO, .55f - k * .08f)
            }
        }
        // Passarinhos da tarde.
        if (p < .4f) {
            for (k in 0 until 4) {
                val x = ((t * (5 + k) + k * 37 + 20) % (W + 30)) - 15
                val y = 24 + k * 8 + sin(t * .9f + k * 2) * 3
                val a = if (sin(t * 5 + k * 2) > 0) -1 else 1
                val c2 = mistura(meio, cor(24, 14, 36), .7f)
                val apaga = 1 - suave(.33f, .4f, p)
                if (soCeu(x, y)) {
                    px(x, y, c2, apaga)
                    px(x - 1, y + a, c2, apaga)
                    px(x - 2, y + a, c2, apaga)
                    px(x + 1, y + a, c2, apaga)
                    px(x + 2, y + a, c2, apaga)
                }
            }
        }
        // Morcegos e vaga-lumes.
        for (k in 0 until 5) {
            val x = ((t * (9 + k * 2) + k * 53) % (W + 40)) - 20
            val y = 30 + k * 9 + sin(t * 2 + k * 3) * 6
            val a = if ((q + k) % 4 < 2) -1 else 1
            val c2 = cor(10, 6, 16)
            if (p > .42f && p < .96f) {
                ret(x, y, 2, 2, c2)
                ret(x - 2, y + a, 2, 1, c2)
                ret(x + 2, y + a, 2, 1, c2)
                px(x - 3, y, c2)
                px(x + 4, y, c2)
            }
        }
        if (noite > .6f) {
            for (k in 0 until 16) {
                val x = (if (k < 8) 4 else 150) + acaso(k) * 44 + sin(t + k) * 4
                val y = 128 + acaso(k + 9) * 18 + kotlin.math.cos(t * 1.4f + k) * 3
                val v = (sin(t * 3 + k * 2) + 1) / 2
                if (v > .35f) {
                    px(x, y, cor(214, 255, 150), v)
                    if (v > .8f) lume(x, y, 3, cor(170, 230, 110), .45f, true)
                }
            }
        }
    }

    private companion object {
        val CRATERAS = listOf(Triple(-5, -5, 3), Triple(5, 3, 3), Triple(-2, 6, 2), Triple(6, -6, 2), Triple(-8, 3, 2))
        val BANDEIRAS = listOf(143 to 9, 160 to 28, 105 to 62, 179 to 46)
        val JUNCOS = listOf(30 to 11, 33 to 8, 36 to 13, 40 to 7, 152 to 9, 155 to 12, 159 to 7)
    }
}
