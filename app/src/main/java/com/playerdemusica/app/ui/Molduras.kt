package com.playerdemusica.app.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.playerdemusica.app.data.Track
import com.playerdemusica.app.ui.pixel.capaEmPixel
import com.playerdemusica.app.ui.pixel.iconeEmPixel

/* As molduras do visual em pixel, usadas em todas as telas. */

/** A moldura padrão: preto por dentro e o filete dourado por fora. */
internal fun Modifier.molduraDeOuro(fundo: Color = Grimorio.Campo): Modifier = this
    .border(1.dp, Grimorio.Ouro)
    .padding(1.dp)
    .border(2.dp, Color.Black)
    .padding(2.dp)
    .background(fundo)

/** Marca da linha que está tocando: luz dourada e uma barra na esquerda. */
internal fun Modifier.marcaDoQueToca(toca: Boolean): Modifier = if (!toca) {
    this
} else {
    drawBehind {
        drawRect(
            Brush.horizontalGradient(
                0f to Grimorio.Ouro.copy(alpha = .14f), .75f to Color.Transparent,
                endX = size.width,
            ),
        )
        drawRect(Grimorio.OuroClaro, Offset(0f, 10.dp.toPx()), Size(4.dp.toPx(), size.height - 20.dp.toPx()))
    }
}

/** A capa do álbum; sem arte, uma gravura em pixel. */
@Composable
internal fun CapaPixel(track: Track?, tamanhoPx: Int, modifier: Modifier) {
    val arte by rememberArtwork(track?.art, tamanhoPx)
    val achada = arte
    if (achada != null) {
        val imagem = remember(achada) { achada.asImageBitmap() }
        Image(imagem, contentDescription = null, modifier = modifier, contentScale = ContentScale.Crop)
    } else {
        Image(
            capaEmPixel(track?.albumId.hashCode()), contentDescription = null, modifier = modifier,
            contentScale = ContentScale.Crop, filterQuality = FilterQuality.None,
        )
    }
}

@Composable
internal fun CapaEmoldurada(track: Track?, lado: Dp, modifier: Modifier = Modifier) {
    Box(modifier.size(lado).molduraDeOuro(Color.Black)) {
        CapaPixel(track, if (lado > 80.dp) 360 else 128, Modifier.fillMaxSize())
    }
}

/** Ícone em pixel pelo nome: "busca", "ajustes", "acaso" ou "voltar". */
@Composable
internal fun IconeDoApp(nome: String, descricao: String?, lado: Dp = 28.dp) {
    Image(iconeEmPixel(nome), descricao, Modifier.size(lado), filterQuality = FilterQuality.None)
}
