package com.playerdemusica.app.ui.pixel

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/*
 * O pincel dos cenários. Os desenhos foram passados das amostras aprovadas em
 * docs/mockups (cancoes.modelo.html e cenas.js); os nomes curtos são os mesmos de lá,
 * para uma mudança na amostra se achar fácil aqui. Cores são 0xRRGGBB.
 */

internal const val PIF = PI.toFloat()
internal const val OPACO = -0x1000000

internal fun cor(r: Int, g: Int, b: Int): Int = (r shl 16) or (g shl 8) or b

internal fun tom(c: Int, k: Float): Int = cor(
    (((c shr 16) and 255) * k).toInt().coerceIn(0, 255),
    (((c shr 8) and 255) * k).toInt().coerceIn(0, 255),
    ((c and 255) * k).toInt().coerceIn(0, 255),
)

internal fun mistura(a: Int, b: Int, k: Float): Int {
    val ar = (a shr 16) and 255
    val ag = (a shr 8) and 255
    val ab = a and 255
    return cor(
        (ar + (((b shr 16) and 255) - ar) * k).toInt().coerceIn(0, 255),
        (ag + (((b shr 8) and 255) - ag) * k).toInt().coerceIn(0, 255),
        (ab + ((b and 255) - ab) * k).toInt().coerceIn(0, 255),
    )
}

internal fun lerp(a: Float, b: Float, k: Float): Float = a + (b - a) * k
internal fun clamp(v: Float): Float = v.coerceIn(0f, 1f)
internal fun suave(a: Float, b: Float, v: Float): Float {
    val k = clamp((v - a) / (b - a))
    return k * k * (3 - 2 * k)
}

/** O mesmo "acaso" repetível das amostras (em dupla precisão, para sair igual). */
internal fun acaso(n: Number): Float {
    val s = sin(n.toDouble() * 127.1 + 31.7) * 43758.5453
    return (s - floor(s)).toFloat()
}

internal val BAYER = FloatArray(16).also { a ->
    intArrayOf(0, 8, 2, 10, 12, 4, 14, 6, 3, 11, 1, 9, 15, 7, 13, 5).forEachIndexed { i, v -> a[i] = (v + .5f) / 16f }
}

internal fun bayer(x: Int, y: Int): Float = BAYER[(y and 3) * 4 + (x and 3)]

internal val OURO = cor(255, 196, 104)
internal val CLARO = cor(255, 238, 190)
internal val BRASA = cor(232, 96, 48)

internal open class Tela(val w: Int, val h: Int) {
    val d = IntArray(w * h) { OPACO }

    fun px(x: Int, y: Int, c: Int, a: Float = 1f) {
        if (x < 0 || x >= w || y < 0 || y >= h || a <= 0f) return
        val i = y * w + x
        d[i] = (if (a >= 1f) c else mistura(d[i], c, a)) or OPACO
    }

    fun px(x: Float, y: Float, c: Int, a: Float = 1f) = px(x.roundToInt(), y.roundToInt(), c, a)
    fun px(x: Int, y: Float, c: Int, a: Float = 1f) = px(x, y.roundToInt(), c, a)
    fun px(x: Float, y: Int, c: Int, a: Float = 1f) = px(x.roundToInt(), y, c, a)

    fun ret(x: Number, y: Number, l: Number, alt: Number, c: Int, a: Float = 1f) {
        val fx = x.toFloat()
        val fy = y.toFloat()
        val nl = ceil(l.toFloat()).toInt()
        val na = ceil(alt.toFloat()).toInt()
        for (j in 0 until na) {
            val py = (fy + j).roundToInt()
            for (i in 0 until nl) px((fx + i).roundToInt(), py, c, a)
        }
    }

    fun disco2(cx: Number, cy: Number, r: Int, c: Int, a: Float = 1f) {
        val x = cx.toFloat()
        val y = cy.toFloat()
        for (j in -r..r) for (i in -r..r) if (i * i + j * j <= r * r + r * .8f) px(x + i, y + j, c, a)
    }

    fun elipse(cx: Number, cy: Number, rx: Number, ry: Number, c: Int, a: Float = 1f) {
        val x = cx.toFloat()
        val y = cy.toFloat()
        val ax = rx.toFloat()
        val ay = ry.toFloat()
        var j = -ceil(ay).toInt()
        while (j <= ay) {
            var i = -ceil(ax).toInt()
            while (i <= ax) {
                val u = i / ax
                val v = j / ay
                if (u * u + v * v <= 1f) px(x + i, y + j, c, a)
                i++
            }
            j++
        }
    }

    /** Verdadeiro onde o ponto é céu aberto: só o cenário do castelo usa. */
    open fun ehCeu(x: Int, y: Int): Boolean = false

    /** Luz em degraus pontilhados. */
    fun lume(cx: Number, cy: Number, raio: Number, c: Int, forca: Float, noCeu: Boolean = false) {
        val x0 = cx.toFloat()
        val y0 = cy.toFloat()
        val r = raio.toFloat()
        if (r <= 0f) return
        var y = (y0 - r).toInt()
        while (y <= y0 + r) {
            var x = (x0 - r).toInt()
            while (x <= x0 + r) {
                if (x >= 0 && x < w && y >= 0 && y < h && (noCeu || !ehCeu(x, y))) {
                    val f = 1 - hypot(x - x0, y - y0) / r
                    if (f > 0) {
                        val n = floor(f * 3 + bayer(x, y)) / 3
                        if (n > 0) px(x, y, c, n * forca)
                    }
                }
                x++
            }
            y++
        }
    }

    fun tri(ax: Number, ay: Number, bx: Number, by: Number, cx: Number, cy: Number, c: Int) {
        val x1 = ax.toFloat()
        val y1 = ay.toFloat()
        val x2 = bx.toFloat()
        val y2 = by.toFloat()
        val x3 = cx.toFloat()
        val y3 = cy.toFloat()
        val minx = min(x1, min(x2, x3)).toInt()
        val maxx = ceil(max(x1, max(x2, x3))).toInt()
        val miny = min(y1, min(y2, y3)).toInt()
        val maxy = ceil(max(y1, max(y2, y3))).toInt()
        for (y in miny..maxy) for (x in minx..maxx) {
            val u = (x2 - x1) * (y - y1) - (y2 - y1) * (x - x1)
            val v = (x3 - x2) * (y - y2) - (y3 - y2) * (x - x2)
            val s = (x1 - x3) * (y - y3) - (y1 - y3) * (x - x3)
            if ((u >= 0 && v >= 0 && s >= 0) || (u <= 0 && v <= 0 && s <= 0)) px(x, y, c)
        }
    }

    fun linha(ax: Number, ay: Number, bx: Number, by: Number, c: Int, grossura: Int = 1) {
        val x0 = ax.toFloat()
        val y0 = ay.toFloat()
        val x1 = bx.toFloat()
        val y1 = by.toFloat()
        val n = max(1, hypot(x1 - x0, y1 - y0).toInt())
        for (i in 0..n) {
            val k = i / n.toFloat()
            ret(lerp(x0, x1, k).roundToInt(), lerp(y0, y1, k).roundToInt(), grossura, grossura, c)
        }
    }
}

/** Contorno dos bonecos e móveis. */
internal val CONTORNO = cor(22, 10, 18)

/** Uma camada separada, para desenhar uma peça e contorná-la antes de pôr na cena. Zero é vazio. */
internal class Folha(val w: Int, val h: Int, private val ox: Int = 0, private val oy: Int = 0) {
    val g = IntArray(w * h)
    private val rascunho by lazy { IntArray(w * h) }

    private fun indice(x: Float, y: Float): Int {
        val i = x.roundToInt() + ox
        val j = y.roundToInt() + oy
        return if (i >= 0 && i < w && j >= 0 && j < h) j * w + i else -1
    }

    fun p1(x: Number, y: Number, c: Int) {
        val i = indice(x.toFloat(), y.toFloat())
        if (i >= 0) g[i] = c or OPACO
    }

    fun tem(x: Number, y: Number): Int {
        val i = indice(x.toFloat(), y.toFloat())
        return if (i >= 0) g[i] else 0
    }

    fun rt(x: Number, y: Number, l: Int, a: Int, c: Int) {
        val fx = x.toFloat()
        val fy = y.toFloat()
        for (j in 0 until a) for (i in 0 until l) p1(fx + i, fy + j, c)
    }

    fun oval(cx: Number, cy: Number, rx: Number, ry: Number, c: Int) = oval(cx, cy, rx, ry) { _, _, _, _ -> c }

    fun oval(cx: Number, cy: Number, rx: Number, ry: Number, c: (Int, Int, Float, Float) -> Int) {
        val x0 = cx.toFloat()
        val y0 = cy.toFloat()
        val ax = rx.toFloat()
        val ay = ry.toFloat()
        var y = floor(y0 - ay).toInt()
        while (y <= y0 + ay) {
            var x = floor(x0 - ax).toInt()
            while (x <= x0 + ax) {
                val u = (x - x0) / ax
                val v = (y - y0) / ay
                if (u * u + v * v <= 1.04f) p1(x, y, c(x, y, u, v))
                x++
            }
            y++
        }
    }

    /** [pts] são pares x, y. */
    fun poli(pts: FloatArray, c: Int) = poli(pts) { _, _ -> c }

    fun poli(pts: FloatArray, c: (Int, Int) -> Int) {
        val n = pts.size / 2
        var menor = pts[1]
        var maior = pts[1]
        for (i in 0 until n) {
            menor = min(menor, pts[i * 2 + 1])
            maior = max(maior, pts[i * 2 + 1])
        }
        val xs = FloatArray(n)
        var y = floor(menor).toInt()
        while (y <= maior) {
            var m = 0
            for (i in 0 until n) {
                val ax = pts[i * 2]
                val ay = pts[i * 2 + 1]
                val bx = pts[(i + 1) % n * 2]
                val by = pts[(i + 1) % n * 2 + 1]
                if ((ay <= y && by > y) || (by <= y && ay > y)) xs[m++] = ax + (y - ay) / (by - ay) * (bx - ax)
            }
            xs.sort(0, m)
            var k = 0
            while (k + 1 < m) {
                var x = ceil(xs[k]).toInt()
                while (x <= xs[k + 1]) {
                    p1(x, y, c(x, y))
                    x++
                }
                k += 2
            }
            y++
        }
    }

    /** Traço grosso entre dois pontos, mais grosso numa ponta que na outra. */
    fun osso(ax: Float, ay: Float, bx: Float, by: Float, r0: Float, r1: Float, c: Int) {
        val m = max(r0, r1)
        val dx = bx - ax
        val dy = by - ay
        val n = (dx * dx + dy * dy).let { if (it == 0f) 1f else it }
        var y = floor(min(ay, by) - m).toInt()
        while (y <= max(ay, by) + m) {
            var x = floor(min(ax, bx) - m).toInt()
            while (x <= max(ax, bx) + m) {
                val k = clamp(((x - ax) * dx + (y - ay) * dy) / n)
                if (hypot(x - ax - k * dx, y - ay - k * dy) <= lerp(r0, r1, k)) p1(x, y, c)
                x++
            }
            y++
        }
    }

    /** Escurece o ponto, se já houver desenho ali: a linha que separa uma coxa, uma boca. */
    fun risco(x: Float, y: Float, c: Int) {
        val i = indice(x, y)
        if (i >= 0 && g[i] != 0 && g[i] != (c or OPACO)) g[i] = c or OPACO
    }

    /** Contorna o que há na folha. Com [pulaContorno], o próprio contorno não engrossa. */
    fun contorna(c: Int = CONTORNO, pulaContorno: Boolean = true) {
        val s = rascunho
        g.copyInto(s)
        val linha = c or OPACO
        fun cheio(i: Int) = s[i] != 0 && (!pulaContorno || s[i] != linha)
        for (y in 0 until h) for (x in 0 until w) {
            val i = y * w + x
            if (s[i] != 0) continue
            if ((x > 0 && cheio(i - 1)) || (x < w - 1 && cheio(i + 1)) ||
                (y > 0 && cheio(i - w)) || (y < h - 1 && cheio(i + w))
            ) {
                g[i] = linha
            }
        }
    }

    fun junta(outra: Folha) {
        for (i in g.indices) if (outra.g[i] != 0) g[i] = outra.g[i]
    }

    fun limpa() = g.fill(0)

    fun poe(tela: Tela, x0: Int = 0, y0: Int = 0, luz: Float = 1f) {
        for (i in g.indices) {
            val c = g[i]
            if (c != 0) tela.px(x0 + i % w, y0 + i / w, if (luz == 1f) c and 0xFFFFFF else tom(c, luz))
        }
    }
}

internal fun pts(vararg v: Number): FloatArray = FloatArray(v.size) { v[it].toFloat() }

/* ---------- o dia: céu alto, meio, horizonte, serra 1, serra 2, mata, rocha, rocha luz, pedra,
   pedra luz, sombra, telha, telha luz, ponte, ponte luz, frente, frente luz ---------- */
private val AMANHECER = intArrayOf(
    0x3a3870, 0xb86f8c, 0xffc08a, 0x8e6a94, 0x64497a, 0x43325c, 0x372a48, 0x8f6684, 0x5c4466,
    0xb98098, 0x3a2a48, 0x6e2a48, 0xb25068, 0x463456, 0xa87488, 0x18101f, 0x4c3048,
)

private val QUANDO = floatArrayOf(0f, .10f, .24f, .37f, .49f, .62f, .82f, .93f, 1f)
private val HORAS = arrayOf(
    AMANHECER,
    intArrayOf(0x3f74b8, 0x7fb0dc, 0xf3dcb4, 0x7f93b4, 0x5c708c, 0x3f5a54, 0x4a4652, 0x9c93a0, 0x7d7488, 0xd6c8c4, 0x575066, 0x8c3040, 0xcc5860, 0x6a6274, 0xc4b6b4, 0x1e1822, 0x564654),
    intArrayOf(0x2f6cc0, 0x66a8e4, 0xcfeaf4, 0x7d9cc0, 0x52748c, 0x3a6250, 0x565258, 0xaca4a8, 0x8b8494, 0xe4d8d0, 0x605a72, 0x96343e, 0xda6260, 0x767080, 0xd2c6c0, 0x221c26, 0x5c4c58),
    intArrayOf(0x33285a, 0xa4567a, 0xffb26b, 0x8a5a86, 0x5d3f6c, 0x3d2b52, 0x32223f, 0x8a5870, 0x54395c, 0xb0708a, 0x34233f, 0x6e2440, 0xb4475a, 0x3f2c4a, 0xa56a80, 0x160e1c, 0x4a2c44),
    intArrayOf(0x141c4a, 0x2f4486, 0x8c86b8, 0x4a548c, 0x323a6c, 0x222850, 0x1d1f3c, 0x55598c, 0x343660, 0x7277ac, 0x201f3e, 0x4a2148, 0x7c3c68, 0x26274a, 0x63679c, 0x0b0a16, 0x272845),
    intArrayOf(0x070a1c, 0x121a3e, 0x2e3c70, 0x202a54, 0x171d40, 0x10142e, 0x121328, 0x3c426c, 0x232644, 0x565c90, 0x151630, 0x38183a, 0x5e2a52, 0x191b34, 0x474d7c, 0x05050c, 0x181a2e),
    intArrayOf(0x12061c, 0x3a0f34, 0x93283c, 0x3f1838, 0x2a0f2a, 0x1c0a20, 0x180a1c, 0x5e2a46, 0x2c1630, 0x7a3a54, 0x1a0c1e, 0x4a0f24, 0x7e1e34, 0x1f1028, 0x63304a, 0x070308, 0x221024),
    intArrayOf(0x101442, 0x34366e, 0x8a5c80, 0x40406e, 0x2c2c56, 0x1f1f40, 0x1b1a32, 0x56486e, 0x32304e, 0x6c6490, 0x1e1c34, 0x421c3e, 0x70345a, 0x24223e, 0x5c5480, 0x09070f, 0x22203a),
    AMANHECER,
)

internal fun paleta(k: Float): IntArray {
    var i = 0
    while (i < HORAS.size - 2 && k > QUANDO[i + 1]) i++
    val f = clamp((k - QUANDO[i]) / (QUANDO[i + 1] - QUANDO[i]))
    return IntArray(17) { mistura(HORAS[i][it], HORAS[i + 1][it], f) }
}

/** Um cenário de 195 por 150 pontos. Quem anima preenche o momento e chama [pintar]. */
internal abstract class Cena : Tela(LARGURA, ALTURA) {
    /** Ponto da música, de 0 a 1. */
    var p = .3f

    /** Segundos de animação corridos. */
    var t = 0f

    /** Força do grave, de 0 a 1. */
    var batida = 0f
    var tocando = false

    /** Segundos tocados e duração da música, para os roteiros dos bichos. */
    var segundo = 0f
    var duracao = 0f

    val q: Int get() = (t * 10f).toInt()

    abstract fun pintar()

    private var blocosProntos: IntArray? = null

    /** Parede de blocos grandes e calmos. Desenhada uma vez e copiada a cada quadro. */
    protected fun blocos(y0: Int, y1: Int, base: Int, larg: Int = 24, alt: Int = 11) {
        val prontos = blocosProntos ?: IntArray((y1 - y0) * w).also { novo ->
            for (y in y0 until y1) {
                val l = (y - y0) / alt
                val yy = (y - y0) % alt
                for (x in 0 until w) {
                    val bx = (x + (l % 2) * (larg shr 1)) % larg
                    val n = ((x + (l % 2) * (larg shr 1)) / larg) * 5 + l * 11
                    var k = if (acaso(n) < .32f) tom(base, .86f) else base
                    if (yy == 0 || bx == 0) {
                        k = tom(base, .62f)
                    } else if (yy == 1 || bx == 1) {
                        k = tom(base, 1.2f)
                    } else if (acaso(x * 7 + y * 13) < .02f) {
                        k = tom(base, .74f)
                    }
                    novo[(y - y0) * w + x] = k or OPACO
                }
            }
            blocosProntos = novo
        }
        prontos.copyInto(d, y0 * w)
    }

    protected fun noiteDe() = suave(.42f, .58f, p) * (1 - suave(.9f, .99f, p))
    protected fun augeDe() = suave(.72f, .8f, p) * (1 - suave(.87f, .93f, p))

    /** Chama em três tons que dança. */
    protected fun chama(x: Number, y: Number, alt: Int, s: Int) {
        val fx = x.toFloat()
        val fy = y.toFloat()
        val o = if ((q + s) % 9 < 3) 1 else 0
        for (j in 0 until alt) {
            val k = j / max(1f, alt - 1f)
            val m = if (k < .35f) 2 else if (k < .75f) 1 else 0
            val dx = if (j >= alt - 2) o else 0
            ret(fx - m + dx, fy - j, m * 2 + 1, 1, BRASA)
            if (m > 0 && j < alt - 2) ret(fx - m + 1 + dx, fy - j, m * 2 - 1, 1, OURO)
        }
        px(fx, fy - 1, CLARO)
        px(fx, fy - 2, CLARO)
    }

    protected fun onda(v: Float) = abs(sin(v))

    companion object {
        const val LARGURA = 195
        const val ALTURA = 150
    }
}
