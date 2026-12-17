package com.playerdemusica.app.ui.pixel

import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sign
import kotlin.math.sin

private const val W = Cena.LARGURA

/** Artistas: o salão onde os bichos músicos entram, tocam juntos e agradecem. */
internal class Salao(private val mundo: Mundo = MUNDO) : Cena() {
    private val musicos = Musicos()

    /** O segundo do roteiro: entrada, o número repetido enquanto a música dura e o fim com ela. */
    private fun tempoDoRoteiro(): Float {
        val falta = duracao - segundo
        return when {
            duracao > 0 && falta < 75 - FIM -> 75 - max(0f, falta)
            segundo < 56 -> segundo
            else -> 40 + (segundo - 40) % 16
        }
    }

    override fun pintar() {
        val tempo = tempoDoRoteiro()
        // A cortina, a plateia e as velas seguem o roteiro, não a duração da música.
        val pv = clamp(tempo / 75f)
        val auge = suave(.72f, .8f, pv) * (1 - suave(.87f, .93f, pv))
        val abre = suave(0f, .08f, pv) * (1 - suave(.93f, .995f, pv))
        val ouro = cor(232, 190, 96)
        blocos(0, 106, cor(52, 38, 62), 22, 10)
        // O telão: um arco dourado com a noite pintada.
        fun noArco(x: Int, y: Int, r: Int) =
            if (y >= 62) abs(x - 97) <= r && y < 106 else hypot(x - 97f, y - 62f) <= r
        for (y in 8 until 106) for (x in 38..156) {
            if (!noArco(x, y, 56)) continue
            if (!noArco(x, y, 50)) {
                px(x, y, if (!noArco(x, y, 54)) cor(92, 62, 40) else if (!noArco(x, y, 52)) cor(232, 188, 96) else cor(160, 118, 58))
                continue
            }
            val k = clamp((y - 12) / 94f)
            var tinta = mistura(cor(26, 24, 66), cor(92, 56, 110), floor(k * 6 + bayer(x, y)) / 6)
            val serra = 88 - max(0f, 16 - abs(x - 68) * .7f) - max(0f, 12 - abs(x - 128) * .6f) + sin(x * .4f)
            if (y > serra) tinta = cor(54, 36, 82)
            if (y > 96 + sin(x * .2f) * 2) tinta = cor(36, 24, 58)
            if (y < serra && acaso(x * 31 + y * 13) < .012f) tinta = cor(232, 226, 255)
            px(x, y, tinta)
        }
        disco2(122, 34, 9, cor(244, 232, 200))
        disco2(119, 31, 2, cor(212, 200, 176))
        disco2(125, 38, 1, cor(212, 200, 176))
        for (i in 0 until 22) {
            val a = PIF + i / 21f * PIF
            disco2((97 + cos(a) * 53).roundToInt(), (62 + sin(a) * 53).roundToInt(), 1, cor(255, 226, 140))
        }
        // Castelo pintado no telão.
        for ((x, y, l) in listOf(Triple(58, 72, 7), Triple(66, 64, 9), Triple(76, 74, 8))) {
            val pedra = cor(30, 20, 48)
            ret(x, y, l, 104 - y, pedra)
            tri(x - 1, y, x + l / 2f, y - 9, x + l, y, pedra)
            ret(x + (l shr 1), y + 6, 1, 2, cor(255, 204, 110))
        }
        // Assoalho do palco e a frente entalhada.
        for (y in 104 until 130) {
            val d0 = y - 70f
            for (x in 0 until W) {
                val col = floor((x - 97.5f) / d0 / .3f + 40).toInt()
                val ant = floor((x - 98.5f) / d0 / .3f + 40).toInt()
                var tinta = if (col and 1 == 1) cor(150, 98, 60) else cor(134, 86, 52)
                if (col != ant) tinta = cor(82, 48, 32)
                px(x, y, if (y < 106) tom(tinta, .5f) else if (y < 109) tom(tinta, .75f) else tinta)
            }
        }
        ret(0, 129, W, 1, cor(240, 196, 124))
        ret(0, 130, W, 2, cor(170, 116, 68))
        ret(0, 132, W, 18, cor(74, 38, 30))
        ret(0, 132, W, 1, cor(34, 16, 18))
        for (x in 3 until W step 32) {
            ret(x, 135, 27, 11, cor(96, 52, 36))
            ret(x, 135, 27, 1, cor(40, 20, 20))
            ret(x, 135, 1, 11, cor(40, 20, 20))
            ret(x + 1, 145, 26, 1, cor(140, 86, 54))
            disco2(x + 13, 140, 2, cor(214, 166, 88))
        }
        // Quem toca: cada um entra no seu tempo, seguido pelo seu facho de luz.
        val cores = intArrayOf(cor(255, 214, 140), cor(190, 170, 255), cor(140, 220, 200), cor(255, 150, 170), cor(150, 200, 255))
        val lampadas = intArrayOf(64, 97, 130, 35, 159)
        val kv = mundo.k(Evento.VASO)
        val gente = List(PALCO.size) { i -> cenaDoMusico(i, tempo).let { if (i == SAPO) sapoNoSalao(kv, it) else it } }
        if (banquinhoVazio(kv)) banquinho(PALCO[SAPO].x, PALCO[SAPO].y)
        ret(16, 9, 163, 3, cor(30, 20, 26))
        ret(16, 9, 163, 1, cor(150, 112, 70))
        for ((i, lx) in lampadas.withIndex()) {
            val s = gente[i]
            val k = if (s != null) suave(0f, 1.2f, tempo - PALCO[i].t0) * (1 - suave(.93f, .97f, pv)) else 0f
            val c = cores[i]
            ret(lx - 3, 11, 7, 5, cor(40, 30, 44))
            ret(lx - 4, 16, 9, 2, cor(90, 74, 100))
            if (s == null || k <= 0) continue
            val y = PALCO[i].y
            ret(lx - 3, 17, 7, 1, mistura(c, cor(255, 255, 255), .5f), k)
            for (j in 18 until y) {
                val f = (j - 18f) / (y - 18)
                val meio = lerp(lx.toFloat(), s.x.toFloat(), f)
                val meia = 3 + f * 15
                var x = ceil(meio - meia).toInt()
                while (x <= meio + meia) {
                    px(x, j, c, (if (abs(x - meio) < meia * .55f) .15f else .08f) * k * (1 + auge * .45f))
                    x++
                }
            }
            elipse(s.x, y, 19, 4, c, .32f * k)
        }
        if (pv <= .985f) {
            for (i in intArrayOf(0, 2, 1, 3, 4)) {
                val s = gente[i] ?: continue
                elipse(s.x, s.y, 14 - s.sobe, 2, cor(16, 6, 16), .6f)
                musicos.artista(i, s.pose).poe(this, s.x - 36, s.y - 63 - s.sobe)
            }
        }
        // Uma nota de cada um, saindo do instrumento.
        for ((i, s) in gente.withIndex()) {
            if (s == null || !s.pose.toca) continue
            val k = (t * .42f + i * .23f) % 1
            val x = (s.x + intArrayOf(18, 20, 12, -18, -19)[i] + sin(k * 6 + i) * 3).roundToInt()
            val y = (s.y - intArrayOf(30, 42, 22, 28, 44)[i] - k * 24).roundToInt()
            val c = intArrayOf(cor(255, 222, 140), cor(230, 226, 255), cor(255, 150, 120))[i % 3]
            val a = 1 - k * .8f
            ret(x, y + 5, 3, 2, c, a)
            ret(x + 2, y, 1, 6, c, a)
            ret(x + 3, y, 2, 1, c, a)
            px(x + 4, y + 1, c, a)
        }
        // Lustres.
        for ((n, x) in intArrayOf(46, 150).withIndex()) {
            val y = 26
            ret(x, 12, 1, y - 12, cor(150, 112, 60))
            ret(x - 10, y, 21, 2, cor(214, 166, 88))
            ret(x - 10, y, 21, 1, cor(255, 224, 150))
            ret(x - 2, y + 2, 5, 3, cor(170, 124, 62))
            px(x, y + 5, cor(180, 230, 255))
            for ((i, dx) in intArrayOf(-9, 0, 9).withIndex()) {
                ret(x + dx, y - 4, 2, 4, cor(240, 232, 212))
                chama(x + dx, y - 5, 3 + (acaso((q shr 1) + i + n) * 2).toInt(), i * 3 + n)
            }
            lume(x, y - 4, 22, OURO, .28f, true)
            for (dx in intArrayOf(-7, -3, 4, 8)) {
                ret(x + dx, y + 2, 1, 2 + (dx and 1), cor(170, 220, 250))
                px(x + dx, y + 4 + (dx and 1), cor(240, 252, 255))
            }
        }
        // Velas da ribalta em conchas.
        val acesas = pv > .05f && pv < .95f
        for (x in 14 until W - 8 step 24) {
            ret(x - 4, 135, 11, 3, cor(150, 108, 56))
            ret(x - 3, 134, 9, 1, cor(244, 208, 130))
            for (dx in intArrayOf(-2, 1, 4)) ret(x + dx, 135, 1, 3, cor(98, 68, 36))
            ret(x, 130, 2, 4, cor(240, 232, 212))
            if (acesas) {
                chama(x, 129, 3 + (acaso((q shr 1) + x) * 2).toInt(), x)
                lume(x, 128, 11, OURO, .3f, true)
            } else {
                px(x, 129, cor(50, 34, 28))
            }
        }
        // A plateia, de costas, se levanta.
        val levanta = suave(.25f, .45f, pv) * (1 - suave(.93f, .98f, pv))
        for (i in 0 until 12) {
            val x = (9 + i * 16 + acaso(i + 4) * 4).roundToInt()
            val pulo = if (tocando) (batida * 2 * ((i % 3) + 1) / 2).roundToInt() else 0
            val y = (158 - levanta * (14 + acaso(i) * 6) - pulo).roundToInt()
            val c = cor(24, 12, 28)
            val borda = cor(104, 58, 80)
            elipse(x, y + 13, 9, 9, borda)
            elipse(x, y + 14, 9, 9, c)
            disco2(x, y, 5, borda)
            disco2(x, y + 1, 5, c)
            if (i % 3 == 0) {
                tri(x - 5, y - 1, x - 4, y - 8, x, y - 3, c)
                tri(x + 5, y - 1, x + 4, y - 8, x, y - 3, c)
            } else if (i % 3 == 1) {
                tri(x - 9, y - 1, x + 9, y - 1, x + 2, y - 10, c)
                ret(x - 9, y - 2, 19, 2, c)
                ret(x - 8, y - 2, 17, 1, borda)
            }
        }
        // Cortinas de veludo presas por cordões.
        val vao = lerp(98f, 17f, abre)
        for (y in 0 until 134) {
            val aperto = if (abre > .9f) max(0f, 1 - abs(y - 82) / 40f) * 7 else 0f
            val larg = (vao - aperto + (if (y > 100) (y - 100) * .12f else 0f)).roundToInt()
            val s = if (y < 24) .72f else if (y > 126) .8f else 1f
            val ondula = if (abre > .9f) sin(y * .045f) * .35f else 0f
            for (i in 0 until larg) {
                val fase = (i / max(1f, larg.toFloat()) * (3 + 4 * (1 - abre)) + ondula + 10) % 1
                val c = tom(VELUDO[(fase * 8).toInt().coerceIn(0, 7)], s)
                px(i, y, c)
                px(W - 1 - i, y, c)
            }
            px(larg, y, cor(244, 206, 110))
            px(W - 1 - larg, y, cor(244, 206, 110))
            px(larg + 1, y, cor(30, 10, 20), .5f)
            px(W - 2 - larg, y, cor(30, 10, 20), .5f)
        }
        if (abre > .9f) {
            for ((x, dir) in listOf(1 to 1, W - 2 to -1)) {
                for (i in 0 until 12) {
                    ret(x + dir * i, 81 + (i shr 2), 1, 3, ouro)
                    px(x + dir * i, 81 + (i shr 2), CLARO)
                }
                ret(x + dir * 10 - 1, 86, 4, 4, ouro)
                for (k in 0 until 4) ret(x + dir * 10 - 1 + k, 90, 1, 5 + (k and 1), cor(196, 146, 66))
            }
        }
        // Bandô com franja e o medalhão da lira.
        for (x in 0 until W) {
            val s = abs(sin((x + 1.5f) / 32.5f * PIF))
            val alt = (5 + s * 9).roundToInt()
            val c = VELUDO[if ((x / 4) % 2 != 0) 2 else 4]
            ret(x, 0, 1, alt, if (x % 8 < 2) VELUDO[1] else c)
            ret(x, alt, 1, 2, ouro)
            if (x % 3 == 0) ret(x, alt + 2, 1, 2, cor(196, 146, 66))
        }
        ret(0, 0, W, 3, cor(120, 86, 46))
        ret(0, 2, W, 1, ouro)
        disco2(97, 9, 9, cor(60, 30, 20))
        disco2(97, 9, 8, ouro)
        disco2(97, 9, 6, cor(120, 24, 42))
        for (dx in intArrayOf(-3, 3)) {
            ret(97 + dx, 6, 1, 7, CLARO)
            px(97 + dx - dx.sign, 12, CLARO)
            px(97 + dx + dx.sign, 5, CLARO)
        }
        ret(95, 13, 5, 1, CLARO)
        ret(96, 7, 1, 6, ouro)
        ret(98, 7, 1, 6, ouro)
    }

    private companion object {
        /** Dobras do veludo, com luz de um lado e sombra do outro. */
        val VELUDO = intArrayOf(
            cor(96, 14, 32), cor(128, 22, 40), cor(164, 34, 46), cor(196, 52, 58),
            cor(224, 82, 74), cor(186, 46, 54), cor(146, 28, 44), cor(108, 18, 36),
        )
    }
}
