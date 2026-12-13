package com.playerdemusica.app.ui

import com.playerdemusica.app.R
import com.playerdemusica.app.data.SmartList
import com.playerdemusica.app.data.description
import com.playerdemusica.app.data.searchKey
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.BoxScope
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.playerdemusica.app.data.AppSettings
import com.playerdemusica.app.data.Group
import com.playerdemusica.app.data.Library
import com.playerdemusica.app.data.Track
import com.playerdemusica.app.data.countLabel
import com.playerdemusica.app.ui.pixel.Castelo
import com.playerdemusica.app.ui.pixel.Estudo
import com.playerdemusica.app.ui.pixel.Galeria
import com.playerdemusica.app.ui.pixel.Salao
import com.playerdemusica.app.ui.pixel.Tesouro
import com.playerdemusica.app.ui.pixel.bauEmPixel
import com.playerdemusica.app.ui.pixel.capaEmPixel
import com.playerdemusica.app.ui.pixel.iconeEmPixel
import com.playerdemusica.app.ui.pixel.livroEmPixel
import com.playerdemusica.app.ui.pixel.retratoEmPixel
import java.text.Collator
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/* A biblioteca em pixel, conforme a amostra aprovada (docs/mockups/app.html):
   um cenário vivo no alto, cinco abas e a lista embaixo. */

private val Noite = Color(0xFF0C0A10)
private val Osso = Color(0xFFEAE0C8)
private val Cinza = Color(0xFF968D9C)
private val Dourado = Color(0xFFC9A45C)
private val Claro = Color(0xFFF4D993)
private val Fio = Color(0x14FFFFFF)

private enum class Aba(val rotulo: String) {
    Cancoes("Canções"), Albuns("Álbuns"), Artistas("Artistas"), Listas("Listas"), Pastas("Pastas")
}

private val Corpo = TextStyle(fontFamily = Texto, color = Osso)
private val NomeDaLinha = Corpo.copy(fontWeight = FontWeight.SemiBold, fontSize = 19.sp)
private val SubDaLinha = Corpo.copy(fontStyle = FontStyle.Italic, fontSize = 15.sp, color = Cinza)

/** Uma lista pronta para mostrar: as favoritas, as mais tocadas ou uma do usuário. */
private class Colecao(val chave: String, val nome: String, val faixas: List<Track>, val playlistId: Long? = null)

private fun colecoes(library: Library): List<Colecao> = listOf(
    Colecao("fav", "Favoritas", library.favorites),
    Colecao("top", "Mais tocadas", library.mostPlayed),
    Colecao("new", "Recentes", library.recent),
) + library.playlists.map { Colecao("p:${it.id}", it.name, it.tracks, it.id) }

private fun inteligentes(library: Library): List<Colecao> =
    library.smartLists.map { Colecao("s:${it.rule.id}", it.rule.name, it.tracks) }

private fun gruposDe(library: Library, aba: Aba, generos: Boolean): List<Group> = when (aba) {
    Aba.Albuns -> library.albums
    Aba.Artistas -> library.artists
    Aba.Pastas -> if (generos) library.genres else library.folders
    else -> emptyList()
}

/** O que está aberto: um álbum, artista, lista, pasta ou gênero. */
private fun abrirColecao(library: Library, aba: Aba, chave: String, generos: Boolean): Colecao? =
    if (aba == Aba.Listas) {
        (colecoes(library) + inteligentes(library)).find { it.chave == chave }
    } else {
        gruposDe(library, aba, generos).find { it.key == chave }?.let { Colecao(it.key, it.name, it.tracks) }
    }

private fun ordenar(library: Library, ordem: Ordem): List<Track> = when (ordem) {
    Ordem.Titulo -> library.songs
    Ordem.Artista -> {
        val collator = Collator.getInstance()
        library.songs.sortedWith { a, b -> collator.compare(a.artist.orEmpty(), b.artist.orEmpty()) }
    }
    Ordem.Novas -> library.songs.sortedByDescending { it.dateAdded }
}

/**
 * [coberta] avisa que o player ou outra tela está por cima, para o cenário parar.
 * [cenaViva] é falso quando o usuário pede poucas animações.
 */
@Composable
internal fun BibliotecaPixel(
    library: Library,
    bottomInset: Dp,
    coberta: Boolean,
    cenaViva: Boolean,
    onSearch: () -> Unit,
    onSettings: () -> Unit,
    onManageLists: () -> Unit,
) {
    val viewModel = LocalLibrary.current
    val playback = LocalPlayback.current
    val tocandoAgora = LocalNowPlaying.current
    val parado = LocalMotionReduced.current
    val prefs by viewModel.prefs.collectAsStateWithLifecycle()
    val ordem = Ordem.entries.getOrElse(prefs.songOrder) { Ordem.Titulo }
    var indice by rememberSaveable { mutableIntStateOf(0) }
    var aberto by rememberSaveable { mutableStateOf<String?>(null) }
    var generos by rememberSaveable { mutableStateOf(false) }
    var rolou by remember { mutableStateOf(false) }
    // Lista inteligente no editor: 0 é uma nova.
    var editando by rememberSaveable { mutableStateOf<Long?>(null) }
    val aba = Aba.entries[indice]
    val colecao = remember(library, aba, aberto, generos) {
        aberto?.let { abrirColecao(library, aba, it, generos) }
    }
    val musicas = remember(library, ordem) { ordenar(library, ordem) }
    val atual = tocandoAgora?.trackId
    val faixaAtual = atual?.let { library.byId[it] }

    val palcos = remember { HashMap<Aba, Palco>() }
    val palco = palcos.getOrPut(aba) {
        Palco(
            when (aba) {
                Aba.Cancoes -> Castelo()
                Aba.Albuns -> Galeria()
                Aba.Artistas -> Salao()
                Aba.Listas -> Estudo()
                Aba.Pastas -> Tesouro()
            },
        )
    }

    fun fechar() {
        aberto = null
        rolou = false
    }
    BackHandler(enabled = aberto != null && !coberta) { fechar() }

    // Arrastar para cima encolhe o cenário; puxar para baixo, já no topo, devolve.
    val rolagem = remember {
        object : NestedScrollConnection {
            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (consumed.y < -1f) rolou = true else if (available.y > 1f) rolou = false
                return Offset.Zero
            }
        }
    }

    val emEdicao = editando
    if (emEdicao != null) {
        val regra = library.smartLists.find { it.rule.id == emEdicao }?.rule
            ?: SmartList(name = "", maxSize = 50)
        Column(Modifier.fillMaxSize().background(Noite).padding(bottom = bottomInset)) {
            Spacer(Modifier.fillMaxWidth().background(Color.Black).statusBarsPadding())
            EditorDeLista(library, regra) { editando = null }
        }
        return
    }

    if (colecao != null) {
        val inteligente = if (aba == Aba.Listas) library.smartLists.find { "s:${it.rule.id}" == colecao.chave }?.rule else null
        Column(Modifier.fillMaxSize().background(Noite).padding(bottom = bottomInset)) {
            Spacer(Modifier.fillMaxWidth().background(Color.Black).statusBarsPadding())
            CollectionScreen(
                title = colecao.nome,
                subtitle = if (inteligente == null) {
                    countLabel(colecao.faixas.size)
                } else {
                    "${inteligente.description()} · ${countLabel(colecao.faixas.size)}"
                },
                tracks = colecao.faixas,
                bottomPadding = PaddingValues(bottom = 12.dp),
                onBack = ::fechar,
                playlistId = colecao.playlistId,
                round = aba == Aba.Artistas,
                empty = if (inteligente == null) "Nada aqui ainda." else "Nenhuma música se encaixa agora.",
                // As que já vêm prontas não mudam.
                menu = inteligente?.takeIf { it.id > 0 }?.let { regra ->
                    { PlainIconButton(R.drawable.ic_edit, "Mudar a regra") { editando = regra.id } }
                },
            )
        }
        return
    }

    BoxWithConstraints(Modifier.fillMaxSize().background(Noite)) {
        val largura = maxWidth
        val cheia = minOf(largura * (150f / 195f), maxHeight * .42f)
        val encolhida = minOf(largura * (138f / 390f), cheia)
        val desce = when (aba) {
            Aba.Listas -> 100f
            Aba.Pastas -> 128f
            else -> 70f
        }
        val fechada = animateFloatAsState(
            if (rolou) 1f else 0f,
            if (parado) snap() else tween(400),
            label = "cenario",
        )

        Column(Modifier.fillMaxSize().padding(bottom = bottomInset)) {
            Spacer(Modifier.fillMaxWidth().background(Color.Black).statusBarsPadding())
            Box(
                Modifier
                    .fillMaxWidth()
                    .encolhe(cheia, encolhida) { fechada.value }
                    .clipToBounds()
                    .drawWithContent {
                        drawContent()
                        val alto = 34.dp.toPx()
                        drawRect(
                            Brush.verticalGradient(listOf(Color.Transparent, Noite), size.height - alto, size.height),
                            Offset(0f, size.height - alto),
                            Size(size.width, alto),
                        )
                    },
            ) {
                key(aba) {
                    CenaViva(
                        palco,
                        aVista = !coberta,
                        animar = cenaViva && !parado,
                        modifier = Modifier
                            .fillMaxSize()
                            // O desenho fica preso no alto e sobe um pouco quando a janela encolhe.
                            .graphicsLayer {
                                val sobra = (largura.toPx() * 150f / 195f - cheia.toPx()).coerceAtLeast(0f)
                                val rolada = largura.toPx() * desce / 390f
                                translationY = -(sobra + (rolada - sobra) * fechada.value)
                            },
                    )
                }
                Botao("busca", "Buscar", Modifier.align(Alignment.TopStart), onSearch)
                Botao("ajustes", "Ajustes", Modifier.align(Alignment.TopEnd), onSettings)
            }

            Abas(indice, parado) { nova ->
                if (nova != indice || aberto != null) {
                    indice = nova
                    fechar()
                }
            }

            Cabeca(
                titulo = if (aba == Aba.Pastas && generos) "Gêneros" else aba.rotulo,
                sub = when {
                    aba == Aba.Cancoes -> countLabel(musicas.size)
                    aba == Aba.Albuns -> library.albums.size.let { if (it == 1) "1 álbum" else "$it álbuns" }
                    aba == Aba.Artistas -> library.artists.size.let { if (it == 1) "1 artista" else "$it artistas" }
                    aba == Aba.Listas -> library.playlists.size.let { if (it == 1) "1 lista sua" else "$it listas suas" }
                    generos -> "${library.genres.size} · ver pastas ▾"
                    else -> "${library.folders.size} · ver gêneros ▾"
                },
                onSub = when {
                    aba == Aba.Pastas -> {
                        {
                            generos = !generos
                            rolou = false
                        }
                    }
                    else -> null
                },
                onAcaso = { if (musicas.isNotEmpty()) playback.shuffle(musicas) },
            )
            if (aba == Aba.Cancoes) {
                Ordens(ordem) { viewModel.set(AppSettings.Ajuste.SONG_ORDER, it.ordinal) }
            }

            // Trocar de aba ou de lista recomeça a rolagem e a entrada das linhas.
            key(aba, aberto, generos, ordem) {
                val entrando = rememberEntering() && !parado
                val conteudo = Modifier.fillMaxWidth().weight(1f).nestedScroll(rolagem)
                when {
                    aba == Aba.Cancoes -> Musicas(musicas, ordem, atual, entrando, conteudo) { rolou = true }
                    aba == Aba.Albuns -> Albuns(library.albums, atual, entrando, conteudo) { aberto = it; rolou = false }
                    aba == Aba.Artistas -> Grupos(library.artists, entrando, conteudo) { i, grupo ->
                        val toca = faixaAtual != null && grupo.key == faixaAtual.artist.orEmpty()
                        Linha(
                            i, entrando, toca, grupo.name, countLabel(grupo.tracks.size),
                            figura = { Retrato(grupo.name.hashCode(), toca && tocandoAgora?.playing == true && cenaViva && !parado) },
                            onClick = { aberto = grupo.key; rolou = false },
                        )
                    }
                    aba == Aba.Listas -> Listas(
                        library, atual, entrando, conteudo,
                        onAbrir = { aberto = it; rolou = false },
                        onGerenciar = onManageLists,
                        onNova = { editando = 0L },
                    )
                    else -> {
                        val grupos = if (generos) library.genres else library.folders
                        Grupos(grupos, entrando, conteudo) { i, grupo ->
                            val toca = faixaAtual != null &&
                                (if (generos) grupo.key == faixaAtual.genre.orEmpty() else grupo.key == faixaAtual.folder)
                            Linha(
                                i, entrando, toca, grupo.name, grupo.subtitle,
                                figura = { Peca(bauEmPixel(toca), 24f / 22f, toca) },
                                onClick = { aberto = grupo.key; rolou = false },
                            )
                        }
                    }
                }
            }
        }
    }
}

/** A altura vai de [cheia] a [encolhida] conforme [fecha], lido só na hora de medir. */
private fun Modifier.encolhe(cheia: Dp, encolhida: Dp, fecha: () -> Float): Modifier =
    layout { medivel, limites ->
        val alto = (cheia.toPx() + (encolhida.toPx() - cheia.toPx()) * fecha()).roundToInt()
        val colocado = medivel.measure(limites.copy(minHeight = alto, maxHeight = alto))
        layout(colocado.width, alto) { colocado.place(0, 0) }
    }

@Composable
private fun Botao(icone: String, nome: String, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier.padding(horizontal = 4.dp, vertical = 8.dp)
            .pressable(onClick, label = nome, pressedScale = .85f)
            .size(44.dp),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            iconeEmPixel(icone), contentDescription = nome, modifier = Modifier.size(28.dp),
            filterQuality = FilterQuality.None,
        )
    }
}

@Composable
private fun Abas(indice: Int, parado: Boolean, onAba: (Int) -> Unit) {
    val marca = animateFloatAsState(
        indice.toFloat(),
        if (parado) snap() else spring(dampingRatio = .55f, stiffness = Spring.StiffnessMediumLow),
        label = "marca",
    )
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp)
            .drawBehind {
                drawRect(Fio, Offset(0f, size.height - 1.dp.toPx()), Size(size.width, 1.dp.toPx()))
                val x = (marca.value + .5f) * size.width / Aba.entries.size
                val r = 6.5.dp.toPx()
                val y = size.height
                val losango = androidx.compose.ui.graphics.Path().apply {
                    moveTo(x, y - r)
                    lineTo(x + r, y)
                    lineTo(x, y + r)
                    lineTo(x - r, y)
                    close()
                }
                drawPath(losango, Dourado)
            },
    ) {
        Aba.entries.forEachIndexed { i, aba ->
            Box(
                Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .pressable({ onAba(i) }, label = aba.rotulo, role = Role.Tab, haptic = true)
                    .semantics { selected = i == indice },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    aba.rotulo,
                    style = TextStyle(
                        fontFamily = Titulo, fontWeight = FontWeight.Bold, fontSize = 12.sp,
                        letterSpacing = .3.sp, color = if (i == indice) Claro else Cinza,
                    ),
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
    }
}

@Composable
private fun Cabeca(
    titulo: String,
    sub: String,
    onSub: (() -> Unit)?,
    onAcaso: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(
            Modifier.weight(1f).then(
                if (onSub != null) Modifier.pressable(onSub, label = "Mudar", pressedScale = .98f) else Modifier,
            ),
        ) {
            Text(
                titulo,
                style = Corpo.copy(fontFamily = Titulo, fontWeight = FontWeight.Bold, fontSize = 24.sp),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(sub, style = SubDaLinha, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Box(
            Modifier
                .pressable(onAcaso, label = "Tocar ao acaso", pressedScale = .88f, haptic = true)
                .size(58.dp)
                .border(2.dp, Dourado)
                .padding(2.dp)
                .border(3.dp, Color.Black)
                .background(Color(0xFF7D1C24)),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                iconeEmPixel("acaso"), contentDescription = "Tocar ao acaso", modifier = Modifier.size(28.dp),
                filterQuality = FilterQuality.None,
            )
        }
    }
}

/** Quadradinhos que saltam do ponto tocado. */
@Composable
private fun Modifier.faiscas(): Pair<Modifier, () -> Unit> {
    val parado = LocalMotionReduced.current
    val escopo = rememberCoroutineScope()
    val voo = remember { Animatable(1f) }
    val onde = remember { floatArrayOf(0f, 0f) }
    val modificador = this
        .pointerInput(Unit) {
            awaitEachGesture {
                val toque = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                onde[0] = toque.position.x
                onde[1] = toque.position.y
            }
        }
        .drawWithContent {
            drawContent()
            val k = voo.value
            if (k < 1f) salpico(onde[0], onde[1], k)
        }
    val soltar: () -> Unit = {
        if (!parado) {
            escopo.launch {
                voo.snapTo(0f)
                voo.animateTo(1f, tween(520, easing = LinearEasing))
            }
        }
    }
    return modificador to soltar
}

private fun DrawScope.salpico(x: Float, y: Float, k: Float) {
    val lado = 4.dp.toPx() * (1f - k * .6f)
    val alcance = 1f - (1f - k) * (1f - k)
    for (i in 0 until 14) {
        val a = i * 6.283f / 14f
        val longe = (22 + (i % 3) * 12).dp.toPx() * alcance
        drawRect(
            (if (i % 2 == 0) Claro else Dourado).copy(alpha = 1f - k),
            Offset(x + cos(a) * longe - lado / 2, y + sin(a) * longe + k * k * 18.dp.toPx() - lado / 2),
            Size(lado, lado),
        )
    }
}

/** A linha de todas as listas: uma figura, o nome, um complemento e a marca do que toca. */
@Composable
private fun Linha(
    posicao: Int,
    entrando: Boolean,
    toca: Boolean,
    nome: String,
    sub: String,
    figura: @Composable () -> Unit,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    fim: (@Composable () -> Unit)? = null,
) {
    val (brilho, soltar) = Modifier.faiscas()
    Row(
        Modifier
            .fillMaxWidth()
            .enter(posicao, entrando && posicao < 12)
            .pressable(
                {
                    soltar()
                    onClick()
                },
                onLongClick = onLongClick,
            )
            .then(brilho)
            .then(
                if (!toca) {
                    Modifier
                } else {
                    Modifier.drawBehind {
                        drawRect(
                            Brush.horizontalGradient(
                                0f to Dourado.copy(alpha = .14f), .75f to Color.Transparent,
                                endX = size.width,
                            ),
                        )
                        drawRect(Claro, Offset(0f, 10.dp.toPx()), Size(4.dp.toPx(), size.height - 20.dp.toPx()))
                    }
                },
            )
            .heightIn(min = 66.dp)
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        figura()
        Column(
            Modifier
                .weight(1f)
                .drawBehind {
                    drawRect(Fio, Offset(0f, size.height - 1.dp.toPx()), Size(size.width, 1.dp.toPx()))
                }
                .heightIn(min = 66.dp)
                .padding(vertical = 6.dp),
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                nome,
                style = if (toca) NomeDaLinha.copy(color = Claro) else NomeDaLinha,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(sub, style = SubDaLinha, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        fim?.invoke()
    }
}

@Composable
private fun Peca(imagem: ImageBitmap, proporcao: Float, erguida: Boolean) {
    val alto = animateFloatAsState(
        if (erguida) 1f else 0f,
        if (LocalMotionReduced.current) snap() else spring(dampingRatio = .4f),
        label = "peca",
    )
    Image(
        imagem,
        contentDescription = null,
        modifier = Modifier
            .width(44.dp)
            .aspectRatio(proporcao)
            .graphicsLayer {
                translationY = -4.dp.toPx() * alto.value
                scaleX = 1f + .12f * alto.value
                scaleY = 1f + .12f * alto.value
            },
        filterQuality = FilterQuality.None,
    )
}

@Composable
private fun Retrato(semente: Int, anda: Boolean) {
    var passo by remember { mutableStateOf(false) }
    LaunchedEffect(anda) {
        while (anda) {
            delay(300)
            passo = !passo
        }
        passo = false
    }
    Image(
        retratoEmPixel(semente, passo), contentDescription = null, modifier = Modifier.size(58.dp),
        filterQuality = FilterQuality.None,
    )
}

private val CHAMA = listOf(
    listOf("...#...", "..##...", "..###..", ".##o##.", ".#ooo#.", "##o@o##", "#oo@@o#", ".#o@o#.", "..###.."),
    listOf("....#..", "...##..", "..###..", ".##o#..", ".#oo##.", "##o@o##", "#o@@oo#", ".#o@o#.", "..###.."),
)

/** A chama no lugar do tempo, na música que toca. */
@Composable
private fun Chama(viva: Boolean) {
    var quadro by remember { mutableIntStateOf(0) }
    LaunchedEffect(viva) {
        while (viva) {
            delay(180)
            quadro = 1 - quadro
        }
    }
    Canvas(Modifier.size(21.dp, 27.dp).semantics { contentDescription = "Tocando" }) {
        val px = size.width / 7f
        CHAMA[quadro].forEachIndexed { y, linha ->
            linha.forEachIndexed { x, v ->
                val tinta = when (v) {
                    '#' -> Color(0xFFE86030)
                    'o' -> Color(0xFFFFC468)
                    '@' -> Color(0xFFFFEEBE)
                    else -> null
                }
                if (tinta != null) drawRect(tinta, Offset(x * px, y * px), Size(px + .5f, px + .5f))
            }
        }
    }
}

/** A ordem das canções em três fichas. */
@Composable
private fun Ordens(atual: Ordem, onOrdem: (Ordem) -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, bottom = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Ordem.entries.forEach { ordem ->
            val ativa = ordem == atual
            val rotulo = when (ordem) {
                Ordem.Titulo -> "Título"
                Ordem.Artista -> "Artista"
                Ordem.Novas -> "Mais novas"
            }
            Box(
                Modifier
                    .pressable({ onOrdem(ordem) }, label = "Ordenar ${ordem.rotulo}", pressedScale = .93f)
                    .semantics { selected = ativa }
                    .molduraDeOuro(if (ativa) Color(0xFF7D1C24) else Color(0xFF1D1A24))
                    .padding(horizontal = 12.dp, vertical = 5.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(rotulo, style = Corpo.copy(fontSize = 15.sp, color = if (ativa) Claro else Osso))
            }
        }
    }
}

private fun inicial(texto: String): Char {
    val c = texto.searchKey().firstOrNull()?.uppercaseChar() ?: '#'
    return if (c in 'A'..'Z') c else '#'
}

@Composable
private fun Musicas(
    faixas: List<Track>,
    ordem: Ordem,
    atual: Long?,
    entrando: Boolean,
    modifier: Modifier,
    onSalto: () -> Unit,
) {
    val playback = LocalPlayback.current
    val viva = LocalNowPlaying.current?.playing == true && !LocalMotionReduced.current
    var menu by remember { mutableStateOf<Long?>(null) }
    val estado = rememberLazyListState()
    // A primeira música de cada letra; "mais novas" não tem índice.
    val letras = remember(faixas, ordem) {
        if (ordem == Ordem.Novas) {
            emptyList()
        } else {
            val primeiras = LinkedHashMap<Char, Int>()
            faixas.forEachIndexed { i, faixa ->
                val texto = if (ordem == Ordem.Titulo) faixa.title else faixa.artist.orEmpty()
                primeiras.putIfAbsent(inicial(texto), i)
            }
            primeiras.entries.map { it.key to it.value }
        }
    }
    val comIndice = letras.size > 1 && faixas.size > 15
    if (faixas.isEmpty()) return Vazio("Nada por aqui ainda.", modifier)
    Box(modifier) {
        LazyColumn(
            Modifier.fillMaxSize(),
            estado,
            contentPadding = PaddingValues(end = if (comIndice) 12.dp else 0.dp, bottom = 12.dp),
        ) {
            itemsIndexed(faixas, key = { _, faixa -> faixa.id }) { i, faixa ->
                val toca = faixa.id == atual
                Box {
                    Linha(
                        i, entrando, toca, faixa.title, faixa.artist ?: "Artista desconhecido",
                        figura = { CapaEmoldurada(faixa, 52.dp) },
                        onClick = { playback.play(faixas, i) },
                        onLongClick = { menu = faixa.id },
                        fim = {
                            if (toca) Chama(viva) else Text(durationText(faixa.durationMs), style = Corpo.copy(fontSize = 14.sp, color = Cinza))
                        },
                    )
                    // Sempre presente: fechar o menu não pode levar junto a caixa que ele abriu.
                    TrackMenu(faixa, null, expanded = menu == faixa.id) { menu = null }
                }
            }
        }
        if (comIndice) {
            Indice(letras, estado, onSalto, Modifier.align(Alignment.CenterEnd))
        }
    }
}

/** As letras na borda direita: arrastar salta, e a letra aparece grande. */
@Composable
private fun BoxScope.Indice(
    letras: List<Pair<Char, Int>>,
    estado: LazyListState,
    onSalto: () -> Unit,
    modifier: Modifier,
) {
    val escopo = rememberCoroutineScope()
    var escolhida by remember(letras) { mutableStateOf<Int?>(null) }
    Column(
        modifier
            .fillMaxHeight()
            .width(28.dp)
            .padding(vertical = 4.dp)
            .semantics { contentDescription = "Índice de letras" }
            .pointerInput(letras) {
                awaitEachGesture {
                    fun ir(y: Float) {
                        val n = (y / size.height * letras.size).toInt().coerceIn(0, letras.lastIndex)
                        if (n != escolhida) {
                            escolhida = n
                            escopo.launch { estado.scrollToItem(letras[n].second) }
                        }
                    }
                    val toque = awaitFirstDown()
                    toque.consume()
                    onSalto()
                    ir(toque.position.y)
                    while (true) {
                        val mudanca = awaitPointerEvent().changes.firstOrNull { it.id == toque.id } ?: break
                        mudanca.consume()
                        if (!mudanca.pressed) break
                        ir(mudanca.position.y)
                    }
                    escolhida = null
                }
            },
        verticalArrangement = Arrangement.SpaceEvenly,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        letras.forEachIndexed { i, (letra, _) ->
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                Text(
                    letra.toString(),
                    style = TextStyle(
                        fontFamily = Titulo, fontWeight = FontWeight.Bold, fontSize = 10.sp, lineHeight = 10.sp,
                        color = if (i == escolhida) Claro else Cinza,
                    ),
                )
            }
        }
    }
    escolhida?.let { n ->
        Box(
            Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 48.dp)
                .size(76.dp)
                .molduraDeOuro(Color(0xFF7D1C24)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                letras[n].first.toString(),
                style = TextStyle(fontFamily = Titulo, fontWeight = FontWeight.Bold, fontSize = 36.sp, color = Claro),
            )
        }
    }
}

@Composable
private fun Vazio(texto: String, modifier: Modifier) {
    Box(modifier.padding(32.dp), contentAlignment = Alignment.TopCenter) {
        Text(texto, style = SubDaLinha)
    }
}

@Composable
private fun Grupos(
    grupos: List<Group>,
    entrando: Boolean,
    modifier: Modifier,
    linha: @Composable (Int, Group) -> Unit,
) {
    if (grupos.isEmpty()) return Vazio("Nada por aqui ainda.", modifier)
    LazyColumn(modifier, contentPadding = PaddingValues(bottom = 12.dp)) {
        itemsIndexed(grupos, key = { _, grupo -> grupo.key }) { i, grupo -> linha(i, grupo) }
    }
}

@Composable
private fun Listas(
    library: Library,
    atual: Long?,
    entrando: Boolean,
    modifier: Modifier,
    onAbrir: (String) -> Unit,
    onGerenciar: () -> Unit,
    onNova: () -> Unit,
) {
    val todas = remember(library) { colecoes(library) }
    val regras = remember(library) { inteligentes(library) }
    LazyColumn(modifier, contentPadding = PaddingValues(bottom = 12.dp)) {
        fun linha(posicao: Int, lista: Colecao, sub: String) = item(key = lista.chave) {
            val toca = atual != null && lista.faixas.any { it.id == atual }
            Linha(
                posicao, entrando, toca, lista.nome, sub,
                figura = { Peca(livroEmPixel(posicao), 22f / 24f, toca) },
                onClick = { onAbrir(lista.chave) },
            )
        }
        // Favoritas, mais tocadas e recentes; depois as inteligentes e as do usuário.
        val fixas = todas.take(3)
        fixas.forEachIndexed { i, lista -> linha(i, lista, countLabel(lista.faixas.size)) }
        item(key = "titulo-inteligentes") { Secao("LISTAS INTELIGENTES") }
        regras.forEachIndexed { i, lista ->
            val regra = library.smartLists[i].rule
            linha(fixas.size + i, lista, "${regra.description()} · ${lista.faixas.size}")
        }
        item(key = "nova-inteligente") {
            Linha(
                fixas.size + regras.size, entrando, false, "Nova lista inteligente", "você escolhe a regra",
                figura = { Peca(livroEmPixel(fixas.size + regras.size), 22f / 24f, false) },
                onClick = onNova,
            )
        }
        item(key = "titulo-suas") { Secao("SUAS LISTAS") }
        todas.drop(3).forEachIndexed { i, lista -> linha(i + 3, lista, countLabel(lista.faixas.size)) }
        item(key = "gerenciar") {
            Linha(
                todas.size, entrando, false, "Gerenciar listas", "criar, importar e guardar cópia",
                figura = { Peca(livroEmPixel(todas.size), 22f / 24f, false) },
                onClick = onGerenciar,
            )
        }
    }
}

@Composable
private fun Secao(texto: String) {
    Text(
        texto,
        Modifier.padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 4.dp),
        style = TextStyle(fontFamily = Titulo, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Claro),
    )
}

@Composable
private fun Albuns(
    albuns: List<Group>,
    atual: Long?,
    entrando: Boolean,
    modifier: Modifier,
    onAbrir: (String) -> Unit,
) {
    if (albuns.isEmpty()) return Vazio("Nada por aqui ainda.", modifier)
    val viva = LocalNowPlaying.current?.playing == true && !LocalMotionReduced.current
    LazyVerticalGrid(
        GridCells.Adaptive(130.dp),
        modifier,
        rememberLazyGridState(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        itemsIndexed(albuns, key = { _, album -> album.key }) { i, album ->
            val toca = atual != null && album.tracks.any { it.id == atual }
            Column(
                Modifier
                    .enter(i, entrando && i < 8)
                    .pressable({ onAbrir(album.key) }, label = album.name, pressedScale = .93f),
            ) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .border(2.dp, if (toca) Claro else Color.Black)
                        .padding(2.dp)
                        .border(3.dp, Dourado)
                        .padding(3.dp)
                        .border(3.dp, Color.Black)
                        .padding(3.dp),
                ) {
                    CapaPixel(album.tracks.first(), 360, Modifier.fillMaxSize())
                    if (toca) Selo(viva, Modifier.align(Alignment.BottomEnd).padding(4.dp))
                }
                Text(
                    album.name,
                    Modifier.padding(top = 10.dp),
                    style = if (toca) NomeDaLinha.copy(color = Claro) else NomeDaLinha,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    album.subtitle.substringBeforeLast(" · "),
                    style = SubDaLinha,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** As três barrinhas que pulam no álbum que toca. */
@Composable
private fun Selo(vivo: Boolean, modifier: Modifier) {
    var tempo by remember { mutableFloatStateOf(1.2f) }
    LaunchedEffect(vivo) {
        while (vivo) {
            delay(150)
            tempo += .15f
        }
    }
    Canvas(modifier.size(30.dp, 26.dp)) {
        drawRect(Color.Black)
        val borda = 2.dp.toPx()
        drawRect(Dourado, Offset.Zero, Size(size.width, borda))
        drawRect(Dourado, Offset(0f, size.height - borda), Size(size.width, borda))
        drawRect(Dourado, Offset.Zero, Size(borda, size.height))
        drawRect(Dourado, Offset(size.width - borda, 0f), Size(borda, size.height))
        val base = size.height - 5.dp.toPx()
        for (i in 0 until 3) {
            val alto = 16.dp.toPx() * (.3f + .7f * kotlin.math.abs(sin(tempo * (3.5f + i) + i * 2f)))
            drawRect(Claro, Offset((6 + i * 7).dp.toPx(), base - alto), Size(4.dp.toPx(), alto))
        }
    }
}

internal enum class Ordem(val rotulo: String) { Titulo("por título"), Artista("por artista"), Novas("mais novas") }
