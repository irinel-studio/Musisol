package com.playerdemusica.app.ui.pixel

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sign
import kotlin.math.sin

private const val GL = 64
private const val GA = 52
private const val CHAO_GATO = 132

/** Onde o gato fica na frente do pedestal quando derruba o vaso. */
private const val X_PEDESTAL = 143

/** Os segundos em que o gato está no ponto mais alto de cada pulo, quando a pata bate no vaso. */
private const val PULO_1 = 6.25f
private const val PULO_2 = 7.15f

/** Pontos por segundo ao andar: um desenho novo a cada ponto, para a pata não escorregar. */
private const val VELOCIDADE = 14f

private val BASE = cor(234, 142, 60)
private val PELO_CLARO = cor(252, 218, 166)
private val LISTA = cor(172, 80, 34)
private val PELO_LUZ = cor(255, 180, 96)
private val LONGE = cor(160, 82, 44)
private val FORA = cor(30, 12, 20)
private val ROSA = cor(236, 128, 132)
private val OLHO = cor(176, 236, 110)

/** Uma posição do corpo: ancas, peito, cabeça, pernas (joelho e pata) e rabo. */
private class Pose(
    val h: FloatArray,
    val c: FloatArray,
    val cab: FloatArray,
    val l: Array<FloatArray>,
    val rabo: Array<FloatArray>,
    var o: Float = 0f,
    var boca: Float = 0f,
    var lingua: Float = 0f,
    var rf: Float = 0f,
    var pf: Float = 0f,
    var esc: Float = 0f,
)

private fun f(vararg v: Float) = v

private enum class Jeito { Passo, Pe, Senta, Lambe, Espreguica, Deitado, Dorme }

private fun emPe() = Pose(
    f(16f, 22f, 6.6f, 6f), f(30f, 21.5f, 6.6f, 6f), f(38f, 14f),
    arrayOf(f(21f, 29f, 18.5f, 33f), f(35f, 29f, 35.5f, 33f), f(16f, 29f, 13.5f, 33f), f(30f, 29f, 30.5f, 33f)),
    arrayOf(f(11f, 20f), f(2f, 17f), f(5f, 4f)),
    o = 1f,
)

private val PASSOS_NO_AR = arrayOf(intArrayOf(-4, 2), intArrayOf(-2, 3), intArrayOf(0, 4), intArrayOf(2, 3), intArrayOf(4, 1))

/** O passo tem 16 desenhos: 11 no chão e 5 no ar. */
private fun andando(quadro: Int): Pose {
    val p = emPe()
    val sobe = if (quadro % 8 >= 2 && quadro % 8 < 6) -1 else 0
    intArrayOf(8, 12, 0, 4).forEachIndexed { i, fase ->
        val k = (quadro + fase) % 16
        val dx = if (k <= 10) 5 - k else PASSOS_NO_AR[k - 11][0]
        val alto = if (k <= 10) 0 else PASSOS_NO_AR[k - 11][1]
        val tras = i % 2 == 0
        val l = p.l[i]
        val bx = l[2]
        l[2] = bx + dx
        l[3] = 33f - alto
        l[0] = bx + (dx / 2f).roundToInt() + (if (tras) 3f else -.5f) + (if (alto != 0) 1f else 0f)
        l[1] = 29f - (alto * .6f).roundToInt()
    }
    p.h[1] += sobe
    p.c[1] += if ((quadro + 2) % 8 >= 2 && (quadro + 2) % 8 < 6) -1f else 0f
    p.cab[1] += if ((quadro + 6) % 8 >= 2 && (quadro + 6) % 8 < 6) -1f else 0f
    fun s(k: Float) = sin(quadro / 16f * 2 * PIF - k)
    p.rabo[0] = f(11f, 20f + sobe)
    p.rabo[1] = f(2f + (s(0f) * 2).roundToInt(), 17f + sobe)
    p.rabo[2] = f(5f + (s(1.3f) * 4).roundToInt(), 4f + s(1.3f).roundToInt())
    return p
}

/* Parado: o peito enche um ponto e o rabo balança de vez em quando. */
private fun folego(tempo: Float): Float = if ((tempo / 3.2f) % 1 < .45f) 1f else 0f

private fun abana(tempo: Float): Float {
    val k = (tempo % 4.6f) / 1.4f
    return if (k < 1) (sin(k * 2 * PIF) * 4).roundToInt().toFloat() else 0f
}

private fun pisca(tempo: Float, n: Int): Float = if ((tempo * 10).toInt() % n < 2) 0f else 1f

private fun Pose.respira(b: Float): Pose {
    h[1] -= b / 2
    h[3] += b / 2
    c[1] -= b / 2
    c[3] += b / 2
    cab[1] -= b
    return this
}

private fun sentado(tempo: Float): Pose {
    val a = abana(tempo)
    return Pose(
        f(19f, 25.5f, 8.4f, 7.4f), f(29f, 20.5f, 5.6f, 8f), f(33f, 9f),
        arrayOf(f(28f, 29f, 27.5f, 33f), f(34f, 28f, 35.5f, 33f), f(25f, 28f, 22.5f, 33f), f(29f, 28f, 30.5f, 33f)),
        arrayOf(f(13f, 29f), f(1f, 36f), f(11f + a, 32f - abs(a))),
        o = pisca(tempo, 41),
    ).respira(folego(tempo))
}

/**
 * Em pé nas patas de trás, com o braço do tamanho de uma pata de verdade (uns 13 pontos, do ombro à ponta).
 * [pata] vai de -1 (braço armado para cima) a 1 (batida para a frente); 0 é o braço levantado, parado.
 */
private fun empinado(tempo: Float, pata: Float): Pose {
    val a = abana(tempo)
    val repouso = f(29f, 8f, 33f, 3f)
    val armada = f(29f, 6f, 31f, -1f)
    val batida = f(31f, 8f, 36f, 3f)
    val l3 = if (pata < 0f) meio(repouso, armada, -pata) else meio(repouso, batida, pata)
    return Pose(
        f(17f, 26f, 6.4f, 6f), f(24f, 11f, 6f, 7.5f), f(27f, 1f),
        arrayOf(f(20f, 30f, 18f, 33f), f(29f, 9f, 32f, 4f), f(15f, 30f, 13f, 33f), l3),
        arrayOf(f(11f, 28f), f(2f, 31f), f(3f + min(0f, a), 22f)),
        o = 1f,
    )
}

private fun pose(jeito: Jeito, tempo: Float): Pose = when (jeito) {
    Jeito.Passo -> andando(0)
    Jeito.Pe -> {
        val p = emPe()
        val a = abana(tempo)
        p.rabo[2] = f(5f + a, 4f + abs(a) / 2)
        p.o = pisca(tempo, 37)
        p.respira(folego(tempo))
    }
    Jeito.Senta -> sentado(tempo)
    Jeito.Lambe -> {
        val p = sentado(tempo)
        val sobe = if ((tempo * 10).toInt() % 8 < 4) 0f else 2f
        p.cab[0] = 33f
        p.cab[1] = 12f + sobe
        p.l[3] = f(39f, 29f, 42.5f, 19f + sobe)
        p.o = 0f
        p.lingua = if (sobe != 0f) 0f else 1f
        p.pf = 1f
        p
    }
    Jeito.Espreguica -> Pose(
        f(15f, 17f, 6.4f, 6f), f(30f, 26f, 7.2f, 4.8f), f(38f, 22f),
        arrayOf(f(22f, 25f, 18.5f, 33f), f(41f, 31f, 47.5f, 33f), f(17f, 25f, 13.5f, 33f), f(37f, 31f, 43.5f, 33f)),
        arrayOf(f(10f, 14f), f(3f, 8f), f(9f + abana(tempo), 1f)),
        boca = 1f,
    )
    // Deitado: esfinge, cabeça erguida, patas da frente esticadas.
    Jeito.Deitado -> {
        val a = abana(tempo)
        Pose(
            f(18f, 27f, 8.6f, 6f), f(29f, 25.5f, 7f, 7f), f(36f, 13f),
            arrayOf(f(22f, 31f, 27.5f, 33f), f(37f, 31f, 47.5f, 33f), f(14f, 29f, 22.5f, 33f), f(34f, 31f, 43.5f, 33f)),
            arrayOf(f(11f, 30f), f(5f, 34f), f(1f, 32f - abs(a) * 2)),
            o = pisca(tempo, 43),
        ).respira(folego(tempo))
    }
    // Dormindo: enrolado, cabeça baixa e o rabo cobrindo o focinho.
    Jeito.Dorme -> {
        val a = abana(tempo * .6f) / 3
        Pose(
            f(20f, 24f, 10.4f, 9f), f(29f, 26f, 9f, 7f), f(35f, 25f),
            arrayOf(f(24f, 30f, 26f, 32f), f(32f, 30f, 34f, 32f), f(22f, 30f, 24f, 32f), f(30f, 30f, 32f, 32f)),
            arrayOf(f(11f, 27f), f(31f, 43f), f(43f, 23f - a.roundToInt())),
            rf = 1f,
            esc = 1f,
        ).respira(folego(tempo * .8f))
    }
}

private fun meio(a: FloatArray, b: FloatArray, k: Float) = FloatArray(a.size) { lerp(a[it], b[it], k) }

/** De uma pose para outra: cada pata fica plantada até a sua vez e então dá um passo. */
private fun passagem(a: Pose, b: Pose, k: Float): Pose {
    val s = suave(0f, 1f, k)
    val p = Pose(
        meio(a.h, b.h, s), meio(a.c, b.c, s), meio(a.cab, b.cab, s),
        Array(4) { meio(a.l[it], b.l[it], s) },
        Array(3) { meio(a.rabo[it], b.rabo[it], s) },
        o = lerp(a.o, b.o, s), boca = lerp(a.boca, b.boca, s), lingua = lerp(a.lingua, b.lingua, s),
        rf = lerp(a.rf, b.rf, s), pf = lerp(a.pf, b.pf, s), esc = lerp(a.esc, b.esc, s),
    )
    val espera = floatArrayOf(0f, .3f, .15f, .45f)
    for (i in 0 until 4) {
        val de = a.l[i]
        val ate = b.l[i]
        if (abs(ate[2] - de[2]) <= 1.5f) continue
        val v = clamp((k - espera[i]) / .55f)
        val l = p.l[i]
        l[0] = lerp(de[0], ate[0], v)
        l[1] = lerp(de[1], ate[1], v)
        l[2] = (lerp(de[2], ate[2], v) - .5f).roundToInt() + .5f
        l[3] = (lerp(de[3], ate[3], v) - if (v > 0 && v < 1) sin(PIF * v) * 3 else 0f).roundToInt().toFloat()
    }
    return p
}

private fun novaFolha() = Folha(GL, GA, 6, 8)

private fun Folha.fecha() = contorna(FORA, pulaContorno = false)

private fun Folha.rabo(t: Array<FloatArray>, tinta: Int) {
    var ax = t[0][0]
    var ay = t[0][1]
    for (i in 1..18) {
        val k = i / 18f
        fun q(n: Int) = (1 - k) * (1 - k) * t[0][n] + 2 * (1 - k) * k * t[1][n] + k * k * t[2][n]
        val x = q(0)
        val y = q(1)
        osso(ax, ay, x, y, 1.8f, 1.6f, if (i > 15) PELO_CLARO else if (i % 4 == 0) LISTA else tinta)
        ax = x
        ay = y
    }
}

private fun gatoDeLado(p: Pose): Folha {
    val folha = novaFolha()
    val hx = p.h[0]
    val hy = p.h[1]
    val hrx = p.h[2]
    val hry = p.h[3]
    val cx = p.c[0]
    val cy = p.c[1]
    val crx = p.c[2]
    val cry = p.c[3]
    val enrolado = p.esc > .5f
    fun perna(i: Int, tinta: Int, pata: Int) {
        val (jx, jy, x, y) = p.l[i]
        val tras = i % 2 == 0
        val ax = if (tras) hx + 1 else cx + .5f
        val ay = if (tras) hy + 1 else cy + 1
        folha.osso(ax, ay, jx, jy, if (tras) 3.2f else 2.3f, 1.35f, tinta)
        folha.osso(jx, jy, x, y - .8f, 1.25f, 1.1f, tinta)
        var k = -.5f
        while (k < 3) {
            folha.p1(x + k, y, pata)
            if (k < 2) folha.p1(x + k, y - 1, pata)
            k += 1
        }
    }
    if (!enrolado) {
        perna(0, LONGE, LONGE)
        perna(1, LONGE, LONGE)
    }
    folha.fecha()
    if (p.rf <= .5f) folha.rabo(p.rabo, BASE)
    val pelo = { x: Int, _: Int, _: Float, v: Float ->
        val l = (x - hx.roundToInt() + 50) % 5
        if (v > .55f) PELO_CLARO else if (v < -.66f) (if (l < 2) LISTA else PELO_LUZ) else if (v < .05f && l == 0) LISTA else BASE
    }
    val lombo = min(hry, cry) - .4f
    folha.osso(hx, hy, cx, cy, lombo, lombo, BASE)
    folha.oval(hx, hy, hrx, hry, pelo)
    folha.oval(cx, cy, crx, cry, pelo)
    if (!enrolado) {
        folha.osso(cx + 1, cy - 1, p.cab[0] - 1, p.cab[1] + 1, 3.8f, 3.3f, BASE)
        folha.oval(cx + 2.5f, cy + 2, 3.4f, 3f, PELO_CLARO)
    }
    folha.fecha()
    if (!enrolado) {
        val antes = folha.g.copyOf()
        perna(2, BASE, PELO_CLARO)
        perna(3, BASE, PELO_CLARO)
        // Risco escuro em volta das pernas da frente, para separar das de trás.
        val longe = LONGE or OPACO
        for (j in 1 until GA - 1) for (i in 1 until GL - 1) {
            val n = j * GL + i
            if (antes[n] == longe && folha.g[n] == longe && (folha.g[n + 1] != antes[n + 1] || folha.g[n - 1] != antes[n - 1])) {
                folha.g[n] = FORA or OPACO
            }
        }
        var a = .5f
        while (a < 2.7f) {
            folha.risco(hx + cos(a + 1.1f) * 4.6f, hy + sin(a + 1.1f) * 4, FORA)
            a += .17f
        }
    } else {
        var a = -1.9f
        while (a < 1.25f) {
            folha.risco(hx + cos(a) * 7, hy + 1 + sin(a) * 6.4f, FORA)
            a += .1f
        }
    }
    // Cabeça por cima, com o próprio contorno.
    val cab = novaFolha()
    val x0 = p.cab[0].roundToInt()
    val y0 = p.cab[1].roundToInt()
    fun orelha(x: Int, y: Int) {
        for (k in 0 until 5) for (i in 0..k) cab.p1(x + i - k / 2, y + k, if (k > 1 && i > 0 && i < k) ROSA else BASE)
    }
    orelha(x0 - 3, y0 - 9)
    orelha(x0 + 4, y0 - 9)
    cab.oval(x0, y0, 6.5f, 5.4f) { x, _, _, v -> if (v < -.55f && (x - x0 + 40) % 3 == 0) LISTA else if (v < -.75f) PELO_LUZ else BASE }
    cab.oval(x0 - 5, y0 + 1, 2f, 2.6f, BASE)
    cab.oval(x0 + 4, y0 + 2, 3.4f, 2.2f, PELO_CLARO)
    cab.fecha()
    if (p.o > .5f) {
        for (j in -2..0) {
            cab.p1(x0 + 1, y0 + j, OLHO)
            cab.p1(x0 + 2, y0 + j, FORA)
            cab.p1(x0 + 3, y0 + j, if (j == -2) FORA else OLHO)
        }
        cab.p1(x0 + 1, y0 - 2, cor(255, 255, 230))
    } else {
        for (i in 0..3) cab.p1(x0 + i, y0 - (if (i == 0 || i == 3) 1 else 0), FORA)
    }
    cab.p1(x0 + 6, y0 + 1, ROSA)
    cab.p1(x0 + 7, y0 + 1, ROSA)
    cab.p1(x0 + 6, y0 + 3, FORA)
    cab.p1(x0 + 5, y0 + 4, FORA)
    if (p.boca > .6f) {
        for ((a, b) in listOf(4 to 3, 5 to 3, 4 to 5, 5 to 5, 3 to 4, 6 to 4)) cab.p1(x0 + a, y0 + b, FORA)
        cab.p1(x0 + 4, y0 + 4, ROSA)
        cab.p1(x0 + 5, y0 + 4, ROSA)
    }
    folha.junta(cab)
    for ((a, b) in listOf(8 to 2, 9 to 1, 8 to 4, 9 to 5)) folha.p1(x0 + a, y0 + b, cor(236, 222, 206))
    // O que passa na frente de tudo: o rabo de quem dorme e a pata que se lambe.
    val frente = novaFolha()
    if (p.rf > .5f) {
        frente.rabo(p.rabo, cor(212, 112, 44))
        frente.fecha()
    }
    if (p.pf > .5f) {
        val (jx, jy, x, y) = p.l[3]
        frente.osso(cx + 2, cy + 3, jx, jy, 2f, 1.5f, BASE)
        frente.osso(jx, jy, x, y, 1.5f, 1.4f, BASE)
        frente.oval(x, y, 2.1f, 1.9f, PELO_CLARO)
        frente.fecha()
        if (p.lingua > .5f) {
            frente.p1(x - 2, y - 2, ROSA)
            frente.p1(x - 3, y - 2, ROSA)
            frente.p1(x - 2, y - 3, ROSA)
        }
    }
    folha.junta(frente)
    return folha
}

/** A cabeça de frente, no meio da virada. */
private fun cabecaDeFrente(x: Float, y: Float): Folha {
    val c = novaFolha()
    for ((dx, lado) in listOf(-5 to -1, 5 to 1)) {
        for (k in 0 until 5) for (i in 0..k) {
            c.p1(x + dx + (if (lado < 0) i - k / 3 else -i + k / 3), y - 9 + k, if (k > 1 && i > 0 && i < k) ROSA else BASE)
        }
    }
    val xr = x.roundToInt()
    c.oval(x, y, 7.6f, 5.6f) { px, _, _, v -> if (v < -.55f && abs(px - xr) % 3 == 0) LISTA else BASE }
    c.oval(x, y + 2.5f, 3.8f, 2.4f, PELO_CLARO)
    c.fecha()
    for (dx in intArrayOf(-4, 2)) {
        for (j in -2..0) {
            c.p1(x + dx, y + j, OLHO)
            c.p1(x + dx + 1, y + j, FORA)
            c.p1(x + dx + 2, y + j, OLHO)
        }
        c.p1(x + dx, y - 2, cor(255, 255, 230))
    }
    c.p1(x, y + 2, ROSA)
    c.p1(x - .6f, y + 2, ROSA)
    c.p1(x, y + 3, FORA)
    c.p1(x - 2, y + 4, FORA)
    c.p1(x + 1, y + 4, FORA)
    return c
}

/** 0: três quartos saindo; 1: de frente; 2: três quartos chegando. */
private fun gatoVirando(passo: Int): Folha {
    val folha = novaFolha()
    if (passo == 1) {
        folha.rabo(arrayOf(f(30f, 27f), f(42f, 27f), f(37f, 9f)), BASE)
        folha.fecha()
        folha.oval(25.5f, 23.5f, 8f, 7.2f, BASE)
        folha.oval(25.5f, 25f, 4.2f, 5f, PELO_CLARO)
        for (x in intArrayOf(19, 32)) {
            folha.oval(x, 28, 2.8f, 4.2f, BASE)
            folha.osso(x.toFloat(), 29f, x.toFloat(), 32f, 1.6f, 1.4f, PELO_CLARO)
            for (i in -2..2) folha.p1(x + i, 33, PELO_CLARO)
        }
        for (x in f(22.5f, 28.5f)) {
            folha.osso(x, 24f, x, 31.5f, 1.3f, 1.2f, BASE)
            var i = -1.5f
            while (i < 2) {
                folha.p1(x + i, 32, PELO_CLARO)
                folha.p1(x + i, 33, PELO_CLARO)
                i += 1
            }
        }
        folha.fecha()
        folha.junta(cabecaDeFrente(25.5f, 14f))
        return folha
    }
    val p = emPe()
    val lado = if (passo != 0) -1 else 1
    fun aperta(x: Float) = (25.5f + (x - 25.5f) * .62f * lado - .5f).roundToInt() + .5f
    p.h[0] = aperta(p.h[0])
    p.c[0] = aperta(p.c[0])
    p.l.forEach {
        it[0] = aperta(it[0])
        it[2] = aperta(it[2])
    }
    p.rabo.forEach { it[0] = aperta(it[0]) }
    folha.rabo(p.rabo, BASE)
    p.l.forEachIndexed { i, (jx, jy, x, y) ->
        val tinta = if (i < 2) LONGE else BASE
        folha.osso(if (i % 2 != 0) p.c[0] else p.h[0], 23f, jx, jy, 2.5f, 1.35f, tinta)
        folha.osso(jx, jy, x, y - .8f, 1.25f, 1.1f, tinta)
        var k = -.5f
        while (k < 2) {
            folha.p1(x + k * lado, y, tinta)
            folha.p1(x + k * lado, y - 1, tinta)
            k += 1
        }
    }
    folha.osso(p.h[0], p.h[1], p.c[0], p.c[1], 5.8f, 6f, BASE)
    folha.oval(p.c[0], 23, 4f, 3.6f, PELO_CLARO)
    folha.fecha()
    folha.junta(cabecaDeFrente(25.5f + lado * 5, 13f))
    return folha
}

private enum class Tipo { Fica, Passa, Anda, Vira }

private class Trecho(
    val t0: Float,
    val t1: Float,
    val x: Int,
    val dir: Int,
    val tipo: Tipo,
    val de: Jeito = Jeito.Dorme,
    val para: Jeito = Jeito.Dorme,
    val passos: Int = 0,
)

/** O roteiro inteiro: começa e termina dormindo no mesmo lugar, virado para o mesmo lado. */
private fun roteiro(): List<Trecho> {
    var t = 0f
    var x = 40
    var dir = 1
    var jeito = Jeito.Dorme
    val lista = ArrayList<Trecho>()
    fun poe(tipo: Tipo, dura: Float, de: Jeito = jeito, para: Jeito = jeito, passos: Int = 0) {
        lista += Trecho(t, t + dura, x, dir, tipo, de, para, passos)
        t += dura
    }
    fun fica(dura: Float) = poe(Tipo.Fica, dura)
    fun passa(novo: Jeito, dura: Float = .8f) {
        poe(Tipo.Passa, dura, jeito, novo)
        jeito = novo
    }
    fun anda(n: Int) {
        passa(Jeito.Passo, .4f)
        poe(Tipo.Anda, abs(n) / VELOCIDADE, passos = n)
        x += n
        jeito = Jeito.Passo
        passa(Jeito.Pe, .4f)
    }
    fun vira() {
        poe(Tipo.Vira, .6f)
        dir = -dir
    }
    fica(3.5f); passa(Jeito.Deitado, 1f); fica(.8f); passa(Jeito.Espreguica, 1.1f); fica(1.1f); passa(Jeito.Pe, 1f)
    anda(112); vira(); anda(-64); passa(Jeito.Senta, 1f); fica(2.2f); passa(Jeito.Lambe, .5f); fica(4f); passa(Jeito.Senta, .5f); fica(1.4f); passa(Jeito.Pe, .9f)
    anda(-48); vira(); anda(64); passa(Jeito.Espreguica, 1f); fica(1.2f); passa(Jeito.Pe, 1f)
    vira(); anda(-64); vira(); passa(Jeito.Senta, 1f); fica(1.6f); passa(Jeito.Deitado, 1f); fica(3f); passa(Jeito.Dorme, 1.4f); fica(max(1f, 75 - t))
    return lista
}

internal class Gato {
    fun pintar(tela: Tela, tempo: Float) {
        val s = ROTEIRO.firstOrNull { tempo < it.t1 } ?: ROTEIRO.last()
        val k = clamp((tempo - s.t0) / (s.t1 - s.t0))
        var x = s.x
        var dir = s.dir
        var dorme = false
        val folha = when (s.tipo) {
            Tipo.Anda -> {
                val d = min(abs(s.passos), floor((tempo - s.t0) * VELOCIDADE + 1e-4f).toInt()).coerceAtLeast(0)
                x += s.passos.sign * d
                dir = s.passos.sign
                gatoDeLado(andando(d % 16))
            }
            Tipo.Vira -> gatoVirando(min(2, (k * 3).toInt()))
            Tipo.Passa -> {
                val n = max(1, ((s.t1 - s.t0) * 12).roundToInt())
                gatoDeLado(passagem(pose(s.de, tempo), pose(s.para, tempo), min(n.toFloat(), floor(k * n) + 1) / n))
            }
            Tipo.Fica -> {
                dorme = s.de == Jeito.Dorme
                gatoDeLado(pose(s.de, tempo))
            }
        }
        carimba(tela, folha, x, dir, dorme)
        if (dorme) {
            for (i in 0 until 3) {
                val v = (tempo * .3f + i / 3f) % 1
                val n = if (v < .35f) 3 else if (v < .7f) 4 else 5
                val a = (x + dir * (12 + v * 14)).roundToInt()
                val b = (115 - v * 26).roundToInt()
                val z = cor(232, 228, 255)
                val al = 1 - v * .6f
                tela.ret(a + 1, b + 1, n, 1, cor(20, 10, 30), al * .6f)
                tela.ret(a, b, n, 1, z, al)
                for (j in 1 until n - 1) tela.px(a + n - 1 - j, b + j, z, al)
                tela.ret(a, b + n - 1, n, 1, z, al)
            }
        }
    }

    /** [alto] é quanto o gato está no ar (pontos), para o pulo: a sombra fica no chão e encolhe. */
    private fun carimba(tela: Tela, folha: Folha, x: Int, dir: Int, dorme: Boolean, alto: Int = 0) {
        tela.elipse(x, CHAO_GATO, max(9f, (if (dorme) 18 else 17) - abs(alto) * .3f), 2, cor(6, 3, 10), max(.25f, .62f - abs(alto) * .01f))
        for (j in 0 until GA) for (i in 0 until GL) {
            val c = folha.g[j * GL + i]
            if (c != 0) {
                val col = i - 6
                tela.px(x - 26 + (if (dir > 0) col else 51 - col), CHAO_GATO - 33 + j - 8 - alto, c and 0xFFFFFF)
            }
        }
    }

    /**
     * O gato no evento Vaso caído, [k] segundos depois do começo. Devolve falso quando o evento não o manda
     * fazer nada (antes de começar ou depois de acabar): aí vale o roteiro de sempre.
     */
    /**
     * O gato no evento Vaso caído, [k] segundos depois do começo; [roteiro] é o segundo da música, para saber onde o
     * roteiro de sempre deixou o gato quando o evento começou e onde ele precisa estar quando o evento acabar: assim
     * ele nunca salta de lugar. Devolve falso fora do evento (aí vale o roteiro).
     */
    fun pintarVaso(tela: Tela, k: Float, tempo: Float, roteiro: Float): Boolean {
        if (k < 0 || k >= Evento.VASO.duracao) return false
        var dir = 1
        var alto = 0
        val x: Int
        val folha: Folha
        // Onde o roteiro estava no começo: dali ele se levanta, vira se precisar e anda até o pedestal.
        val ini = ondeNoRoteiro(roteiro - k)
        val vaiPara = if (ini.x <= X_PEDESTAL) 1 else -1
        val viraAntes = ini.dir != vaiPara
        val anda0 = if (viraAntes) 1.4f else .8f
        val distancia = abs(X_PEDESTAL - ini.x)
        val passo = max(VELOCIDADE, distancia / (3.9f - anda0))
        val viraNoFim = vaiPara < 0
        when {
            k < .8f -> {
                x = ini.x
                dir = ini.dir
                val n = 10
                folha = gatoDeLado(passagem(pose(ini.jeito, tempo), pose(Jeito.Pe, tempo), min(n.toFloat(), floor(k / .8f * n) + 1) / n))
            }
            k < anda0 -> {
                x = ini.x
                dir = ini.dir
                folha = gatoVirando(min(2, floor((k - .8f) / .6f * 3).toInt()))
            }
            k < 3.9f -> {
                val d = min(distancia, floor((k - anda0) * passo).toInt())
                x = ini.x + vaiPara * d
                dir = vaiPara
                folha = gatoDeLado(andando(d % 16))
            }
            viraNoFim && k < 4.5f -> {
                x = X_PEDESTAL
                dir = -1
                folha = gatoVirando(min(2, floor((k - 3.9f) / .6f * 3).toInt()))
            }
            k < 5.3f -> {
                val p = pose(Jeito.Senta, tempo)
                if (k > 4.4f) {
                    p.cab[0] = 34f
                    p.cab[1] = 7f
                }
                x = X_PEDESTAL
                folha = gatoDeLado(p)
            }
            k < 5.8f -> {
                // Agacha e mexe o rabo, tremendo de leve.
                val w = clamp((k - 5.3f) / .5f)
                val p = pose(Jeito.Senta, tempo)
                p.cab[0] = 34f
                p.cab[1] = 7f + (w * 3).roundToInt()
                p.c[1] += (w * 2).roundToInt()
                p.rabo[0] = f(13f, 29f)
                p.rabo[1] = f(1f, 36f)
                p.rabo[2] = f(11f + (sin(k * 30) * 5).roundToInt(), 32f)
                x = X_PEDESTAL + (sin(k * 50) * w).roundToInt()
                folha = gatoDeLado(p)
            }
            k < 7.6f -> {
                // Dois pulos em pé: o primeiro balança o vaso, o segundo derruba.
                val c = if (k < 6.7f) PULO_1 else PULO_2
                alto = (14 * abs(sin(PIF * clamp((k - (c - .45f)) / .9f)))).roundToInt()
                x = X_PEDESTAL
                folha = gatoDeLado(empinado(tempo, pataEm(k, c)))
            }
            k < 8.3f -> {
                x = X_PEDESTAL
                folha = gatoDeLado(pose(Jeito.Senta, tempo))
            }
            k < 9.8f -> {
                // Susto: pulinho para trás, pelo eriçado, boca aberta, tremendo.
                val u = clamp((k - 8.3f) / .5f)
                alto = (6 * sin(PIF * u)).roundToInt()
                x = X_PEDESTAL - (6 * u).roundToInt() + sin(k * 40).roundToInt()
                val p = pose(Jeito.Pe, tempo)
                p.boca = 1f
                p.o = 1f
                p.rabo[0] = f(11f, 20f)
                p.rabo[1] = f(8f, 10f)
                p.rabo[2] = f(9f, 0f)
                folha = gatoDeLado(p)
            }
            k < 10.4f -> {
                // Vira de frente e de costas antes de correr.
                x = X_PEDESTAL - 6
                folha = gatoVirando(min(2, floor(clamp((k - 9.8f) / .6f) * 3).toInt()))
            }
            k < 17.6f -> {
                dir = -1
                val d = floor((k - 10.4f) * VELOCIDADE * 1.6f).toInt()
                x = X_PEDESTAL - 6 - d
                folha = gatoDeLado(andando(d % 16))
            }
            k < 44f -> return true
            else -> {
                // Volta andando até onde o roteiro vai estar quando o evento acabar e entra na pose dele.
                val total = Evento.VASO.duracao
                val fim = ondeNoRoteiro(roteiro + (total - k))
                val chegada = 44f + (fim.x + 40) / VELOCIDADE
                when {
                    k < chegada -> {
                        val d = floor((k - 44f) * VELOCIDADE).toInt()
                        x = min(fim.x, -40 + d)
                        folha = gatoDeLado(andando(d % 16))
                    }
                    fim.dir < 0 && k < chegada + .6f -> {
                        x = fim.x
                        folha = gatoVirando(min(2, floor((k - chegada) / .6f * 3).toInt()))
                    }
                    else -> {
                        x = fim.x
                        dir = fim.dir
                        val de = total - .8f
                        val n = 10
                        folha = if (k < de) {
                            gatoDeLado(pose(Jeito.Pe, tempo))
                        } else {
                            gatoDeLado(passagem(pose(Jeito.Pe, tempo), pose(fim.jeito, tempo), min(n.toFloat(), floor((k - de) / .8f * n) + 1) / n))
                        }
                    }
                }
            }
        }
        carimba(tela, folha, x, dir, false, alto)
        if (k in 8.35f..9.9f) tela.exclama(x + 14, (92 - abs(sin((k - 8.35f) * 9)) * 3 - alto).roundToInt())
        if (k in 10.4f..13f) {
            for (i in 0 until 4) {
                val gx = X_PEDESTAL - 6 - i * 10
                val dd = (k - 10.4f) * VELOCIDADE * 1.6f
                if (X_PEDESTAL - 6 - dd < gx) tela.poeira(k - 10.4f - i * .45f, gx + 6, CHAO_GATO + 1)
            }
        }
        return true
    }

    private class Onde(val x: Int, val dir: Int, val jeito: Jeito)

    /** Onde o roteiro de sempre põe o gato no segundo [tempo] da música, para que é virado e em que pose. */
    private fun ondeNoRoteiro(tempo: Float): Onde {
        val t = ((tempo % VOLTA) + VOLTA) % VOLTA
        val s = ROTEIRO.firstOrNull { t < it.t1 } ?: ROTEIRO.last()
        val k = clamp((t - s.t0) / (s.t1 - s.t0))
        return when (s.tipo) {
            Tipo.Anda -> {
                val d = min(abs(s.passos), floor((t - s.t0) * VELOCIDADE + 1e-4f).toInt()).coerceAtLeast(0)
                Onde(s.x + s.passos.sign * d, s.passos.sign, Jeito.Pe)
            }
            Tipo.Vira -> Onde(s.x, if (k < .5f) s.dir else -s.dir, Jeito.Pe)
            Tipo.Passa -> Onde(s.x, s.dir, if (k < .5f) s.de else s.para)
            Tipo.Fica -> Onde(s.x, s.dir, s.de)
        }
    }

    /** A pata do pulo: levanta antes do ponto mais alto, bate nele e volta depois. */
    private fun pataEm(k: Float, c: Float): Float {
        val u = k - c
        fun ate(v: Float, a: Float, b: Float) = clamp((v - a) / (b - a))
        return when {
            u < -.45f -> -.2f
            u < -.12f -> -ate(u, -.45f, -.12f) * .8f - .2f
            u < 0f -> ate(u, -.12f, 0f)
            u < .15f -> 1f
            u < .45f -> 1 - ate(u, .15f, .45f)
            else -> 0f
        }
    }

    companion object {
        private val ROTEIRO = roteiro()

        /** Segundos até o roteiro recomeçar. */
        val VOLTA: Float = ROTEIRO.last().t1
    }
}
