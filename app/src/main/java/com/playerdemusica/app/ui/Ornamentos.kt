package com.playerdemusica.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Ícones em pixel e enfeites do livro, como na amostra docs/mockups/refino.html.

internal val PIXEL_LUPA = listOf(
    "...XXXX....", "..X....X...", ".X......X..", ".X......X..", ".X......X..",
    "..X....X...", "...XXXXXX..", ".......XXX.", "........XXX", ".........XX",
)
internal val PIXEL_ENGRENAGEM = listOf(
    "....XXX....", ".XX.XXX.XX.", ".XXXXXXXXX.", "..XX...XX..", "XXX.....XXX", "XXX.....XXX",
    "XXX.....XXX", "..XX...XX..", ".XXXXXXXXX.", ".XX.XXX.XX.", "....XXX....",
)
internal val PIXEL_VOLTAR = listOf(
    ".....X.....", "....XX.....", "...XXX.....", "..XXXXXXXXX", ".XXXXXXXXXX",
    "..XXXXXXXXX", "...XXX.....", "....XX.....", ".....X.....",
)
internal val PIXEL_BAIXO = listOf(
    "XX.......XX", "XXX.....XXX", ".XXX...XXX.", "..XXX.XXX..", "...XXXXX...", "....XXX....", ".....X.....",
)
internal val PIXEL_EQUALIZADOR = listOf(
    ".XX....XX..", ".XX....XX..", "XXXX...XX..", "XXXX...XX..", ".XX....XX..",
    ".XX...XXXX.", ".XX...XXXX.", ".XX....XX..", ".XX....XX..",
)
internal val PIXEL_CORACAO = listOf(
    ".XXX...XXX.", "XXXXX.XXXXX", "XXXXXXXXXXX", "XXXXXXXXXXX", ".XXXXXXXXX.",
    "..XXXXXXX..", "...XXXXX...", "....XXX....", ".....X.....",
)
internal val PIXEL_CORACAO_VAZIO = listOf(
    ".XXX...XXX.", "X...X.X...X", "X....X....X", "X.........X", ".X.......X.",
    "..X.....X..", "...X...X...", "....X.X....", ".....X.....",
)
internal val PIXEL_SEGUIR = listOf(
    "X.....XX...", "XXX...XX...", "XXXXX.XX...", "XXXXXXXX...", "XXXXX.XX...", "XXX...XX...", "X.....XX...",
)
internal val PIXEL_FILA = listOf(
    "XXXXXXXXX..", "...........", "XXXXXXXXX..", "...........", "XXXXX...X..", "......XXXXX", "XXXXX...X..",
)
internal val PIXEL_MAIS = listOf(
    "....XXX....", "....XXX....", "....XXX....", "XXXXXXXXXXX", "XXXXXXXXXXX",
    "XXXXXXXXXXX", "....XXX....", "....XXX....", "....XXX....",
)
internal val PIXEL_FECHAR = listOf(
    "XX.....XX", "XXX...XXX", ".XXX.XXX.", "..XXXXX..", "...XXX...", "..XXXXX..", ".XXX.XXX.", "XXX...XXX", "XX.....XX",
)
internal val PIXEL_OLHO = listOf(
    "...XXXXX...", ".XX.....XX.", "X...XXX...X", "X..XXXXX..X", "X...XXX...X", ".XX.....XX.", "...XXXXX...",
)
internal val PIXEL_PENA = listOf(
    "........XXX", "......XXXXX", ".....XXXXX.", "...XXXXXX..", "..XXXXXX...",
    "..XXXXX....", "..XXX......", ".XX........", "X..........",
)

/** Um ícone em pixel da cor pedida, centrado numa grade de 11 pontos. */
@Composable
internal fun IconePixel(linhas: List<String>, cor: Color, modifier: Modifier) {
    val imagem = remember(linhas) { pixels(linhas, mapOf('X' to -1)) }
    Canvas(modifier) {
        val ponto = size.width / 11f
        val largura = (imagem.width * ponto).toInt()
        val altura = (imagem.height * ponto).toInt()
        drawImage(
            imagem,
            dstOffset = IntOffset((size.width.toInt() - largura) / 2, (size.height.toInt() - altura) / 2),
            dstSize = IntSize(largura, altura),
            colorFilter = ColorFilter.tint(cor),
            filterQuality = FilterQuality.None,
        )
    }
}

/** Filete duplo com um losango no meio, para separar o título do que vem abaixo. */
@Composable
internal fun Filete(modifier: Modifier = Modifier) {
    Canvas(modifier.fillMaxWidth().padding(horizontal = 30.dp).height(16.dp)) {
        val meio = size.height / 2
        val vao = 10.dp.toPx()
        val fio = 1.dp.toPx()
        val lado = size.width / 2 - vao
        listOf(0f, size.width / 2 + vao).forEach { x ->
            drawRect(Grimorio.Tinta.copy(alpha = 0.4f), Offset(x, meio - 2.dp.toPx()), Size(lado, fio))
            drawRect(Grimorio.Tinta.copy(alpha = 0.2f), Offset(x, meio + 1.dp.toPx()), Size(lado, fio))
        }
        val losango = 7.dp.toPx()
        val centro = Offset(size.width / 2, meio)
        rotate(45f, centro) {
            drawRect(Grimorio.Ouro, Offset(centro.x - losango / 2 - fio, centro.y - losango / 2 - fio), Size(losango + 2 * fio, losango + 2 * fio))
            drawRect(Grimorio.Rubrica, Offset(centro.x - losango / 2, centro.y - losango / 2), Size(losango, losango))
        }
    }
}

/** Uma ação da página, escrita dentro de uma moldura fina. */
@Composable
internal fun Acao(texto: String, onClick: () -> Unit) {
    Box(
        Modifier.height(40.dp).pressable(onClick, label = texto).padding(horizontal = 5.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier.height(30.dp).border(1.dp, Grimorio.Rubrica.copy(alpha = 0.6f)).padding(horizontal = 14.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                texto.uppercase(),
                style = TextStyle(fontFamily = Titulo, fontSize = 11.sp, letterSpacing = 0.6.sp, color = Grimorio.Rubrica),
                maxLines = 1,
            )
        }
    }
}
