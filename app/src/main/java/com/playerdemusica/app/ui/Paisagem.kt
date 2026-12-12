package com.playerdemusica.app.ui

import android.graphics.Bitmap
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

private const val W = 130
private const val H = 267

/** Materiais do mapa; o que vem depois está na frente. */
private const val CEU = 0
private const val LONGE = 1
private const val PERTO = 2
private const val CASTELO = 3
private const val CHAO = 4
private const val JANELA = 5
private const val PEDRA = 6
private const val OURO = 7

/** Gerador simples e repetível: a mesma semente desenha sempre a mesma paisagem. */
private class Sorte(private var semente: Long) {
    fun proximo(): Float {
        semente = semente * 16807L % 2147483647L
        return (semente - 1) / 2147483646f
    }
}

private fun rgb(r: Int, g: Int, b: Int) = -0x1000000 or (r shl 16) or (g shl 8) or b

private fun mistura(a: Int, b: Int, k: Float): Int {
    val r = ((a shr 16) and 255) + ((((b shr 16) and 255) - ((a shr 16) and 255)) * k)
    val g = ((a shr 8) and 255) + ((((b shr 8) and 255) - ((a shr 8) and 255)) * k)
    val bl = (a and 255) + (((b and 255) - (a and 255)) * k)
    return rgb(r.toInt(), g.toInt(), bl.toInt())
}

/** Um momento do dia: céu alto, céu baixo, sol, montanha longe, montanha perto e castelo. */
private class Momento(val quando: Float, vararg val cores: Int)

private val AMANHECER = intArrayOf(rgb(27, 22, 56), rgb(196, 102, 106), rgb(255, 179, 122), rgb(90, 60, 92), rgb(56, 40, 63), rgb(31, 23, 38))
private val ECLIPSE = intArrayOf(rgb(4, 3, 8), rgb(74, 13, 18), rgb(10, 6, 8), rgb(34, 9, 14), rgb(20, 6, 10), rgb(10, 3, 5))

private val DIA = listOf(
    Momento(0f, *AMANHECER),
    Momento(0.36f, rgb(43, 74, 120), rgb(217, 189, 132), rgb(255, 233, 163), rgb(87, 96, 122), rgb(52, 58, 77), rgb(29, 31, 43)),
    Momento(0.68f, rgb(58, 21, 48), rgb(210, 86, 44), rgb(255, 179, 71), rgb(92, 36, 51), rgb(56, 22, 34), rgb(29, 13, 19)),
    Momento(0.81f, *ECLIPSE),
    Momento(0.87f, *ECLIPSE),
    Momento(0.97f, *AMANHECER),
    Momento(1f, *AMANHECER),
)

/** De 0 antes de [a] a 1 depois de [b], sem cantos. */
private fun suave(a: Float, b: Float, v: Float): Float {
    val k = ((v - a) / (b - a)).coerceIn(0f, 1f)
    return k * k * (3 - 2 * k)
}

private val BAYER = floatArrayOf(0f, 8f, 2f, 10f, 12f, 4f, 14f, 6f, 3f, 11f, 1f, 9f, 15f, 7f, 13f, 5f)
    .map { it / 16f }.toFloatArray()

/** A gravura em pixel do player: o mapa é desenhado uma vez e a luz muda a cada quadro. */
internal class Paisagem {
    private val mapa = ByteArray(W * H)
    private val pontos = IntArray(W * H)
    private val bitmap = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888)
    val imagem = bitmap.asImageBitmap()
    private val cores = IntArray(6)

    private val estrelas = List(46) { i ->
        val sorte = Sorte(100L + i * 31)
        sorte.proximo()
        Triple((sorte.proximo() * W).toInt().coerceIn(0, W - 1), (sorte.proximo() * 120).toInt(), sorte.proximo() * 6f)
    }

    init {
        desenharMapa()
    }

    private fun por(x: Int, y: Int, m: Int) {
        if (x in 0 until W && y in 0 until H) mapa[y * W + x] = m.toByte()
    }

    private fun caixa(x: Int, y: Int, w: Int, h: Int, m: Int) {
        for (j in 0 until h) for (i in 0 until w) por(x + i, y + j, m)
    }

    private fun serra(base: Float, altura: Float, semente: Long, m: Int) {
        val sorte = Sorte(semente)
        val picos = FloatArray(9) { base - sorte.proximo() * altura }
        for (x in 0 until W) {
            val t = x / W.toFloat() * 8
            val i = t.toInt()
            val y = picos[i] + (picos[i + 1] - picos[i]) * (t - i) + (sorte.proximo() - 0.5f) * 2.4f
            for (j in y.roundToInt() until H) por(x, j, m)
        }
    }

    private fun torre(x: Int, topo: Int, w: Int, agulha: Int, quebrada: Boolean) {
        caixa(x, topo, w, 172 - topo, CASTELO)
        for (i in 0 until agulha) {
            val meio = kotlin.math.ceil((w / 2f + 1) * i / agulha).toInt()
            caixa(x + w / 2 - meio, topo - agulha + i, meio * 2 + w % 2, 1, CASTELO)
        }
        if (quebrada) for (i in 0 until w) caixa(x + i, topo - (i * 7) % 5, 1, 6, CASTELO)
        var y = topo + 5
        while (y < topo + 30) {
            caixa(x + w / 2 - 1, y, 2, 4, JANELA)
            por(x + w / 2 - 1, y, CASTELO)
            y += 11
        }
    }

    private fun arvore(x: Float, y: Float, comprimento: Float, angulo: Float, grossura: Float, sorte: Sorte) {
        if (comprimento < 3) return
        val x2 = x + kotlin.math.cos(angulo) * comprimento
        val y2 = y + sin(angulo) * comprimento
        var i = 0
        while (i <= comprimento) {
            val px = x + (x2 - x) * i / comprimento
            val py = y + (y2 - y) * i / comprimento
            caixa((px - grossura / 2).roundToInt(), py.roundToInt(), max(1, grossura.roundToInt()), 1, CHAO)
            i++
        }
        arvore(x2, y2, comprimento * (0.66f + sorte.proximo() * 0.12f), angulo - 0.35f - sorte.proximo() * 0.5f, grossura * 0.62f, sorte)
        arvore(x2, y2, comprimento * (0.6f + sorte.proximo() * 0.12f), angulo + 0.3f + sorte.proximo() * 0.5f, grossura * 0.62f, sorte)
    }

    /** Arco ogival: dois círculos acima da linha de nascença, colunas retas abaixo. */
    private fun dentroDoArco(x: Int, y: Int, folga: Int): Boolean = if (y >= NASCENCA) {
        x >= 6 + folga && x <= 123 - folga && y <= 188
    } else {
        hypot((x - 6).toFloat(), (y - NASCENCA).toFloat()) <= 117 - folga &&
            hypot((x - 123).toFloat(), (y - NASCENCA).toFloat()) <= 117 - folga
    }

    private fun desenharMapa() {
        serra(146f, 44f, 7, LONGE)
        serra(164f, 26f, 23, PERTO)
        for (x in 56 until W) {
            val y = 170 - sin((x - 56) / 74f * PI.toFloat() * 0.8f) * 16
            for (j in y.toInt() until H) por(x, j, CASTELO)
        }
        torre(80, 112, 9, 16, false)
        torre(91, 128, 18, 0, false)
        torre(109, 104, 8, 0, true)
        torre(70, 140, 7, 8, false)
        var muro = 91
        while (muro < 109) {
            caixa(muro, 125, 2, 3, CASTELO)
            muro += 4
        }
        for (y in 142 until 158) {
            for (x in 96 until 104) if (y > 147 || hypot(x - 99.5f, y - 148f) < 4) por(x, y, JANELA)
        }
        for (x in 0 until W) {
            val y = 178 + sin(x / 11f) * 2 + ((x * 13) % 7) / 4f
            for (j in y.toInt() until H) por(x, j, CHAO)
        }
        listOf(34 to 172, 44 to 175, 58 to 174).forEach { (x, y) ->
            caixa(x, y, 4, 8, CHAO)
            caixa(x + 1, y - 1, 2, 1, CHAO)
        }
        arvore(14f, 184f, 24f, -1.5f, 5f, Sorte(5))
        arvore(124f, 186f, 13f, -1.9f, 3f, Sorte(19))
        for (y in 0 until H) {
            for (x in 0 until W) {
                if (y < 186) {
                    if (!dentroDoArco(x, y, 0)) por(x, y, if (dentroDoArco(x, y, -2)) OURO else PEDRA)
                }
            }
        }
    }

    private fun paleta(p: Float) {
        var i = 0
        while (i < DIA.size - 2 && p > DIA[i + 1].quando) i++
        val a = DIA[i]
        val b = DIA[i + 1]
        val k = ((p - a.quando) / (b.quando - a.quando)).coerceIn(0f, 1f)
        for (n in cores.indices) cores[n] = mistura(a.cores[n], b.cores[n], k)
    }

    private fun m(i: Int) = if (i in mapa.indices) mapa[i].toInt() else CEU

    /** A cena como está agora, para a folha que vira quando a música troca. */
    fun copia(): ImageBitmap = bitmap.copy(Bitmap.Config.ARGB_8888, false).asImageBitmap()

    /** [p] é o momento da música (0 a 1), [t] o tempo das animações e [batida] a força do grave. */
    fun pintar(p: Float, t: Float, batida: Float) {
        paleta(p)
        val (alto, baixo, sol, longe, perto) = cores
        val castelo = cores[5]
        // O sol nasce à esquerda, a lua o alcança no alto e os dois seguem até se pôr.
        val caminho = when {
            p < 0.74f -> 0.04f + 0.46f * (p / 0.74f)
            p < 0.86f -> 0.5f + 0.06f * ((p - 0.74f) / 0.12f)
            else -> 0.56f + 0.48f * ((p - 0.86f) / 0.14f)
        }
        val atraso = if (p < 0.8f) caminho * (1 - suave(0.52f, 0.8f, p)) else -0.34f * suave(0.86f, 1f, p)
        fun arcoX(u: Float) = 8 + 114 * u
        fun arcoY(u: Float) = 170 - sin(PI.toFloat() * u.coerceIn(0f, 1f)) * 102
        val sx = arcoX(caminho)
        val sy = arcoY(caminho)
        val raio = 15f
        val lx = arcoX(caminho - atraso)
        val ly = arcoY(caminho - atraso)
        val total = suave(0.765f, 0.8f, p) * (1 - suave(0.86f, 0.885f, p))
        val corteDoCastelo = if (total > 0.5f) rgb(190, 50, 40) else sol
        val nevoa = mistura(baixo, rgb(190, 180, 190), 0.35f)

        var i = 0
        for (y in 0 until H) {
            val linha = y / 9
            val faixaDoCeu = (y / 170f).coerceIn(0f, 1f) * 9
            for (x in 0 until W) {
                val material = mapa[i].toInt()
                val dz = BAYER[(y and 3) * 4 + (x and 3)]
                var c: Int
                when (material) {
                    CEU -> {
                        c = mistura(alto, baixo, floor(faixaDoCeu + dz) / 9f)
                        val ds = hypot(x - sx, y - sy)
                        if (ds < raio + 13 && (1 - (ds - raio) / 13).coerceIn(0f, 1f) * 0.7f > dz) c = mistura(c, sol, 0.35f)
                        if (ds <= raio) c = sol
                        val dl = hypot(x - lx, y - ly)
                        if (total > 0f && dl > raio && dl < raio + 14) {
                            val angulo = atan2(y - ly, x - lx)
                            val ponta = raio + 4 + 5 * abs(sin(angulo * 7 + t * 0.7f)) * abs(sin(angulo * 3 - t * 0.4f)) + batida * 5
                            if (dl < ponta && (1 - (dl - raio) / (ponta - raio)).coerceIn(0f, 1f) * total * 1.5f > dz) {
                                c = if (dl < raio + 2) rgb(255, 235, 190) else rgb(226, 96, 58)
                            }
                        }
                        if (p > 0.52f && dl <= raio) {
                            c = if (dl > raio - 1 && total > 0.2f) rgb(255, 208, 140) else rgb(7, 4, 8)
                        }
                    }
                    LONGE -> c = if (m(i - W) == CEU) mistura(longe, sol, 0.45f * (1 - total)) else longe
                    PERTO -> c = if (m(i - W) < PERTO) mistura(perto, sol, 0.3f * (1 - total)) else perto
                    CASTELO -> {
                        val vizinho = if (sx < x) m(i - 1) else m(i + 1)
                        c = if (vizinho < CASTELO || m(i - W) < CASTELO) mistura(castelo, corteDoCastelo, 0.45f) else castelo
                    }
                    JANELA -> c = if (sin(t * 5 + x * 3 + y) > -0.8f) rgb(240, 178, 78) else rgb(190, 110, 50)
                    CHAO -> c = if (m(i - W) < CHAO) mistura(castelo, sol, 0.25f * (1 - total)) else rgb(11, 9, 13)
                    OURO -> c = rgb(150, 120, 60)
                    else -> {
                        val junta = y % 9 == 0 || (x + (linha % 2) * 7) % 15 == 0
                        c = if (junta) rgb(12, 10, 14) else if ((x * 7 + y * 13) % 11 < 2) rgb(36, 32, 40) else rgb(29, 26, 33)
                    }
                }
                // Névoa que sobe e adensa com o som.
                if (y in 139..185 && material != OURO && material != PEDRA) {
                    val onda = sin(x * 0.09f + t * 0.55f + y * 0.21f) + sin(x * 0.047f - t * 0.3f - y * 0.34f)
                    val densidade = ((onda * 0.5f + 0.1f + batida * 0.55f) * (1 - abs(y - 168) / 24f)).coerceIn(0f, 1f)
                    if (densidade * 0.9f > dz) c = mistura(c, nevoa, 0.33f)
                }
                pontos[i] = c
                i++
            }
        }

        val brilho = ((p - 0.74f) / 0.08f).coerceIn(0f, 1f) * (1 - ((p - 0.9f) / 0.06f).coerceIn(0f, 1f)) +
            if (p < 0.1f) 1 - p * 10 else 0f
        if (brilho > 0.1f) {
            estrelas.forEach { (x, y, fase) ->
                if (mapa[y * W + x].toInt() == CEU && sin(t * 2 + fase * 3) > -0.3f) pontos[y * W + x] = rgb(235, 225, 200)
            }
        }
        // Corvos.
        for (k in 0 until 4) {
            val x = ((t * (5 + k) + k * 41) % (W + 30)).toInt() - 10
            val y = (52 + k * 11 + sin(t + k * 2) * 4).toInt()
            val asa = if (sin(t * 7 + k * 2) > 0) -1 else 1
            for (a in -2..2) {
                val px = x + a
                val py = y + if (a == 0) 0 else asa
                if (px in 0 until W && mapa[py * W + px].toInt() == CEU) pontos[py * W + px] = rgb(14, 9, 16)
            }
        }
        bitmap.setPixels(pontos, 0, W, 0, 0, W, H)
    }

    companion object {
        const val LARGURA = W
        const val ALTURA = H

        /** Linha do pé da moldura e linha logo acima da ponta do arco. */
        const val PE = 186
        const val TOPO = 30

        /** Linha de onde os dois lados do arco começam a se curvar. */
        private const val NASCENCA = 142

        /** Força do grave que a paisagem usa, suavizada para não piscar. */
        fun suavizar(anterior: Float, alvo: Float): Float = anterior + (alvo.coerceIn(0f, 1f).pow(2) - anterior) * 0.25f
    }
}
