package com.playerdemusica.app.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.playerdemusica.app.data.Track

private val TituloPagina = TextStyle(fontFamily = Titulo, fontWeight = FontWeight.Bold, fontSize = 23.sp, color = Grimorio.Rubrica)
internal val Nome = TextStyle(fontFamily = Texto, fontWeight = FontWeight.Bold, fontSize = 19.sp, color = Grimorio.Tinta)
internal val Sub = TextStyle(fontFamily = Texto, fontStyle = FontStyle.Italic, fontSize = 15.sp, color = Grimorio.TintaFraca)
private val Pequeno = TextStyle(fontFamily = Titulo, fontSize = 12.sp, color = Grimorio.Rubrica)

/** Janela em ogiva. */
internal val Ogiva = GenericShape { size, _ ->
    val w = size.width
    val h = size.height
    moveTo(0f, h)
    lineTo(0f, h * 0.38f)
    quadraticTo(0f, h * 0.08f, w / 2f, 0f)
    quadraticTo(w, h * 0.08f, w, h * 0.38f)
    lineTo(w, h)
    close()
}

private fun romano(numero: Int): String {
    var resto = numero
    val saida = StringBuilder()
    listOf(1000 to "M", 900 to "CM", 500 to "D", 400 to "CD", 100 to "C", 90 to "XC", 50 to "L", 40 to "XL", 10 to "X", 9 to "IX", 5 to "V", 4 to "IV", 1 to "I")
        .forEach { (valor, letra) ->
            while (resto >= valor) {
                saida.append(letra)
                resto -= valor
            }
        }
    return saida.toString()
}

private fun duracao(ms: Long): String {
    val total = ms / 1000
    return "%d:%02d".format(total / 60, total % 60)
}

/** Capa da música numa ogiva; sem capa, um vitral. */
@Composable
internal fun CapaGotica(faixa: Track, largura: Dp, altura: Dp, pixelsDaCapa: Int) {
    val arte by rememberArtwork(faixa.art, sizePx = pixelsDaCapa)
    Box(Modifier.size(largura, altura).clip(Ogiva).border(1.5.dp, Grimorio.Ouro, Ogiva)) {
        val bitmap = arte
        if (bitmap != null) {
            Image(bitmap.asImageBitmap(), contentDescription = null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        } else {
            val vidro = remember(faixa.albumId) { vitral(faixa.albumId.toInt()) }
            Pixel(vidro, Modifier.fillMaxSize())
        }
    }
}

/** Selo de cera na música que está tocando. */
@Composable
private fun SeloDeCera() {
    val suave = !LocalMotionReduced.current
    val escala = remember { Animatable(if (suave) 1.9f else 1f) }
    LaunchedEffect(Unit) { escala.animateTo(1f, Motion3.bouncy()) }
    Canvas(
        Modifier
            .size(34.dp)
            .graphicsLayer {
                scaleX = escala.value
                scaleY = escala.value
            },
    ) {
        drawCircle(
            Brush.radialGradient(
                listOf(Color(0xFFC4342C), Color(0xFF7D1410), Color(0xFF4A0A08)),
                center = Offset(size.width * 0.38f, size.height * 0.32f),
                radius = size.width * 0.75f,
            ),
        )
        drawCircle(Color(0xFF5A0E0B), size.width * 0.3f, style = androidx.compose.ui.graphics.drawscope.Stroke(2.dp.toPx()))
        drawCircle(Color(0xFF3A0705), size.width * 0.13f)
    }
}

@Composable
private fun LinhaMusica(item: Item.Musica, capitulo: Capitulo, altura: Dp) {
    val playback = LocalPlayback.current
    val tocando = LocalNowPlaying.current?.trackId == item.faixa.id
    var menu by remember { mutableStateOf(false) }
    Row(
        Modifier
            .fillMaxWidth()
            .height(altura)
            // A música que toca ganha um banho de tinta; todas, uma linha pontilhada depois da capa.
            .drawBehind {
                if (tocando) {
                    drawRect(Brush.horizontalGradient(listOf(Color.Transparent, Grimorio.Rubrica.copy(alpha = 0.13f), Color.Transparent)))
                }
                drawLine(
                    Grimorio.Tinta.copy(alpha = 0.32f),
                    Offset(94.dp.toPx(), size.height),
                    Offset(size.width, size.height),
                    strokeWidth = 1.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(2.dp.toPx(), 3.dp.toPx())),
                )
            }
            .pressable(
                { playback.play(capitulo.faixas, item.posicao) },
                label = "Tocar ${item.faixa.title}",
                pressedScale = 0.98f,
                onLongClick = { menu = true },
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(42.dp), contentAlignment = Alignment.Center) {
            val letra = item.capitular
            if (letra != null) {
                Box(
                    Modifier
                        .size(32.dp, 38.dp)
                        .background(Grimorio.Rubrica)
                        .border(2.dp, Color(0xFFB08A3A))
                        .padding(3.dp)
                        .border(1.dp, Color(0xFFD9B45C)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(letra.toString(), style = TituloPagina.copy(fontSize = 21.sp, color = Grimorio.OuroClaro))
                }
            } else {
                // Números longos encolhem em vez de serem cortados.
                BasicText(
                    romano(item.posicao + 1),
                    Modifier.fillMaxWidth(),
                    style = Pequeno.copy(color = Grimorio.TintaFraca, textAlign = TextAlign.End),
                    maxLines = 1,
                    autoSize = TextAutoSize.StepBased(minFontSize = 5.sp, maxFontSize = 11.sp, stepSize = 0.5.sp),
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        CapaGotica(item.faixa, 36.dp, 50.dp, 128)
        Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
            Text(
                item.faixa.title,
                style = if (tocando) Nome.copy(color = Grimorio.Rubrica) else Nome,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(item.faixa.artist ?: "Artista desconhecido", style = Sub, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Box {
            if (tocando) SeloDeCera() else Text(duracao(item.faixa.durationMs), style = Sub.copy(fontSize = 13.sp))
            TrackMenu(item.faixa, capitulo.playlistId, menu) { menu = false }
        }
    }
}

@Composable
private fun CelulaAlbum(item: Item.Album, altura: Dp, onAbrir: () -> Unit, modifier: Modifier) {
    Column(
        modifier.height(altura).pressable(onAbrir, label = "Abrir ${item.nome}"),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        CapaGotica(item.faixa, 92.dp, 128.dp, 360)
        Text(
            item.nome,
            Modifier.padding(top = 6.dp),
            style = Pequeno.copy(color = Grimorio.Tinta, fontSize = 13.sp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Bardos num medalhão, alternando os lados como num bestiário. */
@Composable
private fun LinhaArtista(item: Item.Artista, indice: Int, altura: Dp, onAbrir: () -> Unit) {
    val espelhada = indice % 2 == 1
    val alinhamento = if (espelhada) TextAlign.End else TextAlign.Start
    val medalhao: @Composable () -> Unit = {
        val imagem = remember(item.traje) { retrato(item.traje) }
        Box(
            Modifier
                .size(68.dp, 80.dp)
                .clip(CircleShape)
                .background(Brush.linearGradient(listOf(Grimorio.OuroClaro, Color(0xFF8A6A2A), Color(0xFFE2C374))))
                .padding(3.dp)
                .clip(CircleShape),
        ) {
            Pixel(imagem, Modifier.fillMaxSize())
        }
    }
    Row(
        Modifier.fillMaxWidth().height(altura).pressable(onAbrir, label = "Abrir ${item.nome}", pressedScale = 0.98f),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (!espelhada) medalhao()
        Column(Modifier.weight(1f)) {
            Text(
                item.nome,
                Modifier.fillMaxWidth(),
                style = TituloPagina.copy(fontSize = 18.sp, color = Grimorio.Tinta),
                textAlign = alinhamento,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Box(
                Modifier
                    .padding(vertical = 4.dp)
                    .fillMaxWidth()
                    .height(2.dp)
                    .background(
                        Brush.horizontalGradient(
                            if (espelhada) listOf(Color.Transparent, Grimorio.Rubrica) else listOf(Grimorio.Rubrica, Color.Transparent),
                        ),
                    ),
            )
            val albuns = if (item.albuns == 1) "1 álbum" else "${item.albuns} álbuns"
            val musicas = if (item.musicas == 1) "1 canção" else "${item.musicas} canções"
            Text("$musicas · $albuns", Modifier.fillMaxWidth(), style = Sub, textAlign = alinhamento, maxLines = 1)
        }
        if (espelhada) medalhao()
    }
}

/** Cada lista é um estandarte com as três primeiras músicas. */
@Composable
private fun Estandarte(item: Item.Lista, altura: Dp, onAbrir: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(altura - 8.dp)
            .pressable(onAbrir, label = "Abrir ${item.nome}", pressedScale = 0.98f)
            .background(Grimorio.Tinta.copy(alpha = 0.05f))
            .border(1.dp, Grimorio.Tinta.copy(alpha = 0.35f)),
    ) {
        Box(
            Modifier.padding(start = 10.dp).width(54.dp).fillMaxHeight().padding(bottom = 6.dp).clip(FormaBandeira).background(item.cor),
            contentAlignment = Alignment.TopCenter,
        ) {
            val desenho = rememberIcone(item.icone)
            Pixel(desenho, Modifier.padding(top = 22.dp).size(32.dp, 26.dp))
        }
        Column(Modifier.weight(1f).padding(start = 12.dp, top = 8.dp, end = 8.dp)) {
            Text(
                item.nome,
                style = TituloPagina.copy(fontSize = 18.sp, color = Grimorio.Tinta),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(if (item.faixas.size == 1) "1 canção" else "${item.faixas.size} canções", style = Pequeno)
            item.faixas.take(3).forEach { Text(it.title, style = Sub, maxLines = 1, overflow = TextOverflow.Ellipsis) }
        }
    }
}

private val FormaBandeira = GenericShape { size, _ ->
    moveTo(0f, 0f)
    lineTo(size.width, 0f)
    lineTo(size.width, size.height)
    lineTo(size.width / 2f, size.height - size.width * 0.3f)
    lineTo(0f, size.height)
    close()
}

/** Pastas: simples de propósito. */
@Composable
private fun LinhaPasta(item: Item.Pasta, altura: Dp, onAbrir: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().height(altura).pressable(onAbrir, label = "Abrir ${item.nome}", pressedScale = 0.98f),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Canvas(Modifier.size(48.dp, 38.dp)) {
            val aba = size.height * 0.28f
            drawRect(Color(0xFFA9802F), Offset(0f, aba * 0.3f), androidx.compose.ui.geometry.Size(size.width * 0.45f, aba))
            drawRect(Color(0xFFD9AE55), Offset(0f, aba), androidx.compose.ui.geometry.Size(size.width, size.height - aba))
            drawRect(
                Grimorio.Tinta,
                Offset(0f, aba),
                androidx.compose.ui.geometry.Size(size.width, size.height - aba),
                style = androidx.compose.ui.graphics.drawscope.Stroke(1.5.dp.toPx()),
            )
        }
        Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
            Text(item.nome, style = Nome, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(item.detalhe, style = Sub.copy(fontStyle = FontStyle.Normal), maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        Text("›", style = Nome.copy(fontSize = 30.sp, color = Grimorio.Rubrica))
    }
}

@Composable
private fun Ferramenta(icone: List<String>, descricao: String, onClick: () -> Unit) {
    Box(Modifier.size(44.dp).pressable(onClick, label = descricao), contentAlignment = Alignment.Center) {
        IconePixel(icone, Grimorio.Tinta, Modifier.size(22.dp))
    }
}

@Composable
private fun Elo(texto: String, onClick: () -> Unit) {
    Box(Modifier.height(40.dp).pressable(onClick, label = texto).padding(horizontal = 8.dp), contentAlignment = Alignment.Center) {
        Text(texto, style = Pequeno)
    }
}

/** Letras na margem: tocar ou arrastar o dedo escolhe, soltar folheia até lá. */
@Composable
private fun Indice(letras: List<Pair<Char, Int>>, onPular: (Int) -> Unit, modifier: Modifier) {
    val pular by rememberUpdatedState(onPular)
    Column(
        modifier.width(24.dp).pointerInput(letras) {
            awaitEachGesture {
                val toque = awaitFirstDown()
                toque.consume()
                var posicao = toque.position.y
                while (true) {
                    val mudanca = awaitPointerEvent().changes.firstOrNull { it.id == toque.id } ?: break
                    mudanca.consume()
                    posicao = mudanca.position.y
                    if (!mudanca.pressed) break
                }
                val i = (posicao / size.height * letras.size).toInt().coerceIn(0, letras.lastIndex)
                pular(letras[i].second)
            }
        },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        letras.forEach { (letra, _) ->
            Box(Modifier.weight(1f, fill = false).height(18.dp), contentAlignment = Alignment.Center) {
                Text(letra.toString(), style = Pequeno.copy(fontSize = 10.sp))
            }
        }
    }
}

@Composable
internal fun PaginaDoLivro(
    pagina: Pagina,
    capitulo: Capitulo,
    medidas: Medidas,
    ordem: Ordem,
    generos: Boolean,
    onOrdem: () -> Unit,
    onGeneros: () -> Unit,
    onAbrir: (String) -> Unit,
    onVoltar: () -> Unit,
    onPular: (Int) -> Unit,
    onSearch: () -> Unit,
    onSettings: () -> Unit,
    onManageLists: () -> Unit,
) {
    val playback = LocalPlayback.current
    val fita = Fita.entries[pagina.fita]
    val raiz = pagina.aberto == null
    val temIndice = raiz && fita == Fita.Cancoes && capitulo.letras.size > 1
    val itens = capitulo.pagina(pagina.numero)

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().padding(start = 16.dp, end = 14.dp, top = 50.dp, bottom = 14.dp)) {
            Row(Modifier.fillMaxWidth().height(44.dp), verticalAlignment = Alignment.CenterVertically) {
                if (raiz) Ferramenta(PIXEL_LUPA, "Buscar", onSearch) else Ferramenta(PIXEL_VOLTAR, "Voltar", onVoltar)
                Text(
                    capitulo.titulo,
                    Modifier.weight(1f),
                    style = TituloPagina,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Ferramenta(PIXEL_ENGRENAGEM, "Ajustes", onSettings)
            }
            Filete()
            Row(
                Modifier.fillMaxWidth().height(40.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                when {
                    !raiz || fita == Fita.Cancoes -> {
                        if (raiz) Acao(ordem.rotulo, onOrdem) else Acao("tocar tudo") { playback.play(capitulo.faixas, 0) }
                        Acao("ao acaso") { playback.shuffle(capitulo.faixas) }
                    }
                    fita == Fita.Pastas -> Acao(if (generos) "ver pastas" else "ver gêneros", onGeneros)
                }
            }
            if (capitulo.itens.isEmpty()) {
                Text(
                    "Nada escrito aqui ainda.",
                    Modifier.fillMaxWidth().padding(top = 40.dp),
                    style = Sub.copy(fontSize = 17.sp),
                    textAlign = TextAlign.Center,
                )
                if (fita == Fita.Cancoes) {
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Elo("Conferir filtros nos ajustes", onSettings)
                    }
                }
            }
            Column(Modifier.weight(1f).fillMaxWidth().padding(end = if (temIndice) 18.dp else 0.dp)) {
                if (fita == Fita.Albuns && raiz) {
                    itens.filterIsInstance<Item.Album>().chunked(2).forEach { linha ->
                        Row(Modifier.fillMaxWidth()) {
                            linha.forEach { album ->
                                CelulaAlbum(album, medidas.album, { onAbrir(album.chave) }, Modifier.weight(1f))
                            }
                            if (linha.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                } else {
                    itens.forEachIndexed { i, item ->
                        when (item) {
                            is Item.Musica -> LinhaMusica(item, capitulo, medidas.musica)
                            is Item.Artista -> LinhaArtista(item, i, medidas.artista) { onAbrir(item.chave) }
                            is Item.Lista -> {
                                Estandarte(item, medidas.lista) { onAbrir(item.chave) }
                                Spacer(Modifier.height(8.dp))
                            }
                            is Item.Pasta -> LinhaPasta(item, medidas.pasta) { onAbrir(item.chave) }
                            is Item.GerenciarListas -> Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                Elo("＋ Criar, importar ou apagar listas", onManageLists)
                            }
                            is Item.Album -> Unit
                        }
                    }
                }
            }
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val floreio = Sub.copy(fontStyle = FontStyle.Normal)
                Text("❧", Modifier.graphicsLayer { scaleX = -1f }, style = floreio)
                Text(romano(pagina.numero + 1), Modifier.padding(horizontal = 10.dp), style = Pequeno.copy(color = Grimorio.TintaFraca))
                Text("❧", style = floreio)
            }
        }
        if (temIndice) {
            Indice(
                capitulo.letras,
                onPular,
                Modifier.align(Alignment.CenterEnd).padding(top = 150.dp, bottom = 40.dp, end = 8.dp),
            )
        }
    }
}
