package com.playerdemusica.app.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import com.playerdemusica.app.R
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

/** Cores do app: a noite, o osso e o ouro. Os nomes vêm do tempo do grimório. */
internal object Grimorio {
    val Fundo = Color(0xFF0C0A10)
    val Noite = Color(0xFF121015)
    val Painel = Color(0xFF17141D)
    val Campo = Color(0xFF1D1A24)
    /** Texto principal. */
    val Tinta = Color(0xFFEAE0C8)
    val TintaFraca = Color(0xFF968D9C)
    /** Só para preencher; como letra, use [OuroClaro]. */
    val Rubrica = Color(0xFF7D1C24)
    val Ouro = Color(0xFFC9A45C)
    val OuroClaro = Color(0xFFF4D993)
    val Osso = Color(0xFFEAE0C8)
    val Cinza = Color(0xFF968D9C)
    val Sangue = Color(0xFF8F1F22)
}

private fun variavel(recurso: Int, peso: Int) = Font(
    recurso,
    FontWeight(peso),
    variationSettings = FontVariation.Settings(FontVariation.weight(peso)),
)

/** Cinzel nos títulos e EB Garamond no texto (ambas OFL, licenças em docs/mockups/fontes). */
internal val Titulo = FontFamily(variavel(R.font.cinzel, 600), variavel(R.font.cinzel, 700))
internal val Texto = FontFamily(
    variavel(R.font.eb_garamond, 400),
    variavel(R.font.eb_garamond, 600),
    variavel(R.font.eb_garamond, 700),
    Font(
        R.font.eb_garamond,
        FontWeight.Normal,
        FontStyle.Italic,
        variationSettings = FontVariation.Settings(FontVariation.weight(400)),
    ),
)

/** Folha envelhecida: manchas, fibras e bordas queimadas. A lombada fica à esquerda. */
internal fun pergaminho(seed: Int = 41, base: Int = 0xFFD9C295.toInt()): ImageBitmap {
    val w = 356
    val h = 660
    val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val random = Random(seed)
    val paint = Paint()
    canvas.drawColor(base)
    repeat(60) {
        val x = random.nextFloat() * w
        val y = random.nextFloat() * h
        val raio = 10f + random.nextFloat() * 70f
        val alfa = (8 + random.nextInt(26)) shl 24
        paint.shader = RadialGradient(x, y, raio, alfa or 0x785023, 0x00785023, Shader.TileMode.CLAMP)
        canvas.drawCircle(x, y, raio, paint)
    }
    paint.shader = null
    repeat(w * h / 14) {
        paint.color = if (random.nextBoolean()) 0x213C230A else 0x1FFFF0C8
        val x = random.nextFloat() * w
        val y = random.nextFloat() * h
        canvas.drawRect(x, y, x + 1f + random.nextFloat() * 1.4f, y + 1f, paint)
    }
    // Bordas queimadas: um halo marrom e, por cima, o carvão irregular.
    fun borda(comprimento: Int, desenhar: (Float, Float) -> Unit) {
        var d = 6f
        var i = 0
        while (i < comprimento) {
            d = (d + (random.nextFloat() - 0.5f) * 5f).coerceIn(2f, 13f)
            desenhar(i.toFloat(), d)
            i += 3
        }
    }
    paint.color = 0x734A280E
    borda(w) { i, d -> canvas.drawRect(i, 0f, i + 3, d + 5, paint) }
    borda(w) { i, d -> canvas.drawRect(i, h - d - 5, i + 3, h.toFloat(), paint) }
    borda(h) { i, d -> canvas.drawRect(w - d - 5, i, w.toFloat(), i + 3, paint) }
    paint.color = 0xFF1D0F07.toInt()
    borda(w) { i, d -> canvas.drawRect(i, 0f, i + 3, d * 0.55f, paint) }
    borda(w) { i, d -> canvas.drawRect(i, h - d * 0.55f, i + 3, h.toFloat(), paint) }
    borda(h) { i, d -> canvas.drawRect(w - d * 0.55f, i, w.toFloat(), i + 3, paint) }
    paint.color = -0x1000000
    paint.shader = LinearGradient(0f, 0f, 34f, 0f, 0x99281405.toInt(), 0x00281405, Shader.TileMode.CLAMP)
    canvas.drawRect(0f, 0f, 34f, h.toFloat(), paint)
    return bitmap.asImageBitmap()
}

/** Desenha um mapa de caracteres como pixels; caracteres fora da paleta ficam vazios. */
internal fun pixels(linhas: List<String>, paleta: Map<Char, Int>): ImageBitmap {
    val largura = linhas.maxOf { it.length }
    val bitmap = Bitmap.createBitmap(largura, linhas.size, Bitmap.Config.ARGB_8888)
    linhas.forEachIndexed { y, linha ->
        linha.forEachIndexed { x, c -> paleta[c]?.let { bitmap.setPixel(x, y, it) } }
    }
    return bitmap.asImageBitmap()
}

/** Imagem em pixel ampliada sem borrar. */
@Composable
internal fun Pixel(imagem: ImageBitmap, modifier: Modifier) {
    Canvas(modifier) {
        drawImage(
            imagem,
            dstSize = IntSize(size.width.toInt(), size.height.toInt()),
            filterQuality = FilterQuality.None,
        )
    }
}

private fun argb(hex: Long) = hex.toInt()

private val PALETA = mapOf(
    'W' to argb(0xFFF3E6C4), 'K' to argb(0xFF2A190E), 'G' to argb(0xFFD9B45C), 'R' to argb(0xFFB32A26),
    'P' to argb(0xFFE4D0A0), 'Y' to argb(0xFFF0C96A), 'B' to argb(0xFF3A5A9A),
)

internal val ICONE_CORACAO = listOf(
    "..............", "..RRR....RRR..", ".RPRRR..RRRRR.", ".RPRRRRRRRRRR.", ".RRRRRRRRRRRR.",
    "..RRRRRRRRRR..", "...RRRRRRRR...", "....RRRRRR....", ".....RRRR.....", "......RR......",
)
internal val ICONE_CHAMA = listOf(
    "......R.......", ".....RR.......", ".....RRR..R...", "..R.RRRRR.R...", "..RRRYRRRRR...", ".RRRYYRRYRRR..",
    ".RRYYYYYYYRR..", ".RRYWWYWWYRR..", "..RYWWWWWYR...", "...RYWWWYR....", "....YYYYY.....",
)
internal val ICONE_AMPULHETA = listOf(
    "...YYYYYYYY...", "....WYYYYW....", "....WYYYYW....", ".....WYYW.....", "......WW......", "......YW......",
    ".....W.YW.....", "....W..Y.W....", "....W.YY.W....", "....WYYYYW....", "...YYYYYYYY...",
)
internal val ICONE_PERGAMINHO = listOf(
    "..PPPPPPPPP...", ".PKPPPPPPPPP..", ".PK.PPPPPPPP..", "....PKKKKKPP..", "....PPPPPPPP..", "....PKKKKPPP..",
    "....PPPPPPPP..", "....PKKKKKPP..", "....PPPPPPPPK.", "...PPPPPPPPPK.", "....KKKKKKKK..",
)

internal fun icone(linhas: List<String>): ImageBitmap = pixels(linhas, PALETA)

private val BARDO = listOf(
    "......KKKK......", ".....KCCCCK.....", "....KCCCCCCK....", "...KCCKKKKCCK...", "...KCKSSSSKCK...",
    "...KCSESSESCK...", "...KCSSSSSSCK...", "...KCCSMMSCCK...", "....KCCSSCCK....", "...KCCCCCCCCCK..",
    "..KCCCGCCGCCCK..", ".KCCCCCGGCCCCCK.", ".KCCCCCGGCCCCCK.", "KCCCCCCCCCCCCCCK",
)
private val TRAJES = listOf(
    Triple(0xFF5A1F55, 0xFFE8C39A, 0xFF2A190E),
    Triple(0xFF8B93A0, 0xFF1A1216, 0xFFF0C96A),
    Triple(0xFFE2D8C0, 0xFFE2D8C0, 0xFF1A1216),
    Triple(0xFF1F4F45, 0xFFD9A77C, 0xFF2A190E),
    Triple(0xFF8F1F22, 0xFFE8C39A, 0xFF2A190E),
)
private val FUNDOS = listOf(0xFF2A1C33, 0xFF1C2433, 0xFF171A14, 0xFF26180F, 0xFF2B1114)

/** Retrato de um bardo encapuzado; a variante escolhe o traje. */
internal fun retrato(variante: Int): ImageBitmap {
    val v = variante.mod(TRAJES.size)
    val (capa, pele, olho) = TRAJES[v]
    val paleta = mapOf(
        'K' to argb(0xFF0D0A0C), 'C' to argb(capa), 'S' to argb(pele), 'E' to argb(olho),
        'M' to argb(0xFF8A3B30), 'G' to argb(0xFFF0C96A),
    )
    val bitmap = Bitmap.createBitmap(18, 22, Bitmap.Config.ARGB_8888)
    bitmap.eraseColor(argb(FUNDOS[v]))
    BARDO.forEachIndexed { y, linha ->
        linha.forEachIndexed { x, c -> paleta[c]?.let { bitmap.setPixel(x + 1, y + 6, it) } }
    }
    return bitmap.asImageBitmap()
}

/** Vitral usado quando a música não tem capa. */
internal fun vitral(semente: Int): ImageBitmap {
    val w = 22
    val h = 31
    val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val cores = listOf(
        listOf(0xFF8F1F22, 0xFFC4572E, 0xFFF0C96A),
        listOf(0xFF1F4F45, 0xFF3F8468, 0xFFD9D08A),
        listOf(0xFF243561, 0xFF4A6FB0, 0xFFBFD3E8),
        listOf(0xFF4A2550, 0xFF8A3F76, 0xFFE8A0B0),
        listOf(0xFF7D1C18, 0xFF243561, 0xFFD9B45C),
    )[semente.mod(5)]
    val random = Random(semente)
    for (y in 0 until h) {
        for (x in 0 until w) {
            val cor = if (x % 7 == 3 || y % 8 == 5) 0xFF0D0A0C else cores[(x / 3 + y / 4 + random.nextInt(2)) % 3]
            bitmap.setPixel(x, y, argb(cor))
        }
    }
    return bitmap.asImageBitmap()
}

/** Sol eclipsado da capa de couro. */
internal fun eclipse(): ImageBitmap {
    val bitmap = Bitmap.createBitmap(48, 48, Bitmap.Config.ARGB_8888)
    for (y in 0 until 48) {
        for (x in 0 until 48) {
            val d = hypot(x - 23.5f, y - 23.5f)
            val raio = 18f + 5f * abs(sin(atan2(y - 23.5f, x - 23.5f) * 6f))
            val cor = when {
                d < 13f -> 0xFF0B0705
                d < 15f -> 0xFFFFE6AE
                d < raio && (x + y) % 2 == 0 -> 0xFFD9602F
                else -> null
            }
            if (cor != null) bitmap.setPixel(x, y, argb(cor))
        }
    }
    return bitmap.asImageBitmap()
}

@Composable
internal fun rememberIcone(linhas: List<String>): ImageBitmap = remember(linhas) { icone(linhas) }
