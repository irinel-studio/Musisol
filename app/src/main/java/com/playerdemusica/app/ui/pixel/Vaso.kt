package com.playerdemusica.app.ui.pixel

import kotlin.math.floor
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/*
 * O evento Vaso caído (linha do tempo em segundos, a partir do começo):
 *   0 a 4    o gato anda até o vaso de rosas
 *   5,5 a 8  ele empurra com a pata; o vaso pende (7) e cai (7,6 a 8,3), e quebra
 *   8,3 a 14 o gato se assusta e foge para a esquerda
 *   12 a 17  no salão, o sapo se levanta e sai andando; o banquinho e o tambor ficam vazios
 *   18 a 28  na galeria, o sapo chega andando da esquerda
 *   28 a 33  ele se curva e junta os cacos (somem aos 31)
 *   33 a 43  vai embora; o vaso volta ao lugar aos 44
 *   44 a 50  no salão, o sapo volta ao lugar dele
 */
internal const val SAPO_SAI = 12f
internal const val SAPO_ENTRA_NA_GALERIA = 18f
internal const val SAPO_VOLTA = 44f
internal const val SAPO_NO_LUGAR = 50f

private const val VELOCIDADE_SAPO = 18f
private const val X_CACOS = 136
private const val CHAO_GALERIA = 134
private const val CAIXA = 176f

/** Quando o vaso de rosas está no lugar: antes de pender e depois de o sapo ter arrumado. */
internal fun vasoNoLugar(k: Float) = k < 7f || k >= SAPO_VOLTA

internal fun cacosNoChao(k: Float) = k >= 8.3f && k < 31f

private val PORCELANA = cor(44, 92, 108)
private val PORCELANA_LUZ = cor(108, 168, 180)
private val OURO_VASO = cor(214, 166, 82)
private val ROSA_VASO = cor(168, 32, 48)

/** O vaso de rosas pendendo para a direita e depois caindo; [x] e [y] são o centro do corpo dele. */
internal fun Tela.vasoCaindo(x: Int, y: Int, incl: Int) {
    elipse(x, y, 5, 5, PORCELANA)
    ret(x - 2 + incl / 2, y - 6, 5, 3, PORCELANA)
    ret(x - 3 + incl / 2, y - 7, 7, 1, OURO_VASO)
    ret(x - 2, y - 2, 2, 4, PORCELANA_LUZ)
    ret(x - 4, y + 2, 9, 1, OURO_VASO)
    for ((dx, dy) in listOf(-4 to -12, 0 to -16, 5 to -11)) {
        val cx = x + dx + incl
        disco2(cx, y + dy, 2, ROSA_VASO)
        px(cx - 1, y + dy - 1, cor(232, 92, 92))
    }
}

/** Os cacos e as pétalas no chão. */
internal fun Tela.cacos(x: Int, y: Int) {
    ret(x, y, 3, 2, PORCELANA)
    ret(x + 4, y + 1, 2, 2, PORCELANA_LUZ)
    ret(x + 7, y, 4, 1, PORCELANA)
    ret(x + 10, y + 2, 2, 2, mistura(PORCELANA, cor(0, 0, 0), .3f))
    ret(x + 13, y, 3, 2, OURO_VASO)
    ret(x + 2, y + 2, 2, 1, mistura(PORCELANA, cor(0, 0, 0), .3f))
    px(x + 6, y - 1, ROSA_VASO)
    px(x + 9, y - 1, cor(232, 92, 92))
    px(x + 15, y + 2, ROSA_VASO)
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
            EmCena(poseAndando(1, andado), lugar.x + andado, lugar.y)
        }
        k < SAPO_VOLTA -> null
        else -> {
            val andado = floor((k - SAPO_VOLTA) * VELOCIDADE_SAPO).toInt()
            val x = lugar.x + 90 - andado
            if (x <= lugar.x) normal else EmCena(poseAndando(-1, andado), x, lugar.y)
        }
    }
}

/** O banquinho vazio aparece quando o sapo já saiu de cena e some quando ele volta. */
internal fun banquinhoVazio(k: Float) = k >= SAPO_SAI + 5f && k < SAPO_NO_LUGAR - 1f

/** O sapo na galeria: chega pela esquerda, se curva sobre os cacos e vai embora. */
internal fun Tela.sapoNaGaleria(k: Float, musicos: Musicos) {
    if (k < SAPO_ENTRA_NA_GALERIA) return
    val chegada = SAPO_ENTRA_NA_GALERIA + (X_CACOS + 40) / VELOCIDADE_SAPO
    val curvaAte = chegada + .7f + 4.7f
    val x: Int
    val pose: PoseMusico
    when {
        k < chegada -> {
            val andado = floor((k - SAPO_ENTRA_NA_GALERIA) * VELOCIDADE_SAPO).toInt()
            x = -40 + andado
            pose = poseAndando(1, andado)
        }
        k < curvaAte -> {
            x = X_CACOS
            pose = PoseMusico(1)
            val b = k - chegada - .7f
            val dura = curvaAte - chegada - .7f
            if (b > 0) {
                pose.curva = (10 * min(1f, min(b / .45f, (dura - b) / .45f))).roundToInt().coerceAtLeast(0)
                pose.olhos = 'h'
                pose.boca = 's'
            }
        }
        else -> {
            val andado = floor((k - curvaAte) * VELOCIDADE_SAPO).toInt()
            x = X_CACOS - andado
            pose = poseAndando(-1, andado)
        }
    }
    if (x < -45 || x > 240) return
    elipse(x, CHAO_GALERIA, 14, 2, cor(16, 6, 16), .6f)
    musicos.artista(SAPO, pose).poe(this, x - 36, CHAO_GALERIA - 63)
}

/** O vaso na galeria: pendendo, caindo e quebrado no chão. Antes e depois, é o vaso de sempre. */
internal fun Tela.vasoDoEvento(k: Float) {
    if (k < 7f) return
    if (k < 7.6f) {
        vasoCaindo(153 + ((k - 7f) / .6f * 4).roundToInt() / 2, 84, ((k - 7f) / .6f * 4).roundToInt())
        return
    }
    if (k < 8.3f) {
        val u = (k - 7.6f) / .7f
        vasoCaindo(lerp(155f, 164f, u).roundToInt(), lerp(84f, CHAO_GALERIA - 4f, u * u).roundToInt(), 4)
    }
    if (cacosNoChao(k)) {
        cacos(154, CHAO_GALERIA)
        if (k < 8.7f) {
            ret(150, CHAO_GALERIA - 6, 10, 1, cor(255, 255, 255), .7f)
            ret(156, CHAO_GALERIA - 12, 1, 8, cor(255, 255, 255), .5f)
        }
    }
}
