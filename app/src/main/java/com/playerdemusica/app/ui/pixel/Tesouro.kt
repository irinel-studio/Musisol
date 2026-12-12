package com.playerdemusica.app.ui.pixel

import kotlin.math.abs
import kotlin.math.atan2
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

private val D_LUZ = cor(232, 86, 62)
private val D_BASE = cor(176, 44, 48)
private val D_SOMBRA = cor(120, 26, 44)
private val D_FUNDA = cor(78, 16, 38)
private val D_VENTRE = cor(240, 190, 104)
private val D_VENTRE_E = cor(190, 128, 62)
private val D_OSSO = cor(244, 226, 188)
private val D_OSSO_E = cor(176, 150, 116)
private val D_FORA = cor(30, 6, 18)
private val D_ASA = cor(138, 32, 58)
private val D_ASA_E = cor(100, 22, 48)

private class Ponto(val x: Float, val y: Float)

private fun q(x: Number, y: Number) = Ponto(x.toFloat(), y.toFloat())

/** Curva de Bézier cúbica. */
private fun bez(a: Ponto, b: Ponto, c: Ponto, d: Ponto, k: Float): Ponto {
    val j = 1 - k
    val p0 = j * j * j
    val p1 = 3 * j * j * k
    val p2 = 3 * j * k * k
    val p3 = k * k * k
    return Ponto(p0 * a.x + p1 * b.x + p2 * c.x + p3 * d.x, p0 * a.y + p1 * b.y + p2 * c.y + p3 * d.y)
}

/** Um ponto do caminho de um tubo: posição, raio e distância andada. */
private class No(val x: Float, val y: Float, val r: Float, val s: Float)

/**
 * Um tubo de escamas ao longo de um caminho: a luz vem de cima, o ventre tem placas,
 * as escamas seguem o corpo.
 */
private fun tubo(
    folha: Folha,
    passo: Int,
    caminho: (Float) -> Ponto,
    raio: (Float) -> Float,
    ventre: Boolean = false,
    normalLivre: Boolean = false,
    ossudo: Boolean = false,
): List<No> {
    val nos = ArrayList<No>(passo + 1)
    var andado = 0f
    var antes: Ponto? = null
    for (i in 0..passo) {
        val k = i / passo.toFloat()
        val aqui = caminho(k)
        antes?.let { andado += hypot(aqui.x - it.x, aqui.y - it.y) }
        antes = aqui
        nos += No(aqui.x, aqui.y, raio(k), andado)
    }
    var maior = 0f
    var menorX = nos[0].x
    var maiorX = nos[0].x
    var menorY = nos[0].y
    var maiorY = nos[0].y
    for (n in nos) {
        maior = max(maior, n.r)
        menorX = min(menorX, n.x)
        maiorX = max(maiorX, n.x)
        menorY = min(menorY, n.y)
        maiorY = max(maiorY, n.y)
    }
    val x0 = floor(menorX - maior).toInt()
    val y0 = floor(menorY - maior).toInt()
    val larg = ceil(maiorX + maior).toInt() - x0 + 1
    val alt = ceil(maiorY + maior).toInt() - y0 + 1
    val perto = FloatArray(larg * alt) { 9f }
    val qual = IntArray(larg * alt)
    nos.forEachIndexed { i, n ->
        var y = ceil(n.y - n.r).toInt()
        while (y <= n.y + n.r) {
            var x = ceil(n.x - n.r).toInt()
            while (x <= n.x + n.r) {
                val dist = hypot(x - n.x, y - n.y) / n.r
                val j = (y - y0) * larg + x - x0
                if (j >= 0 && j < perto.size && dist < perto[j]) {
                    perto[j] = dist
                    qual[j] = i
                }
                x++
            }
            y++
        }
    }
    for (y in y0 until y0 + alt) for (x in x0 until x0 + larg) {
        val j = (y - y0) * larg + x - x0
        if (perto[j] > 1) continue
        val i = qual[j]
        val a = nos[max(0, i - 1)]
        val b = nos[min(nos.size - 1, i + 1)]
        val tx = b.x - a.x
        val ty = b.y - a.y
        val tl = hypot(tx, ty).let { if (it == 0f) 1f else it }
        var nx = -ty / tl
        var ny = tx / tl
        if (!normalLivre && (ny > 0 || (ny == 0f && nx > 0))) {
            nx = -nx
            ny = -ny
        }
        val no = nos[i]
        val v = ((x - no.x) * nx + (y - no.y) * ny) / no.r
        val s = no.s
        var tinta: Int
        if (ventre && v < -.38f) {
            tinta = if (s.roundToInt() % 5 == 0 || v < -.8f) D_VENTRE_E else D_VENTRE
        } else {
            tinta = if (v > .62f) D_LUZ else if (v > -.12f) D_BASE else if (v > -.6f) D_SOMBRA else D_FUNDA
            // Escamas em fileiras desencontradas.
            val fila = floor((v + 1) * no.r / 3.4f).toInt()
            val col = (s + (fila and 1) * 2.5f) % 5
            val lin = ((v + 1) * no.r) % 3.4f
            if (no.r > 3.5f && v < .8f && v > -.85f) {
                if (lin < 1 && col > .5f && col < 4) {
                    tinta = tom(tinta, .74f)
                } else if (col < 1 && lin < 2.4f) {
                    tinta = tom(tinta, .76f)
                } else if (lin > 2.4f && col > 1.5f && col < 3) {
                    tinta = tom(tinta, 1.2f)
                }
            }
        }
        if (ossudo) tinta = if ((x * 2 + y) % 7 < 2) D_OSSO_E else D_OSSO
        folha.p1(x, y, tinta)
    }
    return nos
}

private fun tuboCurvo(folha: Folha, a: Ponto, b: Ponto, c: Ponto, d: Ponto, r0: Float, r1: Float, passo: Int = 64, ossudo: Boolean = false) =
    tubo(folha, passo, { bez(a, b, c, d, it) }, { lerp(r0, r1, it) }, ossudo = ossudo)

private fun espinhos(folha: Folha, nos: List<No>, cada: Float, alt: Float, fixo: Boolean = false) {
    var proximo = cada * .6f
    for (i in 1 until nos.size - 1) {
        val n = nos[i]
        if (n.s < proximo) continue
        proximo = n.s + cada
        val a = nos[i - 1]
        val b = nos[i + 1]
        val tx = b.x - a.x
        val ty = b.y - a.y
        val tl = hypot(tx, ty).let { if (it == 0f) 1f else it }
        var nx = -ty / tl
        var ny = tx / tl
        if (!fixo && ny > 0) {
            nx = -nx
            ny = -ny
        }
        val h = min(alt, n.r * .7f + 1.5f)
        val ux = tx / tl
        val uy = ty / tl
        val bx = n.x + nx * (n.r - 1)
        val by = n.y + ny * (n.r - 1)
        folha.poli(pts(bx - ux * 2.6f, by - uy * 2.6f, bx + nx * h + ux * 1.8f, by + ny * h + uy * 1.8f, bx + ux * 2.6f, by + uy * 2.6f), D_OSSO)
        folha.p1(bx + ux, by + uy, D_OSSO_E)
    }
}

/** A perna: coxa forte, canela e a pata com três garras. */
private fun perna(folha: Folha, anca: Ponto, joelho: Ponto, pe: Ponto, r: Float, longe: Boolean) {
    val c = if (longe) D_SOMBRA else D_BASE
    val l = if (longe) D_BASE else D_LUZ
    tuboCurvo(folha, anca, anca, joelho, joelho, r, r * .55f)
    tuboCurvo(folha, joelho, joelho, pe, pe, r * .55f, r * .38f)
    folha.oval(pe.x - 3, pe.y + 1, 6, 3) { _, _, _, v -> if (v < -.3f) l else c }
    for (dx in intArrayOf(-8, -4, 0)) {
        folha.rt(pe.x + dx, pe.y + 2, 3, 2, D_OSSO)
        folha.p1(pe.x + dx - 1, pe.y + 4, D_OSSO_E)
        folha.p1(pe.x + dx, pe.y + 4, D_OSSO)
    }
}

/** A asa: ombro, cotovelo, punho e três dedos com a membrana esticada entre eles. */
private fun asa(folha: Folha, o: Ponto, cot: Ponto, pun: Ponto, dedos: List<Ponto>, longe: Boolean) {
    val membrana = if (longe) D_ASA_E else D_ASA
    val osso = if (longe) D_SOMBRA else D_BASE
    val borda = arrayListOf(o, cot, pun)
    dedos.forEachIndexed { i, dedo ->
        if (i > 0) {
            val ant = dedos[i - 1]
            val mx = (ant.x + dedo.x) / 2
            val my = (ant.y + dedo.y) / 2
            borda += Ponto(mx + (o.x - mx) * .2f, my + (o.y - my) * .2f)
        }
        borda += dedo
    }
    val fim = dedos.last()
    borda += Ponto((fim.x + o.x) / 2, (fim.y + o.y) / 2 + 4)
    val v = FloatArray(borda.size * 2) { if (it % 2 == 0) borda[it / 2].x else borda[it / 2].y }
    folha.poli(v) { x, y ->
        val dd = hypot(x - pun.x, y - pun.y)
        if (dd < 12) tom(membrana, 1.3f) else if (dd < 22) tom(membrana, 1.12f) else membrana
    }
    for (dedo in dedos) {
        tuboCurvo(folha, pun, pun, dedo, dedo, 1.6f, .6f, 30)
        folha.p1(dedo.x, dedo.y, D_OSSO)
        folha.p1(dedo.x + 1, dedo.y + 1, D_OSSO)
    }
    tuboCurvo(folha, o, o, cot, cot, 4f, 2.6f, 30)
    tuboCurvo(folha, cot, cot, pun, pun, 2.6f, 2f, 30)
    folha.poli(pts(pun.x - 2, pun.y - 1, pun.x - 1, pun.y - 7, pun.x + 2, pun.y - 1), D_OSSO)
    folha.oval(pun.x, pun.y, 2, 2, osso)
}

/** A cabeça, olhando para a esquerda; (x, y) é o alto do pescoço. */
private fun cabecaDoDragao(f: Folha, x: Int, y: Int, orelha: Int) {
    fun v(vararg d: Int) = FloatArray(d.size) { (if (it % 2 == 0) x + d[it] else y + d[it]).toFloat() }
    fun chifre(a: Int, b: Int, m: Int, n: Int, c: Int, d: Int, r: Float) =
        tuboCurvo(f, q(x + a, y + b), q(x + m, y + n), q(x + c - 4, y + d - 1), q(x + c, y + d), r, .5f, 34, ossudo = true)
    // Chifres que saem de trás da testa e barbatana da face.
    chifre(2, -10, 10, -17, 22, -15, 2.8f)
    f.poli(v(5, -2, 15, -6 - orelha, 11, 0, 16, 3 - orelha, 9, 4, 12, 10, 3, 8), D_ASA)
    f.p1(x + 10, y - 2, D_ASA_E)
    f.p1(x + 9, y + 5, D_ASA_E)
    // Mandíbula.
    f.poli(v(3, 3, 6, 8, 2, 12, -5, 11, -11, 10, -15, 9, -15, 6, -11, 7, -4, 6)) { _, py -> if (py > y + 9) D_FUNDA else D_SOMBRA }
    f.poli(v(-13, 9, -12, 13, -10, 10), D_OSSO)
    f.poli(v(-4, 11, -3, 15, 0, 11), D_OSSO)
    // Crânio alto e redondo.
    f.oval(x - 1, y - 3, 8.5f, 8.5f) { _, _, _, vv -> if (vv < -.5f) D_LUZ else if (vv > .55f) D_SOMBRA else D_BASE }
    // Focinho.
    f.poli(v(-6, -6, -9, -3, -12, -2, -14, -4, -17, -4, -19, -1, -19, 3, -16, 5, -3, 6, 2, 1)) { _, py ->
        if (py < y - 1) D_LUZ else if (py > y + 2) D_SOMBRA else D_BASE
    }
    f.oval(x - 16, y - 2, 3, 2.8f) { _, _, _, vv -> if (vv < -.2f) D_LUZ else D_BASE }
    f.rt(x - 17, y - 3, 2, 2, D_FORA)
    f.p1(x - 15, y - 3, D_SOMBRA)
    f.p1(x - 17, y - 4, cor(255, 148, 104))
    f.p1(x - 16, y - 4, cor(255, 148, 104))
    // Bochecha arredondada e linha da boca.
    var a = .2f
    while (a < 2.5f) {
        f.p1(x + cos(a) * 5, y + 2 + sin(a) * 5, D_FUNDA)
        f.p1(x + cos(a) * 4, y + 2 + sin(a) * 4, D_BASE)
        a += .2f
    }
    for (dx in -16..-3) f.p1(x + dx, y + 5, D_FUNDA)
    // Duas presas em cima e uma embaixo.
    for ((dx, n) in listOf(-15 to 3, -8 to 2)) {
        for (j in 0 until n) {
            f.p1(x + dx, y + 6 + j, D_OSSO)
            if (j < n - 1) f.p1(x + dx + 1, y + 6 + j, D_OSSO)
        }
    }
    f.p1(x - 11, y + 5, D_OSSO)
    f.p1(x - 11, y + 4, D_OSSO)
    chifre(-1, -10, 6, -19, 18, -21, 2.3f)
    // Escamas na testa, arcada saliente e olho fechado.
    for ((dx, dy) in listOf(-1 to -9, 2 to -7, -4 to -10, 4 to -3, -11 to 0, -8 to 1, 3 to -10)) {
        f.p1(x + dx, y + dy, D_SOMBRA)
        f.p1(x + dx + 1, y + dy, D_SOMBRA)
    }
    f.poli(v(-10, -5, -7, -9, 1, -8, 3, -5, -3, -6), D_FUNDA)
    f.rt(x - 7, y - 10, 6, 1, D_LUZ)
    f.poli(v(-9, -8, -9, -12, -6, -9), D_OSSO)
    f.rt(x - 7, y - 3, 6, 1, D_FORA)
    f.p1(x - 8, y - 4, D_FORA)
    f.p1(x - 1, y - 4, D_FORA)
    f.rt(x - 6, y - 4, 4, 1, D_SOMBRA)
}

private const val CABECA_X = 78
private const val CABECA_Y = 113

/** O dragão inteiro, dormindo enrolado no ouro. [r] respiração, [w] ponta da cauda, [o] barbatana. */
private fun dragaoInteiro(r: Int, w: Int, o: Int): Folha {
    val f = Folha(W, H)
    // Asa de lá.
    asa(f, q(128, 88), q(146, 72), q(160, 86), listOf(q(172, 100), q(168, 108), q(158, 110)), true)
    f.contorna(D_FORA)
    // Patas de lá.
    perna(f, q(148, 104), q(138, 116), q(124, 118), 9f, true)
    perna(f, q(118, 106), q(108, 116), q(96, 119), 7f, true)
    f.contorna(D_FORA)
    // Corpo e pescoço são um tubo só, da anca à nuca.
    val t0 = q(154, 108)
    val t1 = q(148, 88)
    val t2 = q(126, 89)
    val t3 = q(114, 99)
    val p1 = q(100, 108)
    val p2 = q(90, 94)
    val p3 = q(CABECA_X, CABECA_Y)
    val onde = floatArrayOf(0f, .2f, .42f, .56f, .72f, 1f)
    val grosso = floatArrayOf(15f, 21f + r, 17f + r * .5f, 13f, 9.5f, 6.5f)
    val lombo = tubo(
        f, 130,
        caminho = { k -> if (k < .45f) bez(t0, t1, t2, t3, k / .45f) else bez(t3, p1, p2, p3, (k - .45f) / .55f) },
        raio = { k ->
            var i = 1
            while (i < onde.size - 1 && onde[i] < k) i++
            lerp(grosso[i - 1], grosso[i], (k - onde[i - 1]) / (onde[i] - onde[i - 1]))
        },
        ventre = true,
    )
    espinhos(f, lombo, 8f, 8f, true)
    f.contorna(D_FORA)
    // Cauda que dá a volta pela frente.
    val cauda = tuboCurvo(f, q(156, 108), q(196, 96), q(190, 140), q(150, 132), 11f, 6f, 80)
    val ponta = tuboCurvo(f, q(150, 132), q(132, 128), q(120f, 142 - w * .3f), q(98, 136 - w), 6f, 2.2f, 60)
    espinhos(f, cauda, 7f, 6f)
    espinhos(f, ponta, 6f, 5f)
    f.poli(pts(99, 136 - w, 92, 130 - w, 80, 137 - w, 93, 143 - w), D_ASA)
    f.poli(pts(99, 136 - w, 92, 130 - w, 86, 134 - w), D_BASE)
    f.contorna(D_FORA)
    // Coxa e braço de cá.
    f.oval(148, 113, 14, 13) { x, y, u, v ->
        val k = u * .4f + v * .8f
        if (k < -.5f) D_LUZ else if (k > .4f) D_SOMBRA else if ((x + (y shr 2) * 3) % 6 == 0 && y % 4 < 2) D_SOMBRA else D_BASE
    }
    perna(f, q(148, 115), q(136, 124), q(126, 126), 7f, false)
    f.contorna(D_FORA)
    perna(f, q(116, 110), q(106, 122), q(86, 126), 8f, false)
    f.contorna(D_FORA)
    // Asa de cá, dobrada no dorso.
    asa(f, q(134, 94), q(150, 70), q(134, 78), listOf(q(158, 88), q(168, 98), q(170, 108)), false)
    f.contorna(D_FORA)
    // Cabeça deitada sobre as patas, de olhos fechados.
    val cabeca = Folha(W, H)
    cabecaDoDragao(cabeca, CABECA_X, CABECA_Y - r, o)
    cabeca.contorna(D_FORA)
    f.junta(cabeca)
    return f
}

/** Pastas: o tesouro, com o dragão que dorme a música inteira. */
internal class Tesouro : Cena() {
    /** O dragão é caro de desenhar: cada posição se desenha uma vez só. */
    private val dragoes = HashMap<Int, Folha>()

    override fun pintar() {
        val auge = augeDe()
        val noite = noiteDe()
        val c = paleta(p)
        val cresce = suave(0f, .7f, p) * (1 - suave(.93f, 1f, p))
        val abre = suave(.1f, .2f, p) * (1 - suave(.93f, .98f, p))
        val latao = cor(232, 190, 96)
        // A cripta: parede de pedra que escurece no alto.
        blocos(0, H, cor(58, 52, 76), 26, 12)
        for (y in 0 until 34) ret(0, y, W, 1, cor(10, 7, 18), .6f * (1 - y / 34f))
        arcoDoFundo(c, noite, auge)
        // Colunas com capitel.
        for (x in intArrayOf(14, 172)) {
            ret(x + 10, 20, 3, 120, cor(10, 6, 16), .45f)
            ret(x - 1, 20, 11, 120, cor(22, 14, 30))
            ret(x, 20, 9, 120, cor(104, 92, 118))
            ret(x + 1, 20, 2, 120, cor(146, 132, 156))
            ret(x + 6, 20, 3, 120, cor(70, 60, 86))
            for (y in 44 until 140 step 17) ret(x, y, 9, 1, cor(60, 50, 76))
            ret(x - 4, 13, 17, 7, cor(22, 14, 30))
            ret(x - 3, 14, 15, 5, cor(128, 114, 138))
            ret(x - 3, 14, 15, 1, cor(184, 170, 182))
            ret(x - 1, 19, 11, 2, cor(92, 80, 108))
        }
        // Flâmulas com o brasão do dragão.
        val vinho = cor(112, 22, 44)
        for ((n, x) in intArrayOf(118, 146).withIndex()) {
            val o = sin(t * .9f + n).roundToInt()
            ret(x - 2, 21, 18, 2, cor(176, 132, 64))
            for (y in 23 until 60) {
                val d0 = (o * (y - 23) / 36f).roundToInt()
                for (i in 0 until 14) {
                    if (y > 52 && abs(i - 6.5f) < (y - 52)) continue
                    px(x + i + d0, y, if (i < 1 || i > 12) latao else if (i < 4) cor(140, 30, 48) else vinho)
                }
            }
            val m = (o * .5f).roundToInt()
            tri(x + 3 + m, 34, x + 7 + m, 29, x + 11 + m, 34, latao)
            tri(x + 3 + m, 34, x + 7 + m, 44, x + 11 + m, 34, latao)
            ret(x + 6 + m, 34, 2, 4, vinho)
            px(x + 5 + m, 32, vinho)
            px(x + 8 + m, 32, vinho)
        }
        // Tochas nas colunas.
        for ((n, x) in intArrayOf(18, 176).withIndex()) {
            ret(x - 2, 62, 5, 3, cor(196, 150, 70))
            ret(x - 1, 65, 3, 9, cor(100, 62, 38))
            ret(x - 1, 65, 1, 9, cor(150, 100, 60))
            ret(x - 3, 61, 7, 1, cor(240, 202, 120))
            lume(x, 52, 30, OURO, .3f, true)
            chama(x, 60, 10 + (acaso((q shr 1) + n * 9) * 3).toInt(), n * 4)
        }
        // O ouro do fundo.
        val g = cresce * 14
        monte { x ->
            135 - g * .7f - max(0f, 1 - sq((x - 40) / 34f)) * (8 + g * .5f) -
                max(0f, 1 - sq((x - 146) / 62f)) * (22 + g * .3f) + sin(x * .11f) * 1.6f
        }
        // Sombra do dragão sobre o ouro, e o dragão.
        elipse(136, 130, 52, 7, cor(50, 24, 20), .55f)
        val r = if ((t % 4.4f) / 4.4f < .45f) 1 else 0
        val m = t % 9
        val w = if (m < 1.6f) (sin(m / 1.6f * PIF) * 6).roundToInt() else 0
        val o = if ((t % 6.5f) > 5.9f) (if ((t * 10).toInt() and 1 != 0) 2 else 1) else 0
        dragoes.getOrPut(r + 2 * (w + 6) + 32 * o) { dragaoInteiro(r, w, o) }.poe(this)
        val hx = CABECA_X
        val hy = CABECA_Y - r
        // A fumacinha das narinas e os z do sono.
        for (i in 0 until 4) {
            val k = (t * .22f + i / 4f) % 1
            val x = (hx - 19 - k * 14).roundToInt()
            val y = (hy - 5 - k * 17).roundToInt()
            val raio = 1 + (k * 2.5f).toInt()
            disco2(x, y, raio, cor(204, 196, 216), .55f * (1 - k))
            px(x - raio + 1, y - raio + 1, cor(240, 236, 248), .7f * (1 - k))
        }
        for (i in 0 until 3) {
            val k = (t * .2f + i / 3f) % 1
            val n = if (k < .4f) 4 else if (k < .75f) 5 else 6
            val x = (hx + 2 - k * 20).roundToInt()
            val y = (hy - 24 - k * 30).roundToInt()
            val al = 1 - k * .65f
            val z = cor(232, 228, 255)
            ret(x + 1, y + 1, n, 1, cor(20, 10, 30), al * .6f)
            ret(x, y, n, 1, z, al)
            for (j in 1 until n - 1) px(x + n - 1 - j, y + j, z, al)
            ret(x, y + n - 1, n, 1, z, al)
        }
        // O ouro da frente e o que dorme nele.
        val frente = { x: Float ->
            146 - g * .6f - max(0f, 1 - sq((x - 34) / 40f)) * (6 + g * .4f) -
                max(0f, 1 - sq((x - 188) / 26f)) * 9 + sin(x * .13f + 2) * 1.5f
        }
        monte(frente)
        ret(6, 130, 3, 20, cor(180, 190, 210))
        ret(6, 130, 1, 20, cor(232, 238, 250))
        ret(1, 128, 13, 2, latao)
        ret(6, 121, 3, 7, cor(120, 70, 40))
        disco2(7, 119, 2, cor(240, 200, 100))
        cofre(18, (122 - g * .5f).roundToInt(), abre)
        taca(64, (132 - g * .3f).roundToInt())
        coroa(96, (139 - g * .4f).roundToInt())
        taca(180, (124 - g * .3f).roundToInt())
        joia(112, (143 - g * .3f).roundToInt(), cor(60, 140, 220))
        joia(56, (141 - g * .3f).roundToInt(), cor(70, 190, 120))
        joia(160, (141 - g * .3f).roundToInt(), cor(220, 50, 70))
        joia(10, (139 - g * .3f).roundToInt(), cor(196, 70, 200))
        if (abre > .5f) lume(36, (116 - g * .5f).roundToInt(), 22, cor(255, 224, 130), .3f, true)
        lume(96, 134, 86, cor(255, 180, 70), .08f + cresce * .08f, true)
        // Uns poucos brilhos, um de cada vez.
        for (i in 0 until 7) {
            val f = (t * .45f + acaso(i + 2)) % 1
            if (f > .16f) continue
            val x = (20 + acaso(i * 5 + (t * .45f + acaso(i + 2)).toInt()) * 160).roundToInt()
            val y = (frente(x.toFloat()) + 2 + acaso(i) * 5).roundToInt()
            px(x, y, CLARO)
            if (f > .04f && f < .12f) {
                ret(x - 2, y, 5, 1, CLARO, .8f)
                ret(x, y - 2, 1, 5, CLARO, .8f)
            }
        }
    }

    private fun sq(v: Float) = v * v

    /** O grande arco do fundo, com grade, por onde se vê a hora. */
    private fun arcoDoFundo(c: IntArray, noite: Float, auge: Float) {
        fun arco(x: Int, y: Int, r: Int) =
            if (y >= 52) abs(x - 64) <= r && y < 118 else hypot(x - 64f, y - 52f) <= r
        val sol = p < .5f
        val u = if (sol) clamp((p + .03f) / .53f) else clamp((p - .45f) / .55f)
        val ax = 36 + u * 56
        val ay = 68 - sin(PIF * u) * 40
        val astro = if (sol) cor(255, 234, 170) else mistura(cor(232, 236, 250), cor(255, 170, 140), auge)
        for (y in 16 until 118) for (x in 26..102) {
            if (!arco(x, y, 36)) continue
            if (!arco(x, y, 29)) {
                val a = atan2(y - 52f, x - 64f)
                val junta = if (y < 52) abs(((a + 6.283f) * 6.5f) % 1) < .13f else y % 11 == 0
                px(x, y, if (junta) cor(56, 46, 70) else if (!arco(x, y, 34)) cor(148, 132, 154) else if (!arco(x, y, 31)) cor(118, 104, 130) else cor(84, 72, 100))
                continue
            }
            val k = clamp((y - 23) / 90f) * 2
            val n = min(1, k.toInt())
            val f = floor((k - n) * 5 + bayer(x, y)) / 5
            var tinta = mistura(c[n], c[n + 1], clamp(f))
            val dd = hypot(x - ax, y - ay)
            if (dd <= 6) {
                tinta = astro
            } else if (dd <= 9) {
                tinta = mistura(tinta, astro, .3f)
            } else if (noite > .3f && acaso(x * 31 + y * 17) < .025f) {
                tinta = mistura(tinta, cor(236, 232, 255), noite)
            }
            val serra = 92 - max(0f, 16 - abs(x - 48) * .8f) - max(0f, 11 - abs(x - 86) * .6f) + sin(x * .4f)
            if (y > serra) tinta = c[3]
            if (y > 103 + sin(x * .25f) * 2) tinta = c[5]
            px(x, y, tinta)
        }
        for (x in 42..92 step 10) for (y in 23 until 118) {
            if (arco(x, y, 29)) {
                px(x, y, cor(26, 20, 34))
                px(x + 1, y, cor(60, 52, 74))
            }
        }
        ret(36, 52, 57, 2, cor(26, 20, 34))
        ret(36, 86, 57, 2, cor(26, 20, 34))
        val feixe = if (sol) mistura(c[2], cor(255, 236, 190), .4f) else cor(140, 166, 236)
        for (y in 40 until H) {
            val k = (y - 40) / 110f
            val cx = 64 + k * 34 + (.5f - u) * 24 * k
            val m = 16 + k * 22
            var x = ceil(cx - m).toInt()
            while (x < cx + m) {
                px(x, y, feixe, .07f)
                x++
            }
        }
    }

    /** Uma moeda deitada: aro, face e brilho. */
    private fun moeda(x: Int, y: Int, l: Int, luz: Float) {
        ret(x + 1, y, l - 2, 1, tom(cor(255, 232, 140), luz))
        ret(x, y + 1, l, 1, tom(cor(226, 166, 52), luz))
        ret(x + 1, y + 2, l - 2, 1, tom(cor(138, 86, 28), luz))
        px(x, y + 1, tom(cor(255, 214, 100), luz))
        px(x + l - 1, y + 1, tom(cor(150, 96, 32), luz))
        if (l > 4) ret(x + 2, y + 1, l - 4, 1, tom(cor(246, 194, 70), luz))
    }

    /** O monte: volume por faixas e moedas assentadas seguindo a superfície. */
    private fun monte(alto: (Float) -> Float) {
        fun topo(x: Int) = alto(x.toFloat()).roundToInt()
        for (x in 0 until W) {
            val y0 = topo(x)
            val inclina = topo(x + 4) - topo(x - 4)
            for (y in y0 until H) {
                val v = (y - y0) + sin(x * .19f + y * .07f) * 3 - inclina * .6f
                px(x, y, if (v < 3) cor(232, 174, 58) else if (v < 9) cor(202, 142, 44) else if (v < 17) cor(168, 110, 36) else if (v < 27) cor(132, 82, 32) else cor(100, 60, 30))
            }
            px(x, y0, cor(255, 224, 122))
            px(x, y0 - 1, cor(70, 40, 24))
        }
        for (l in 0 until 13) for (n in 0 until 34) {
            val a = acaso(n * 13 + l * 71)
            val x = (n * 6 + (l % 2) * 3 + a * 3 - 4).roundToInt()
            val y = topo(x + 2) + l * 4 + (acaso(n * 7 + l * 3) * 2).toInt() - 1
            if (y > 148 || acaso(n * 31 + l * 17) < (if (l < 2) .12f else .34f + l * .02f)) continue
            moeda(x, y, 4 + (a * 3).toInt(), max(.62f, 1.08f - l * .055f - (topo(x + 4) - topo(x - 4)) * .012f))
        }
    }

    private fun joia(x: Int, y: Int, c: Int) {
        ret(x + 1, y, 3, 1, tom(c, 1.5f))
        ret(x, y + 1, 5, 2, c)
        ret(x + 1, y + 3, 3, 1, tom(c, .65f))
        ret(x + 2, y + 4, 1, 1, tom(c, .5f))
        px(x + 1, y + 1, cor(255, 255, 255))
        ret(x + 3, y + 2, 2, 1, tom(c, .7f))
    }

    private fun taca(x: Int, y: Int) {
        val ouro = cor(246, 196, 80)
        val escuro = cor(160, 104, 36)
        val claro = cor(255, 232, 150)
        ret(x - 1, y - 1, 11, 1, cor(40, 20, 16))
        ret(x, y, 9, 2, claro)
        ret(x, y + 2, 9, 3, ouro)
        ret(x + 1, y + 5, 7, 1, ouro)
        ret(x + 2, y + 6, 5, 1, escuro)
        ret(x + 3, y + 7, 3, 4, ouro)
        ret(x + 1, y + 11, 7, 2, ouro)
        ret(x + 1, y + 12, 7, 1, escuro)
        ret(x + 7, y + 2, 2, 3, escuro)
        ret(x + 1, y + 1, 1, 4, claro)
        ret(x + 4, y + 3, 2, 2, cor(196, 44, 60))
        ret(x + 1, y, 7, 1, cor(120, 70, 30))
    }

    private fun coroa(x: Int, y: Int) {
        val ouro = cor(246, 196, 80)
        val claro = cor(255, 234, 156)
        val escuro = cor(150, 96, 34)
        for (dx in intArrayOf(0, 6, 12)) {
            ret(x + dx, y, 2, 5, ouro)
            px(x + dx, y - 1, claro)
            px(x + dx + 1, y - 2, cor(220, 60, 80))
        }
        tri(x + 2, y + 5, x + 4, y + 1, x + 6, y + 5, ouro)
        tri(x + 8, y + 5, x + 10, y + 1, x + 12, y + 5, ouro)
        ret(x, y + 5, 14, 4, ouro)
        ret(x, y + 5, 14, 1, claro)
        ret(x, y + 8, 14, 1, escuro)
        ret(x + 2, y + 6, 2, 2, cor(60, 140, 220))
        ret(x + 6, y + 6, 2, 2, cor(220, 50, 70))
        ret(x + 10, y + 6, 2, 2, cor(70, 190, 120))
    }

    private fun cofre(x: Int, y: Int, abre: Float) {
        val madeira = cor(134, 82, 44)
        val escura = cor(82, 46, 28)
        val ouro = cor(232, 190, 96)
        val claro = cor(255, 226, 140)
        val fora = cor(30, 14, 12)
        elipse(x + 18, y + 19, 22, 3, cor(60, 34, 20), .6f)
        ret(x - 1, y - 1, 38, 20, fora)
        ret(x, y, 36, 18, madeira)
        for (k in 4 until 18 step 5) ret(x, y + k, 36, 1, escura)
        ret(x, y, 36, 2, ouro)
        ret(x, y, 36, 1, claro)
        ret(x, y + 15, 36, 3, cor(150, 108, 56))
        for (dx in intArrayOf(0, 7, 26, 33)) {
            ret(x + dx, y, 3, 18, ouro)
            px(x + dx + 1, y + 4, escura)
            px(x + dx + 1, y + 12, escura)
        }
        ret(x + 14, y + 2, 8, 8, claro)
        ret(x + 15, y + 3, 6, 6, ouro)
        ret(x + 17, y + 5, 2, 3, cor(40, 22, 14))
        if (abre > .5f) {
            ret(x, y - 18, 36, 13, fora)
            ret(x + 1, y - 17, 34, 11, escura)
            ret(x + 3, y - 15, 30, 9, cor(104, 30, 44))
            ret(x + 1, y - 17, 34, 2, ouro)
            for (dx in intArrayOf(1, 7, 27, 33)) ret(x + dx, y - 17, 2, 11, ouro)
            ret(x, y - 6, 36, 6, fora)
            for (i in 0 until 22) moeda(x + 1 + (acaso(i) * 29).toInt(), y - 5 + (acaso(i + 40) * 4).toInt(), 5, 1.1f)
            joia(x + 6, y - 7, cor(60, 140, 220))
            joia(x + 22, y - 8, cor(220, 50, 70))
            for (i in 0 until 5) px(x + 3 + i * 7, y - 7 + (i % 2), CLARO)
            ret(x + 28, y - 4, 2, 9, cor(240, 236, 224))
            ret(x + 29, y + 5, 3, 2, cor(240, 236, 224))
        } else {
            ret(x - 1, y - 9, 38, 9, fora)
            ret(x, y - 8, 36, 8, madeira)
            ret(x + 1, y - 9, 34, 1, claro)
            ret(x, y - 5, 36, 1, escura)
            for (dx in intArrayOf(0, 7, 26, 33)) ret(x + dx, y - 8, 3, 8, ouro)
        }
    }
}
