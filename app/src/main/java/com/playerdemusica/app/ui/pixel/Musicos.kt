package com.playerdemusica.app.ui.pixel

import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sign
import kotlin.math.sin

/* Os bichos músicos: bonecos articulados desenhados em camadas, cada uma com contorno.
   A folha mede 72 por 68, o meio é x = 36 e o chão é y = 64. */

/** Raposa, gato, sapo, coruja, urso e coelho, nesta ordem. */
internal class Bicho(val pelo: Int, val claro: Int, val roupa: Int)

internal val BICHOS = listOf(
    Bicho(0xe0712f, 0xf7e3c2, 0x2f6b52),
    Bicho(0x55506a, 0xd9d2e0, 0xa82f45),
    Bicho(0x5da04a, 0xd9e89a, 0xc8862a),
    Bicho(0x8a5a3c, 0xecd6ae, 0x3f4f9a),
    Bicho(0xa06a44, 0xebc99c, 0x6a3a7c),
    Bicho(0xe8e2da, 0xffffff, 0x2c6a8a),
)

internal const val RAPOSA = 0
internal const val GATO = 1
internal const val SAPO = 2
internal const val CORUJA = 3
internal const val URSO = 4
internal const val COELHO = 5

/** A pose de um músico num instante. */
internal class PoseMusico(val d: Int) {
    var face = 0
    val pes = arrayOf(intArrayOf(-5, 0), intArrayOf(5, 0))
    var bob = 0
    var curva = 0
    var prep = 0f
    var inc = 0
    var olhos = 'a'
    var boca = 'n'
    var orelha = 0
    var cauda = 0
    var toca = false
    var palheta = 0
    var casa = .62f
    var dedos = intArrayOf(0, 0, 0, 0)
    val baqueta = intArrayOf(0, 0)
    var papo = 0
    val sino = intArrayOf(0, 0)
    var badalo = 0
    var arco = 0
    var corda = 0
    var fim = false

    /** O sapo sem o tambor: quando sai do salão, deixa o tambor no banquinho. */
    var semInstrumento = false

    fun pe(n: Int, x: Int, alto: Int) {
        pes[n][0] = x
        pes[n][1] = alto
    }
}

private val TINTA = cor(34, 20, 30)
private val ROSA = cor(236, 140, 150)
private val OURINHO = cor(244, 200, 86)
private val BICO = cor(232, 160, 60)
private val BOTA = cor(78, 44, 38)

private fun luzDe(c: Int): (Int, Int, Float, Float) -> Int = { _, _, u, v ->
    val k = u * .6f + v * .8f
    if (k > .62f) tom(c, .76f) else if (k < -.78f) tom(c, 1.16f) else c
}

private fun Folha.traco(ax: Int, ay: Int, bx: Int, by: Int, r: Float, tinta: Int) {
    val n = max(1, ceil(hypot((bx - ax).toFloat(), (by - ay).toFloat())).toInt())
    for (k in 0..n) {
        val s = k / n.toFloat()
        oval(lerp(ax.toFloat(), bx.toFloat(), s).roundToInt(), lerp(ay.toFloat(), by.toFloat(), s).roundToInt(), r, r, tinta)
    }
}

private fun Folha.fio(ax: Int, ay: Int, bx: Int, by: Int, tinta: Int) {
    val n = max(1, max(abs(bx - ax), abs(by - ay)))
    for (k in 0..n) {
        val s = k / n.toFloat()
        p1(lerp(ax.toFloat(), bx.toFloat(), s), lerp(ay.toFloat(), by.toFloat(), s), tinta)
    }
}

private fun p(x: Int, y: Int) = intArrayOf(x, y)

/** Desenha os músicos, reaproveitando as mesmas camadas a cada quadro. */
internal class Musicos {
    private val corpo = Folha(72, 68)
    private val tronco = Folha(72, 68)
    private val cabeca = Folha(72, 68)
    private val instrumento = Folha(72, 68)
    private val bracos = Folha(72, 68)
    private val inclinado = IntArray(72 * 68)

    private fun desenhaCabeca(i: Int, hx: Int, hy: Int, pose: PoseMusico, fx: Int, fy: Int) {
        val h = cabeca
        val b = BICHOS[i]
        val pelo = b.pelo
        val claro = b.claro
        val y0 = hy + fy
        val ex = -(fx / 3f).roundToInt()
        val tw = pose.orelha
        val lados = listOf(-1 to 0, 1 to tw)
        if (i == RAPOSA || i == GATO) {
            for ((s, o) in lados) {
                h.poli(pts(hx + ex + s * 12, hy - 2, hx + ex + s * (10 + o), hy - 15 + o * 2, hx + ex + s * 2, hy - 8), if (s < 0) tom(pelo, 1.08f) else pelo)
                h.poli(pts(hx + ex + s * 10, hy - 5, hx + ex + s * (9 + o), hy - 12 + o * 2, hx + ex + s * 5, hy - 7), ROSA)
                if (i == RAPOSA) h.rt(hx + ex + s * (10 + o) - 1, hy - 15 + o * 2, 3, 2, cor(84, 36, 30))
            }
        }
        if (i == URSO) {
            for ((s, o) in lados) {
                h.oval(hx + ex + s * 9, hy - 8 - o, 4.4f, 4.4f, luzDe(pelo))
                h.oval(hx + ex + s * 9, hy - 8 - o, 2, 2, claro)
            }
        }
        if (i == CORUJA) {
            for ((s, o) in lados) h.poli(pts(hx + ex + s * 11, hy - 4, hx + ex + s * (12 + o), hy - 14 - o, hx + ex + s * 4, hy - 9), tom(pelo, .85f))
        }
        val terco = (fx * .6f).roundToInt()
        if (i == SAPO) {
            for (s in intArrayOf(-1, 1)) h.oval(hx + s * 7 + terco, hy - 6, 5, 5, luzDe(pelo))
            h.oval(hx, hy + 1, 12.5f, 8, luzDe(pelo))
        } else {
            h.oval(hx, hy, if (i == URSO) 11.5f else 11f, if (i == CORUJA || i == URSO) 10f else 9.4f, luzDe(pelo))
        }
        if (i == RAPOSA || i == GATO) {
            for (s in intArrayOf(-1, 1)) h.poli(pts(hx + s * 9, hy + 1, hx + s * 15, hy + 6, hx + s * 6, hy + 8), if (i == RAPOSA) claro else pelo)
        }
        var olhos = listOf(hx - 5 + fx to y0 - 1, hx + 4 + fx to y0 - 1)
        var boca: Pair<Int, Int>? = hx + fx to y0 + 7
        if (i == RAPOSA) {
            for (s in intArrayOf(-1, 1)) h.oval(hx + s * 5 + fx, y0 + 5, 5.4f, 3.6f, claro)
            h.oval(hx + fx, y0 + 5, 4, 4, claro)
            h.rt(hx - 1 + fx, y0 + 2, 3, 2, TINTA)
            h.p1(hx + fx, y0 + 4, TINTA)
            // Chapeuzinho com pena.
            h.traco(hx + 3 + ex, hy - 10, hx + 10 + ex, hy - 17 - tw, 1f, cor(214, 62, 62))
            h.p1(hx + 10 + ex, hy - 18 - tw, cor(255, 150, 120))
            h.oval(hx + ex, hy - 9, 6, 2.6f, cor(47, 107, 82))
            h.rt(hx - 4 + ex, hy - 12, 8, 3, cor(58, 130, 98))
            h.rt(hx - 6 + ex, hy - 8, 13, 1, OURINHO)
        }
        if (i == GATO) {
            h.oval(hx + fx, y0 + 5, 5.5f, 3.4f, claro)
            h.rt(hx - 1 + fx, y0 + 3, 3, 1, ROSA)
            h.p1(hx + fx, y0 + 4, ROSA)
            for (s in intArrayOf(-1, 1)) {
                h.rt(hx + fx + (if (s < 0) -14 else 11), y0 + 3, 4, 1, cor(232, 226, 240))
                h.rt(hx + fx + (if (s < 0) -13 else 10), y0 + 6, 4, 1, cor(232, 226, 240))
            }
            h.poli(pts(hx - 9 + ex, hy - 9, hx - 14 + ex, hy - 12, hx - 13 + ex, hy - 6), cor(220, 60, 90))
            h.poli(pts(hx - 9 + ex, hy - 9, hx - 5 + ex, hy - 13, hx - 4 + ex, hy - 8), cor(220, 60, 90))
            h.rt(hx - 10 + ex, hy - 10, 2, 2, OURINHO)
        }
        if (i == SAPO) {
            olhos = emptyList()
            for (s in intArrayOf(-1, 1)) {
                val x = hx + s * 7 + terco
                h.oval(x, hy - 7, 3.4f, 3.4f, cor(246, 244, 226))
                if (pose.olhos == 'a') {
                    h.rt(x - 1 + fx.sign, hy - 8, 2, 3, TINTA)
                    h.p1(x - 1 + fx.sign, hy - 8, cor(255, 255, 255))
                } else if (pose.olhos == 'h') {
                    h.p1(x - 2, hy - 6, TINTA)
                    h.rt(x - 1, hy - 7, 3, 1, TINTA)
                    h.p1(x + 2, hy - 6, TINTA)
                } else {
                    h.oval(x, hy - 7, 3.4f, 3.4f, tom(pelo, 1.06f))
                    h.rt(x - 2, hy - 6, 5, 1, TINTA)
                }
            }
            h.oval(hx + fx, y0 + 6, 8, 3, claro)
            if (pose.boca != 'o') {
                h.rt(hx - 6 + fx, y0 + 3, 13, 1, TINTA)
                h.p1(hx - 7 + fx, y0 + 2, TINTA)
                h.p1(hx + 7 + fx, y0 + 2, TINTA)
            }
            boca = hx + fx to y0 + 3
            h.p1(hx - 2 + fx, y0 - 1, TINTA)
            h.p1(hx + 2 + fx, y0 - 1, TINTA)
        }
        if (i == CORUJA) {
            for (s in intArrayOf(-1, 1)) h.oval(hx + s * 5 + fx, y0, 5.6f, 5.8f, claro)
            boca = null
            h.poli(pts(hx - 2 + fx, y0 + 2, hx + 3 + fx, y0 + 2, hx + fx, y0 + (if (pose.boca == 'o') 5 else 7)), OURINHO)
            if (pose.boca == 'o') h.rt(hx - 1 + fx, y0 + 7, 3, 1, tom(OURINHO, .7f))
            for (dx in intArrayOf(-4, 0, 4)) {
                h.p1(hx + dx, hy - 8, claro)
                h.p1(hx + dx, hy - 7, tom(claro, .8f))
            }
        }
        if (i == URSO) {
            h.oval(hx + fx, y0 + 4, 6.4f, 4.6f, claro)
            h.rt(hx - 2 + fx, y0 + 1, 5, 2, TINTA)
            h.p1(hx - 1 + fx, y0 + 1, cor(150, 120, 130))
            h.p1(hx + fx, y0 + 3, TINTA)
            boca = hx + fx to y0 + 6
            h.rt(hx - 4 + ex, hy - 14, 8, 5, cor(152, 36, 56))
            h.rt(hx - 4 + ex, hy - 14, 8, 1, cor(210, 74, 84))
            h.rt(hx - 4 + ex, hy - 10, 8, 1, OURINHO)
            h.p1(hx + 4 + ex, hy - 14, OURINHO)
            h.rt(hx + 5 + ex, hy - 13, 1, 4 + tw, OURINHO)
        }
        val coruja = i == CORUJA
        for ((ox, y) in olhos) {
            var x = ox
            when (pose.olhos) {
                'a' -> {
                    h.rt(x, y - 1, if (coruja) 3 else 2, if (coruja) 4 else 3, TINTA)
                    if (coruja) {
                        x--
                        h.p1(x + 1, y - 1, cor(255, 255, 255))
                        h.p1(x + 1, y, tom(OURINHO, .9f))
                        h.p1(x + 1, y + 1, tom(OURINHO, .9f))
                        h.p1(x + 4, y, OURINHO)
                        h.p1(x + 4, y + 1, OURINHO)
                    } else {
                        h.p1(x, y - 1, cor(255, 255, 255))
                    }
                }
                'h' -> {
                    h.p1(x - 1, y + 1, TINTA)
                    h.rt(x, y, 2, 1, TINTA)
                    h.p1(x + 2, y + 1, TINTA)
                }
                else -> {
                    h.p1(x - 1, y, TINTA)
                    h.rt(x, y + 1, 2, 1, TINTA)
                    h.p1(x + 2, y, TINTA)
                }
            }
        }
        if (i != SAPO) {
            h.rt(hx - 9 + fx, y0 + 2, 2, 1, ROSA)
            h.rt(hx + 8 + fx, y0 + 2, 2, 1, ROSA)
        }
        val (x, y) = boca ?: return
        if (pose.boca == 'o') {
            h.oval(x, y + 1, if (i == SAPO) 4f else 1.6f, 2, cor(110, 26, 40))
            h.p1(x, y + 2, ROSA)
        } else if (i != SAPO) {
            h.p1(x - 1, y, TINTA)
            h.p1(x + 1, y, TINTA)
            h.p1(x, y - 1, TINTA)
            if (pose.boca == 's') {
                h.p1(x - 2, y - 1, TINTA)
                h.p1(x + 2, y - 1, TINTA)
            }
        }
    }

    /** O músico inteiro numa pose. A folha devolvida vale até a próxima chamada. */
    fun artista(i: Int, pose: PoseMusico): Folha {
        val b = BICHOS[i]
        val pelo = b.pelo
        val claro = b.claro
        val roupa = b.roupa
        val urso = i == URSO
        val cx = 36 + (if (urso) 3 else 0)
        val d = pose.d
        val bob = pose.bob
        val curva = pose.curva
        val hy = 28 + bob + curva
        val topo = 37 + bob + (curva * .6f).roundToInt()
        val vira = if (i < 2) -1 else 1
        val dobra = curva / 10f
        val sh = (dobra * 5).roundToInt() * vira
        val hx = cx + pose.inc + (dobra * 7).roundToInt() * vira
        val q = pose.prep
        fun vai(a: IntArray, c: IntArray) = p(
            lerp(a[0].toFloat(), c[0].toFloat(), q).roundToInt(),
            lerp(a[1].toFloat(), c[1].toFloat(), q).roundToInt(),
        )

        val folha = corpo
        folha.limpa()
        // Rabo.
        val lado = -d
        val w = pose.cauda
        if (i == RAPOSA) {
            for (k in 0..16) {
                val s = k / 16f
                val r = 2 + sin(s * 3) * 3.4f
                val x = (cx + lado * (7 + s * 13) + w * s * s * .4f).roundToInt()
                val y = (56 - s * s * 19 - (w * s * .5f).roundToInt()).roundToInt()
                if (s > .72f) folha.oval(x, y, r, r, claro) else folha.oval(x, y, r, r, luzDe(pelo))
            }
        }
        if (i == GATO) {
            for (k in 0..22) {
                val s = k / 22f
                folha.oval(
                    (cx + lado * (8 + sin(s * 2.6f) * 13) + w * s * s * 1.3f).roundToInt(),
                    (56 - s * 24 + max(0f, s - .8f) * 16).roundToInt(), 1.6f, 1.6f, if (k > 19) claro else pelo,
                )
            }
        }
        if (urso) folha.oval(cx + lado * 10, 53, 3.6f, 3.6f, luzDe(pelo))
        if (i == CORUJA) {
            folha.poli(pts(cx + lado * 5, 52, cx + lado * 15, 59 + (if (w > 0) 1 else 0), cx + lado * 11, 61, cx + lado * 3, 58), tom(pelo, .75f))
        }
        if (curva != 0) {
            folha.g.copyInto(inclinado)
            folha.limpa()
            val sobe = (dobra * 6).roundToInt()
            for (k in inclinado.indices) if (inclinado[k] != 0) folha.p1(k % 72, k / 72 - sobe, inclinado[k])
        }
        folha.contorna()
        // Pernas e pés.
        pose.pes.forEachIndexed { n, (off, alto) ->
            val s = if (n != 0) 1 else -1
            val x = cx + off
            val y = 64 - alto
            val ponta = if (pose.face != 0) d else s
            val passo = if (pose.face != 0) d * alto else 0
            if (i == CORUJA) {
                folha.traco(cx + s * 4, 54, x, y - 3, 1f, BICO)
                folha.rt(x - 3, y - 2, 7, 1, BICO)
                for (k in intArrayOf(-3, 0, 3)) folha.p1(x + k, y - 1, BICO)
            } else if (i == SAPO) {
                folha.traco(cx + s * 5, 53, x + s, y - 3, 2.4f, tom(pelo, .86f))
                folha.oval(x + ponta, y - 2, 5, 1.8f, pelo)
                for (k in intArrayOf(-4, 0, 4)) folha.p1(x + ponta + k, y - 1, claro)
            } else {
                folha.traco(cx + s * 4, 50, x + passo, y - 4, 2.2f, if (n != 0) tom(roupa, 1.05f) else tom(roupa, .42f))
                folha.rt(x - 2, y - 6, 5, 2, if (n != 0) cor(232, 186, 120) else cor(120, 82, 56))
                folha.oval(x + ponta, y - 2, 4.4f, 2.4f, luzDe(if (n != 0) cor(150, 94, 58) else BOTA))
            }
        }
        folha.contorna()
        // Tronco.
        val t = tronco
        t.limpa()
        if (i == CORUJA) {
            val cy = ((topo + 55) / 2f).roundToInt()
            val ox = cx + (sh * .6f).roundToInt()
            t.oval(ox, cy, 10.5f, (55 - topo) / 2f + 1, luzDe(pelo))
            t.oval(ox, cy + 2, 6.5f, (55 - topo) / 2f - 2, claro)
            for (y in cy - 2 until cy + 9 step 3) for (x in -4..4 step 3) t.p1(cx + x + ((y shr 1) and 1), y, tom(claro, .72f))
            for (k in -8..8) t.rt(cx + k, topo + 2 + (if (abs(k) % 4 < 2) 1 else 0), 1, 2, cor(244, 238, 224))
        } else {
            t.poli(pts(cx + sh - 7, topo, cx + sh + 7, topo, cx + 10, 51, cx - 10, 51)) { x, _ ->
                if (x < cx - 6) tom(roupa, 1.22f) else if (x > cx + 5) tom(roupa, .72f) else roupa
            }
            t.poli(pts(cx + sh - 4, topo, cx + sh + 4, topo, cx + sh, topo + 8), claro)
            t.rt(cx - 9, 47, 19, 2, cor(70, 40, 30))
            t.rt(cx - 2, 47, 4, 2, OURINHO)
            t.rt(cx, topo + 10, 2, 2, OURINHO)
            t.rt(cx - 10, 50, 21, 1, OURINHO)
            if (i == SAPO || urso) {
                t.poli(pts(cx, topo + 4, cx - 5, topo + 1, cx - 5, topo + 7), OURINHO)
                t.poli(pts(cx, topo + 4, cx + 5, topo + 1, cx + 5, topo + 7), OURINHO)
                t.rt(cx - 1, topo + 3, 2, 3, cor(150, 100, 40))
            }
        }
        t.contorna()
        folha.junta(t)
        // Cabeça.
        val h = cabeca
        h.limpa()
        desenhaCabeca(i, hx, hy, pose, pose.face * d, (curva * .2f).roundToInt())
        if (i == SAPO && pose.papo != 0) h.oval(hx, hy + 9, 4 + pose.papo * 2, 2 + pose.papo, luzDe(claro))
        h.contorna()
        if (curva == 0) folha.junta(h)
        // Instrumento e braços.
        val ins = instrumento
        val a = bracos
        ins.limpa()
        a.limpa()
        val ombro = topo + 3 + (dobra * 4).roundToInt()
        val omE = p(cx + sh - 8, ombro)
        val omD = p(cx + sh + 8, ombro)
        fun braco(o: IntArray, para: IntArray) {
            val lad = if (o === omE) -1 else 1
            var m = para
            if (curva != 0 && i != URSO) {
                val peito = -1
                val alvo = if (lad == peito) p(cx + sh + 1, 54) else if (i > 1) p(cx + lad * 19, 44) else null
                if (alvo != null) {
                    m = p(
                        lerp(m[0].toFloat(), alvo[0].toFloat(), dobra).roundToInt(),
                        lerp(m[1].toFloat(), alvo[1].toFloat(), dobra).roundToInt(),
                    )
                }
            }
            if (i == CORUJA) {
                for (k in 0..8) {
                    val s = k / 8f
                    a.oval(
                        lerp(o[0].toFloat(), m[0].toFloat(), s).roundToInt(), lerp(o[1].toFloat(), m[1].toFloat(), s).roundToInt(),
                        3.6f - s * 1.4f, 3.6f - s * 1.4f, if (k % 3 == 2) tom(pelo, .7f) else tom(pelo, .9f),
                    )
                }
                for (k in intArrayOf(-2, 0, 2)) a.p1(m[0] + k, m[1] + 2, tom(pelo, .7f))
            } else {
                a.traco(o[0], o[1], m[0], m[1], 2f, tom(roupa, 1.14f))
                a.oval(m[0], m[1], 2.4f, 2.2f, pelo)
                a.p1(m[0] - 1, m[1] - 1, tom(pelo, 1.3f))
            }
        }
        val repE = p(cx - 11, 50 + bob)
        val repD = p(cx + 11, 50 + bob)
        if (i == RAPOSA) {
            val c = vai(p(cx + 9, 45 + bob), p(cx - 3, 49 + bob))
            val n = vai(p(cx + 14, 29 + bob), p(cx + 20, 37 + bob + pose.inc))
            ins.traco(c[0], c[1], n[0], n[1], 1f, cor(112, 70, 40))
            ins.rt(n[0] - 1, n[1] - 2, 4, 4, cor(82, 50, 30))
            ins.p1(n[0] - 2, n[1] - 1, OURINHO)
            ins.p1(n[0] + 3, n[1] + 1, OURINHO)
            ins.oval(c[0], c[1], 8, 6.6f) { _, _, u, v ->
                if (u * .5f + v < -.6f) cor(240, 178, 98) else if (u * .5f + v > .55f) cor(148, 84, 40) else cor(208, 134, 62)
            }
            ins.oval(c[0], c[1], 2.4f, 2.4f, cor(70, 36, 24))
            ins.rt(c[0] - 6, c[1] + 3, 5, 1, cor(92, 50, 26))
            ins.fio(c[0] - 3, c[1] + 1, n[0], n[1], cor(248, 238, 206))
            val casa = lerp(.62f, pose.casa, q)
            braco(omE, vai(repE, p(c[0] - 1, c[1] - 5 + pose.palheta)))
            braco(omD, p(lerp(c[0].toFloat(), n[0].toFloat(), casa).roundToInt(), lerp(c[1].toFloat(), n[1].toFloat(), casa).roundToInt() + 1))
        }
        if (i == GATO) {
            val de = vai(p(cx + 11, 55 + bob), p(hx - 3, hy + 8))
            val ate = vai(p(cx + 14, 32 + bob), p(hx + 21, hy + 6))
            fun emX(k: Float) = lerp(de[0].toFloat(), ate[0].toFloat(), k)
            fun emY(k: Float) = lerp(de[1].toFloat(), ate[1].toFloat(), k)
            ins.traco(de[0], de[1], ate[0], ate[1], 1f, cor(204, 212, 230))
            ins.fio(de[0], de[1] - 1, ate[0], ate[1] - 1, cor(252, 254, 255))
            ins.rt(de[0] - 1, de[1] - 1, 2, 3, OURINHO)
            ins.rt(ate[0] - 1, ate[1] - 1, 2, 3, OURINHO)
            for (k in 5..8) ins.p1(emX(k / 10f), emY(k / 10f), TINTA)
            val m1 = vai(repE, p(emX(.36f).roundToInt(), emY(.36f).roundToInt() + 3))
            val onde = lerp(.42f, .68f, q)
            val m2 = p(emX(onde).roundToInt(), emY(onde).roundToInt() + 3)
            braco(omE, m1)
            braco(omD, m2)
            if (q > .9f) {
                listOf(m1, m2).forEachIndexed { n, m ->
                    for (k in 0..1) {
                        val alto = pose.dedos[n * 2 + k]
                        a.rt(m[0] - 2 + k * 3, m[1] - 4 - alto * 2, 2, 3, claro)
                    }
                }
            }
        }
        if (i == SAPO && pose.semInstrumento) {
            braco(omE, repE)
            braco(omD, repD)
        } else if (i == SAPO) {
            val na = if (pose.fim) 1f else q
            val ty = lerp(40f, 46f, na).roundToInt() + bob
            val tx = cx + lerp(-d * 10f, 0f, na).roundToInt()
            ins.rt(tx - 11, ty, 23, 11, cor(176, 44, 50))
            ins.rt(tx - 11, ty, 5, 11, cor(214, 74, 70))
            ins.rt(tx + 7, ty, 5, 11, cor(122, 24, 38))
            var x = tx - 10
            while (x < tx + 9) {
                ins.fio(x, ty + 2, x + 3, ty + 9, OURINHO)
                ins.fio(x + 3, ty + 9, x + 6, ty + 2, OURINHO)
                x += 6
            }
            ins.oval(tx, ty + 11, 11.5f, 2.4f, cor(122, 24, 38))
            ins.rt(tx - 11, ty + 10, 23, 1, OURINHO)
            ins.oval(tx, ty, 11.5f, 3, cor(246, 234, 206))
            ins.oval(tx, ty, 7, 1.6f, cor(224, 204, 172))
            for ((n, s) in intArrayOf(-1, 1).withIndex()) {
                val alt = pose.baqueta[n]
                val m = vai(p(cx + s * 13, 50 + bob), p(cx + s * 14, (48 + bob - alt * .5f).roundToInt()))
                val ponta = vai(p(cx + s * 13, 56), p(cx + s * (4 + (alt shr 2)), (ty - 1 - alt * 1.25f).roundToInt()))
                braco(if (s < 0) omE else omD, m)
                a.fio(m[0], m[1], ponta[0], ponta[1], cor(244, 206, 140))
                a.fio(m[0], m[1] + 1, ponta[0], ponta[1] + 1, cor(140, 92, 50))
                a.oval(ponta[0], ponta[1], 1.6f, 1.6f, cor(255, 250, 234))
                if (pose.toca && alt == 0) {
                    val bx = cx + s * 4
                    val faisca = cor(255, 240, 170)
                    ins.p1(bx + s * 4, ty - 2, faisca)
                    ins.p1(bx + s * 5, ty - 4, faisca)
                    ins.p1(bx - s, ty - 5, faisca)
                }
            }
        }
        if (i == CORUJA) {
            for ((n, s) in intArrayOf(-1, 1).withIndex()) {
                val alt = pose.sino[n]
                val m = vai(p(cx + s * 13, 43 + bob), p(cx + s * 15, 43 + bob - alt))
                val x = m[0]
                val y = m[1]
                val bal = (pose.badalo * s * q).roundToInt()
                ins.rt(x - 1, y + 1, 3, 3, cor(120, 80, 46))
                for (k in 0 until 7) {
                    val dx = (bal * k / 6f).roundToInt()
                    val meia = 2 + (k shr 1)
                    ins.rt(x + dx - meia, y + 4 + k, meia * 2 + 1, 1, if (k < 2) cor(255, 232, 150) else OURINHO)
                    ins.p1(x + dx - meia + 1, y + 4 + k, cor(255, 244, 190))
                }
                ins.rt(x + bal - 5, y + 11, 11, 1, cor(170, 118, 44))
                ins.oval(x + bal * 2, y + 13, 1.6f, 1.6f, cor(150, 100, 40))
                if (pose.toca && alt == 0) {
                    for ((fx, fy) in listOf(-7 to 8, -8 to 6, 7 to 8, 8 to 6)) ins.p1(x + fx, y + fy, cor(255, 240, 170))
                }
                braco(if (s < 0) omE else omD, m)
            }
        }
        if (urso) {
            val bx = cx - lerp(15f, 12f, q).roundToInt()
            val sb = lerp(-7f, 0f, q).roundToInt()
            val madeira = { _: Int, _: Int, u: Float, v: Float ->
                if (u * .7f + v * .4f < -.55f) cor(216, 138, 70) else if (u * .7f + v * .5f > .5f) cor(118, 58, 30) else cor(168, 92, 44)
            }
            ins.rt(bx - 1, 24 + sb, 3, 22, cor(74, 40, 28))
            ins.oval(bx, 23 + sb, 2.6f, 2.6f, cor(168, 92, 44))
            ins.p1(bx, 23 + sb, cor(74, 40, 28))
            ins.rt(bx - 3, 26 + sb, 7, 1, OURINHO)
            ins.rt(bx - 3, 29 + sb, 7, 1, OURINHO)
            ins.oval(bx, 46 + sb, 6.4f, 5, madeira)
            ins.oval(bx, 55 + sb, 8.6f, 7, madeira)
            ins.rt(bx - 4, 49 + sb, 9, 3, cor(168, 92, 44))
            for (k in intArrayOf(-4, 4)) {
                ins.rt(bx + k, 52 + sb, 1, 5, cor(60, 28, 18))
                ins.p1(bx + k - k.sign, 52 + sb, cor(60, 28, 18))
            }
            ins.rt(bx - 3, 56 + sb, 7, 1, cor(244, 220, 170))
            ins.rt(bx - 1, 58 + sb, 3, 4, cor(60, 32, 22))
            for (k in intArrayOf(-1, 1)) ins.fio(bx + k, 27 + sb, bx + k, 58 + sb, cor(240, 230, 200))
            ins.rt(bx, 62 + sb, 1, 2, cor(180, 184, 200))
            var de = vai(p(cx + 14, 54), p(bx - 10 + pose.arco, 50))
            var ate = vai(p(cx + 14, 33), p(bx + 13 + pose.arco, 50))
            if (curva != 0) {
                val mx = lerp(cx + 14f, cx + 19f, dobra).roundToInt()
                val my = lerp(repD[1].toFloat(), 44f, dobra).roundToInt()
                de = p(mx, my + 4)
                ate = p(mx + (dobra * 9).roundToInt(), my - lerp(17f, 6f, dobra).roundToInt())
            }
            ins.fio(de[0], de[1], ate[0], ate[1], cor(252, 246, 226))
            ins.fio(de[0], de[1] - 1, ate[0], ate[1] - 1, cor(124, 60, 40))
            ins.rt(de[0] - 1, de[1] - 1, 2, 3, OURINHO)
            val mao = vai(repD, p(ate[0], ate[1]))
            braco(omE, vai(p(bx + 2, 40 + bob), p(bx + 1, 33 + pose.corda)))
            braco(omD, if (curva != 0) de else if (q < .02f) p(cx + 13, 46 + bob) else mao)
        }
        ins.contorna()
        folha.junta(ins)
        if (curva != 0) folha.junta(h)
        a.contorna()
        folha.junta(a)
        return folha
    }
}

/** Onde cada músico toca, de que lado entra, quando e quantos passos dá. */
internal class Lugar(val x: Int, val y: Int, val d: Int, val t0: Float, val n: Int, val v: Float)

internal val PALCO = listOf(
    Lugar(64, 113, 1, 3f, 80, 14f),
    Lugar(94, 123, -1, 8.5f, 112, 15f),
    Lugar(130, 113, -1, 16f, 80, 13f),
    Lugar(35, 123, 1, 21.5f, 48, 13f),
    Lugar(159, 123, -1, 26f, 48, 10f),
)

/** Quando começa o agradecimento, no roteiro de 75 segundos. */
internal const val FIM = 63f

internal val PASSO = arrayOf(
    intArrayOf(-3, 2), intArrayOf(-2, 3), intArrayOf(-1, 4), intArrayOf(0, 4), intArrayOf(1, 3), intArrayOf(2, 2), intArrayOf(3, 1),
)

internal class EmCena(val pose: PoseMusico, var x: Int, val y: Int, var sobe: Int = 0)

/** O que o músico [i] faz no segundo [tempo] do roteiro; nulo se ainda não entrou. */
internal fun cenaDoMusico(i: Int, tempo: Float): EmCena? {
    val lugar = PALCO[i]
    val tau = tempo - lugar.t0
    if (tau < 0) return null
    val tw = lugar.n / lugar.v
    val d = lugar.d
    val rel = tau - tw
    val ciclo = (tempo + i * 1.7f) % 3.9f
    val pisca = ciclo < .16f || (i == 3 && ciclo > .28f && ciclo < .42f)
    val pose = PoseMusico(d)
    pose.bob = if ((tempo * .8f + i * .37f) % 1 < .5f) 0 else 1
    pose.olhos = if (pisca) 'f' else 'a'
    pose.orelha = if ((tempo + i * 2.3f) % 5.1f < .25f) 1 else 0
    pose.cauda = (sin(tempo * 1.7f + i) * 3).roundToInt()
    val s = EmCena(pose, lugar.x, lugar.y)
    if (rel < 0) {
        val andado = floor(tau * lugar.v).toInt()
        val k = andado % 16
        s.x = lugar.x - d * (lugar.n - andado)
        pose.face = 3
        pose.bob = if (k % 8 >= 2 && k % 8 <= 5) -1 else 0
        pose.cauda = (sin(andado * PIF / 8) * 3).roundToInt()
        for (n in 0..1) {
            val f = (k + n * 8) % 16
            val off = if (f <= 8) 4 - f else PASSO[f - 9][0]
            val alto = if (f <= 8) 0 else PASSO[f - 9][1]
            pose.pe(n, (if (n != 0) 3 else -3) + d * off, alto)
        }
        return s
    }
    if (rel < .7f) {
        val u = rel / .7f
        pose.face = 3 - min(3, (u * 4).toInt())
        for (n in 0..1) {
            val de = (if (n != 0) 3 else -3) + d * (if (n != 0) -4 else 4)
            val ate = if (n != 0) 5 else -5
            val v = clamp(u * 2 - n)
            pose.pe(n, lerp(de.toFloat(), ate.toFloat(), v).roundToInt(), (sin(v * PIF) * 2).roundToInt())
        }
        return s
    }
    fun reverencia(b: Float, dura: Float) {
        pose.curva = (10 * clamp(min(b / .45f, (dura - b) / .45f))).roundToInt()
        pose.bob = 0
        if (pose.curva > 1) {
            pose.olhos = 'h'
            pose.boca = 's'
            pose.cauda = (sin(tempo * 7) * 2).roundToInt()
        }
    }
    val prontoEm = tw + 4.1f
    if (tempo >= FIM) {
        pose.fim = true
        pose.prep = 1 - suave(FIM, FIM + 1.2f, tempo)
        val b = tempo - (FIM + 1.6f + i * .12f)
        pose.boca = 's'
        if (b > 0 && b < 1.5f) reverencia(b, 1.5f) else if (b >= 1.5f) pose.olhos = if (pisca) 'f' else if (tempo % 3 < 1.4f) 'h' else 'a'
        return s
    }
    if (rel < .9f) return s
    if (rel < 2.3f) {
        reverencia(rel - .9f, 1.4f)
        return s
    }
    if (rel < 2.8f) return s
    if (tau < prontoEm) {
        pose.prep = suave(0f, 1f, (rel - 2.8f) / 1.2f)
        pose.inc = if (rel > 3.3f && rel < 3.8f) d else 0
        pose.boca = 's'
        return s
    }
    // Tocando: todos no mesmo compasso de meio segundo.
    val b = tempo * 2
    val n = b.toInt()
    val f = b % 1
    val seis = min(5, (f * 6).toInt())
    pose.prep = 1f
    pose.toca = true
    pose.bob = 0
    val pulinho = intArrayOf(0, 0, 0, 1, 2, 1)
    when (i) {
        0 -> {
            pose.palheta = intArrayOf(0, 2, 4, 6, 4, 2)[seis]
            val casas = floatArrayOf(.55f, .74f, .46f, .66f)
            pose.casa = lerp(casas[(n + 3) % 4], casas[n % 4], clamp(f * 2.5f))
            pose.inc = (sin(b * PIF / 4) * 1.6f).roundToInt()
            pose.bob = if (f < .34f) 1 else 0
            pose.cauda = (sin(b * PIF / 2) * 4).roundToInt()
            pose.pe(0, -5, 0)
            pose.pe(1, 5, pulinho[seis])
            pose.olhos = if (pisca) 'f' else if (n % 8 >= 5) 'h' else 'a'
            pose.boca = if (n % 8 >= 2 && n % 8 < 4 && f < .66f) 'o' else 's'
        }
        1 -> {
            val m = (b * 3).toInt() % 8
            pose.dedos = arrayOf(
                intArrayOf(1, 0, 0, 0), intArrayOf(0, 1, 0, 0), intArrayOf(0, 0, 1, 0), intArrayOf(0, 1, 0, 1),
                intArrayOf(0, 0, 0, 1), intArrayOf(0, 0, 1, 0), intArrayOf(1, 0, 0, 1), intArrayOf(0, 0, 0, 0),
            )[m]
            pose.inc = (sin(b * PIF / 4) * 2).roundToInt()
            pose.bob = if (sin(b * PIF / 2) > .3f) 1 else 0
            pose.cauda = (sin(b * PIF / 4 + 1) * 4).roundToInt()
            pose.olhos = if (n % 12 >= 9) (if (pisca) 'f' else 'a') else 'f'
            pose.boca = 'o'
        }
        2 -> {
            val alturas = intArrayOf(0, 2, 5, 8, 7, 4)
            pose.baqueta[0] = alturas[seis]
            pose.baqueta[1] = alturas[min(5, (((f + .5f) % 1) * 6).toInt())]
            pose.papo = if (f < .34f) 1 else 0
            pose.bob = if (f < .17f || (f >= .5f && f < .67f)) 1 else 0
            if (n % 8 == 7) {
                s.sobe = intArrayOf(0, 2, 3, 3, 2, 0)[seis]
                if (s.sobe != 0) {
                    pose.pe(0, -7, 0)
                    pose.pe(1, 7, 0)
                }
            }
            pose.olhos = if (pisca) 'f' else if (n % 8 >= 6) 'h' else 'a'
            pose.boca = if (n % 8 == 7) 'o' else 'n'
        }
        3 -> {
            val onda = sin(b * PIF)
            pose.sino[0] = (max(0f, onda) * 9).roundToInt()
            pose.sino[1] = (max(0f, -onda) * 9).roundToInt()
            pose.badalo = (sin(b * PIF * 2) * 2).roundToInt()
            pose.inc = (-onda * 2).roundToInt()
            pose.bob = if (f < .25f) 1 else 0
            pose.cauda = if (n % 2 != 0) 1 else -1
            pose.boca = if (n % 8 >= 6) 'o' else 'n'
            pose.pe(0, -5, if (onda < -.7f) 1 else 0)
            pose.pe(1, 5, if (onda > .7f) 1 else 0)
        }
        else -> {
            val onda = sin(b * PIF / 2)
            pose.arco = (onda * 6).roundToInt()
            val c = intArrayOf(0, 5, 2, 7)
            val m = (n shr 1) % 4
            pose.corda = lerp(c[(m + 3) % 4].toFloat(), c[m].toFloat(), clamp((b % 2) * 1.5f)).roundToInt()
            pose.inc = (sin(b * PIF / 4) * 2).roundToInt()
            pose.bob = if (abs(onda) > .9f) 1 else 0
            pose.olhos = if (n % 16 >= 12) (if (pisca) 'f' else 'a') else if (n % 16 >= 8) 'h' else 'f'
            pose.boca = 's'
            pose.pe(0, -5, 0)
            pose.pe(1, 5, pulinho[if (n % 2 != 0) seis else 0])
        }
    }
    return s
}
