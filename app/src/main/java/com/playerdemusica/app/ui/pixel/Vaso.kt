package com.playerdemusica.app.ui.pixel

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/*
 * O evento Vaso caído (linha do tempo em segundos, a partir do começo):
 *   0 a 3,9     o gato anda até o pedestal e senta olhando o vaso (5,3 a 5,8: agacha e mexe o rabo)
 *   5,8 a 7,6   ele levanta nas patas de trás e pula duas vezes: a pata bate no vaso aos 6,25 (balança) e aos 7,15 (derruba)
 *   6,2 a 8,3   o vaso de rosas balança, gira e cai para a frente; aos 8,3 quebra: cacos que quicam, rosas, poça e poeira
 *   8,3 a 17,6  o gato leva um susto ("!"), se vira de frente e foge para fora da tela, levantando poeira
 *   12 a 17     no salão, o sapo se levanta e sai andando; o banquinho e o tambor ficam vazios
 *   18 a 28     na galeria, o sapo chega andando da esquerda com um vaso novo equilibrado na cabeça
 *   28,5 a 32,7 ele varre os cacos e a poça com a vassoura
 *   33 a 34,2   se curva e põe o vaso novo no pedestal, com um brilho; vai embora
 *   44 a 51,4   o gato volta andando; no salão, o sapo volta ao lugar dele (44 a 50)
 */
internal const val SAPO_SAI = 12f
internal const val SAPO_ENTRA_NA_GALERIA = 18f
internal const val SAPO_VOLTA = 44f
internal const val SAPO_NO_LUGAR = 50f

private const val VELOCIDADE_SAPO = 18f
private const val X_CACOS = 136
private const val CHAO_GALERIA = 134

/** Quando o sapo larga o vaso novo no pedestal e vai embora. */
private const val SAPO_SAI_DA_GALERIA = 34.2f

/** Quando o vaso de rosas está no pedestal: antes da pancada e depois de o sapo ter posto o novo. */
internal fun vasoNoLugar(k: Float) = k < 6.2f || k >= SAPO_SAI_DA_GALERIA

private fun entre(x: Float, a: Float, b: Float) = clamp((x - a) / (b - a))

private val PORCELANA = cor(44, 92, 108)
private val PORCELANA_LUZ = cor(108, 168, 180)
private val OURO_VASO = cor(214, 166, 82)
private val VERDE_VASO = cor(60, 100, 60)
private val ROSA_VASO = cor(168, 32, 48)

/* O vaso de rosas ponto a ponto, para poder girar. Eixo: u para a direita, v para baixo, zero no meio da base. */
private const val GU = 21
private const val GV = 36

private val GRADE: IntArray = IntArray(GU * GV).also { g ->
    fun s(u: Int, v: Int, c: Int) {
        if (u in -10..10 && v in -30..5) g[(v + 30) * GU + u + 10] = c or OPACO
    }
    for (v in -10..0) for (u in -5..5) {
        val a = u / 5.2f
        val b = (v + 5) / 5.2f
        if (a * a + b * b <= 1.05f) s(u, v, PORCELANA)
    }
    for (v in -11..-9) for (u in -2..2) s(u, v, PORCELANA)
    for (u in -3..3) s(u, -12, OURO_VASO)
    for (v in -8..-5) {
        s(-3, v, PORCELANA_LUZ)
        s(-2, v, PORCELANA_LUZ)
    }
    for (u in -4..4) s(u, -3, OURO_VASO)
    for ((x, y) in listOf(-5 to -18, 0 to -22, 5 to -17, 1 to -16)) {
        for (i in 0..12) {
            val t = i / 12f
            s((t * x).roundToInt(), (-12 + t * (y + 13)).roundToInt(), VERDE_VASO)
        }
        for (dy in -2..2) for (dx in -2..2) if (dx * dx + dy * dy <= 5) s(x + dx, y + dy, ROSA_VASO)
        s(x - 1, y - 1, cor(232, 92, 92))
        s(x, y, cor(104, 16, 34))
    }
    s(-6, -14, cor(92, 140, 76))
    s(6, -13, cor(92, 140, 76))
}

/** O vaso girado em [ang] radianos; [cx] e [cy] são o meio dele (8 pontos acima da base). */
private fun Tela.vasoGira(cx: Int, cy: Int, ang: Float, tinta: (Int) -> Int) {
    val c = cos(ang)
    val s = sin(ang)
    for (dy in -27..27) for (dx in -27..27) {
        val u = (dx * c + dy * s).roundToInt()
        val v = (-dx * s + dy * c).roundToInt() - 8
        if (u !in -10..10 || v !in -30..5) continue
        val cor = GRADE[(v + 30) * GU + u + 10]
        if (cor != 0) px(cx + dx, cy + dy, tinta(cor and 0xFFFFFF))
    }
}

/* Os cacos: saem do ponto da batida, quicam uma vez e param. É função do tempo, não guarda estado. */
private val CACOS_V = arrayOf(
    floatArrayOf(-34f, -30f, 1f), floatArrayOf(-18f, -44f, 2f), floatArrayOf(-6f, -38f, 0f), floatArrayOf(10f, -50f, 1f),
    floatArrayOf(24f, -34f, 2f), floatArrayOf(40f, -42f, 0f), floatArrayOf(-26f, -22f, 3f), floatArrayOf(32f, -26f, 3f),
    floatArrayOf(4f, -30f, 4f), floatArrayOf(-12f, -26f, 4f), floatArrayOf(18f, -20f, 2f),
)
private val CACOS_COR = intArrayOf(PORCELANA, PORCELANA_LUZ, OURO_VASO, ROSA_VASO, VERDE_VASO)
private val CACOS_TAM = arrayOf(intArrayOf(4, 3), intArrayOf(3, 2), intArrayOf(4, 2), intArrayOf(3, 3), intArrayOf(3, 2))
private val CACOS_PISO = intArrayOf(126, 128, 130, 127, 129, 131, 126, 129, 128, 130, 127)
private const val IMPACTO_X = 168
private const val IMPACTO_Y = 123

private fun cacoEm(i: Int, k: Float): FloatArray {
    val t = k - 8.3f
    var x = IMPACTO_X.toFloat()
    var y = IMPACTO_Y.toFloat()
    var vx = CACOS_V[i][0]
    var vy = CACOS_V[i][1]
    val piso = CACOS_PISO[i].toFloat()
    val dt = 1f / 30f
    for (q in 0 until (min(t, 3f) * 30).toInt()) {
        vy += 150f * dt
        x += vx * dt
        y += vy * dt
        if (y >= piso) {
            y = piso
            vy = -vy * .32f
            vx *= .55f
            if (abs(vy) < 12f) {
                vy = 0f
                vx = 0f
            }
        }
    }
    return floatArrayOf(x, y, CACOS_V[i][2])
}

private fun Tela.cacosDoVaso(k: Float, tinta: (Int) -> Int) {
    if (k < 8.3f) return
    val varre = entre(k, 28.6f, 32.6f)
    for (i in CACOS_V.indices) {
        var (x, y, c) = cacoEm(i, k)
        if (varre > 0f) {
            val e = clamp((varre * CACOS_V.size - i * .8f) / 2.2f)
            x += (163 + (i % 4) * 2 - x) * e
            y += (130 + (i % 2) - y) * e
            if (k >= 32.6f + (i % 3) * .15f) continue
        }
        val (w, h) = CACOS_TAM[c.toInt()]
        ret(x.roundToInt(), y.roundToInt(), w, h, tinta(CACOS_COR[c.toInt()]))
    }
}

private fun Tela.poca(k: Float, tinta: (Int) -> Int) {
    if (k < 8.3f) return
    val f = entre(k, 8.3f, 9.8f) * (1 - entre(k, 28.6f, 32.4f))
    if (f <= 0f) return
    elipse(IMPACTO_X + 2, 129, (11 * f).roundToInt(), (2.4f * f).roundToInt(), tinta(cor(70, 122, 150)), .6f)
    elipse(IMPACTO_X - 1, 129, (5 * f).roundToInt(), (1 * f).roundToInt(), tinta(cor(150, 200, 220)), .45f)
}

/** Uma nuvenzinha de poeira que sobe e some em 0,9 s; [u] é o tempo desde que começou. */
internal fun Tela.poeira(u: Float, x: Int, y: Int) {
    val v = clamp(u / .9f)
    if (u <= 0f || v >= 1f) return
    for ((dx, dy, r) in listOf(Triple(-6, 0, 5), Triple(0, -3, 6), Triple(6, 0, 5))) {
        val f = .5f + v * .7f
        elipse(x + dx * (1 + v), y + dy - v * 7, (r * f).roundToInt(), (r * .4f * f).roundToInt(), cor(216, 206, 226), .55f * (1 - v))
    }
}

/** O "!" do susto, em cima da cabeça do gato. */
internal fun Tela.exclama(x: Int, y: Int) {
    ret(x - 1, y - 1, 4, 8, cor(20, 10, 24))
    ret(x, y, 2, 5, cor(252, 226, 110))
    ret(x, y + 6, 2, 2, cor(252, 226, 110))
}

private fun Tela.vassoura(hx: Int, hy: Int, bx: Int, by: Int) {
    linha(hx, hy, bx, by - 8, cor(132, 88, 50))
    linha(hx + 1, hy, bx + 1, by - 8, cor(96, 60, 34))
    ret(bx - 5, by - 8, 11, 7, cor(214, 176, 96))
    ret(bx - 5, by - 8, 11, 1, cor(132, 88, 50))
    for (d in intArrayOf(-4, -1, 2, 5)) ret(bx + d, by - 4, 1, 4, cor(168, 128, 64))
}

/** O banquinho e o tambor do sapo, que ficam à espera dele no salão. */
internal fun Tela.banquinho(x: Int, y: Int) {
    val mad = cor(168, 92, 44)
    val escuro = cor(96, 52, 32)
    ret(x - 9, y - 12, 19, 3, mad)
    ret(x - 9, y - 12, 19, 1, cor(216, 138, 70))
    ret(x - 7, y - 9, 3, 9, escuro)
    ret(x + 5, y - 9, 3, 9, escuro)
    ret(x - 7, y - 4, 15, 1, escuro)
    ret(x + 13, y - 10, 13, 10, cor(150, 74, 40))
    ret(x + 13, y - 10, 13, 2, cor(236, 214, 160))
    ret(x + 13, y - 4, 13, 1, cor(232, 190, 96))
    ret(x + 13, y - 10, 2, 10, cor(196, 110, 60))
}

/** Um músico andando de lado para [d] (1 direita, -1 esquerda), no passo [andado] (um desenho por ponto). */
internal fun poseAndando(d: Int, andado: Int): PoseMusico {
    val pose = PoseMusico(d)
    val k = andado % 16
    pose.face = 3
    pose.bob = if (k % 8 in 2..5) -1 else 0
    pose.cauda = (sin(andado * PIF / 8) * 3).roundToInt()
    for (n in 0..1) {
        val f = (k + n * 8) % 16
        val off = if (f <= 8) 4 - f else PASSO[f - 9][0]
        val alto = if (f <= 8) 0 else PASSO[f - 9][1]
        pose.pe(n, (if (n != 0) 3 else -3) + d * off, alto)
    }
    return pose
}

/** O sapo no salão durante o evento; [normal] é o que o roteiro de hoje faria. */
internal fun sapoNoSalao(k: Float, normal: EmCena?): EmCena? {
    if (normal == null || k < SAPO_SAI || k >= SAPO_NO_LUGAR) return normal
    val lugar = PALCO[SAPO]
    return when {
        k < SAPO_SAI + 5f -> {
            val andado = floor((k - SAPO_SAI) * VELOCIDADE_SAPO).toInt()
            EmCena(poseAndando(1, andado).apply { semInstrumento = true }, lugar.x + andado, lugar.y)
        }
        k < SAPO_VOLTA -> null
        else -> {
            val andado = floor((k - SAPO_VOLTA) * VELOCIDADE_SAPO).toInt()
            val x = lugar.x + 90 - andado
            if (x <= lugar.x) normal else EmCena(poseAndando(-1, andado).apply { semInstrumento = true }, x, lugar.y)
        }
    }
}

/** O banquinho com o tambor aparece quando o sapo se levanta (ele deixa o tambor ali) e some quando ele volta ao lugar. */
internal fun banquinhoVazio(k: Float) = k >= SAPO_SAI && k < SAPO_NO_LUGAR - 1f

/**
 * O sapo na galeria: chega pela esquerda com um vaso novo equilibrado na cabeça, varre os cacos e a poça com a vassoura,
 * se curva para pôr o vaso no pedestal e vai embora. [tinta] aplica a luz do cenário ao vaso.
 */
internal fun Tela.sapoNaGaleria(k: Float, musicos: Musicos, tinta: (Int) -> Int) {
    if (k < SAPO_ENTRA_NA_GALERIA) return
    val chegada = SAPO_ENTRA_NA_GALERIA + (X_CACOS + 40) / VELOCIDADE_SAPO
    val x: Int
    val pose: PoseMusico
    var vara = false
    var curva = 0
    when {
        k < chegada -> {
            val andado = floor((k - SAPO_ENTRA_NA_GALERIA) * VELOCIDADE_SAPO).toInt()
            x = -40 + andado
            pose = poseAndando(1, andado)
        }
        k < SAPO_SAI_DA_GALERIA -> {
            x = X_CACOS
            pose = PoseMusico(1)
            if (k >= chegada + .7f) {
                curva = (10 * min(1f, min(entre(k, 32.8f, 33.5f), (SAPO_SAI_DA_GALERIA - k) / .5f))).roundToInt().coerceAtLeast(0)
                pose.curva = curva
                pose.olhos = 'h'
                pose.boca = 's'
            }
            vara = k >= chegada && k < 32.7f
        }
        else -> {
            val andado = floor((k - SAPO_SAI_DA_GALERIA) * VELOCIDADE_SAPO).toInt()
            x = X_CACOS - andado
            pose = poseAndando(-1, andado)
        }
    }
    if (x < -45 || x > 240) return
    pose.semInstrumento = true
    elipse(x, CHAO_GALERIA, 14, 2, cor(16, 6, 16), .6f)
    musicos.artista(SAPO, pose).poe(this, x - 36, CHAO_GALERIA - 63)
    if (vara) {
        val bx = if (k < 28.5f) 186 else (184 - 8 * sin((k - 28.5f) * 3.4f) - entre(k, 28.6f, 32.6f) * 16).roundToInt()
        vassoura(x + 17, 124, bx, 135)
    }
    if (k < SAPO_SAI_DA_GALERIA) {
        // O vaso novo na cabeça dele até o pedestal.
        val u = entre(k, 33.2f, SAPO_SAI_DA_GALERIA)
        val vx = lerp((x + 2).toFloat(), 153f, u).roundToInt()
        val vy = lerp(93f + curva * 1.2f, 89f, u).roundToInt()
        vasoGira(vx, vy - 8, 0f, tinta)
    }
}

/**
 * O vaso de rosas na galeria durante o evento: balança, gira, cai e quebra; depois a poça, os cacos e, no fim, o brilho
 * do vaso novo. [tinta] aplica a luz do cenário a cada cor. Vai por cima do gato e por baixo do sapo.
 */
internal fun Tela.vasoDoEvento(k: Float, tinta: (Int) -> Int) {
    if (k >= SAPO_SAI_DA_GALERIA && k < 35.4f) {
        val u = (k - SAPO_SAI_DA_GALERIA) / 1.2f
        val branco = cor(255, 240, 170)
        for ((n, c) in listOf(148 to 76, 160 to 70, 154 to 64).withIndex()) {
            val (x, y) = c
            if ((u * 3 + n * .5f) % 1f < .5f) {
                px(x, y - 1, branco)
                px(x, y + 1, branco)
                px(x - 1, y, branco)
                px(x + 1, y, branco)
                px(x, y, cor(255, 255, 255))
            }
        }
    }
    if (k < 6.2f || k >= SAPO_SAI_DA_GALERIA) return
    if (k < 8.3f) {
        var cx = 153
        var cy = 81
        val ang: Float
        when {
            k < 7.15f -> {
                // Balança depois da primeira pancada e vai parando.
                val u = max(0f, k - 6.25f)
                ang = .17f * sin(u * 16) * exp(-u * 2.2f)
            }
            k < 7.6f -> {
                val u = entre(k, 7.15f, 7.6f)
                ang = .45f * u + sin(u * 14) * .06f
                cx = 153 + (2 * u).roundToInt()
            }
            else -> {
                val u = entre(k, 7.6f, 8.3f)
                ang = .45f + u * u * 3.1f
                cx = lerp(155f, IMPACTO_X.toFloat(), u).roundToInt()
                cy = lerp(81f, IMPACTO_Y - 2f, u * u).roundToInt()
            }
        }
        vasoGira(cx, cy, ang, tinta)
        // Faíscas da pancada, do lado onde a pata bate.
        for (c in floatArrayOf(6.25f, 7.15f)) {
            if (k >= c && k < c + .2f) {
                val branco = cor(255, 255, 255)
                px(146, 84, branco)
                px(144, 86, branco)
                px(146, 89, branco)
                px(144, 82, branco)
            }
        }
    } else if (k < 8.5f) {
        val u = entre(k, 8.3f, 8.5f)
        for (i in 0 until 8) {
            val a = i * PIF / 4
            ret(
                (IMPACTO_X + cos(a) * (4 + u * 12)).roundToInt(), (IMPACTO_Y + sin(a) * (3 + u * 12 * .7f)).roundToInt(),
                2, 2, cor(255, 255, 255), .8f * (1 - u),
            )
        }
    }
    poca(k, tinta)
    cacosDoVaso(k, tinta)
    if (k in 8.3f..9.4f) poeira(k - 8.3f, IMPACTO_X, IMPACTO_Y + 2)
}
