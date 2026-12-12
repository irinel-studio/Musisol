package com.playerdemusica.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.playerdemusica.app.data.AppSettings
import com.playerdemusica.app.data.Library
import com.playerdemusica.app.data.Track
import androidx.compose.foundation.layout.statusBarsPadding
import com.playerdemusica.app.data.searchKey
import java.text.Collator

/** As fitas no alto do livro. */
internal enum class Fita(val rotulo: String, val cor: Color) {
    Cancoes("Canções", Color(0xFF7D1C18)),
    Albuns("Álbuns", Color(0xFF23463A)),
    Artistas("Artistas", Color(0xFF243561)),
    Listas("Listas", Color(0xFF6B4A17)),
    Pastas("Pastas", Color(0xFF4A2550)),
}

internal enum class Ordem(val rotulo: String) { Titulo("por título"), Artista("por artista"), Novas("mais novas") }

/** O que ocupa um lugar numa página. */
internal sealed interface Item {
    data class Musica(val faixa: Track, val posicao: Int, val capitular: Char?) : Item
    data class Album(val chave: String, val nome: String, val faixa: Track) : Item
    data class Artista(val chave: String, val nome: String, val musicas: Int, val albuns: Int, val traje: Int) : Item
    data class Lista(val chave: String, val nome: String, val icone: List<String>, val cor: Color, val faixas: List<Track>) : Item
    data class Pasta(val chave: String, val nome: String, val detalhe: String) : Item
    data object GerenciarListas : Item
}

/** Um capítulo inteiro: o título, o que há nele e quanto cabe em cada página. */
internal class Capitulo(
    val titulo: String,
    val itens: List<Item>,
    val porPagina: Int,
    val faixas: List<Track> = emptyList(),
    val playlistId: Long? = null,
    /** Letra para a primeira página em que ela aparece; só no índice por título ou artista. */
    val letras: List<Pair<Char, Int>> = emptyList(),
) {
    val paginas: Int get() = maxOf(1, (itens.size + porPagina - 1) / porPagina)
    fun pagina(numero: Int): List<Item> = itens.drop(numero * porPagina).take(porPagina)
}

/** Quantos itens cabem numa folha, conforme a altura da tela e o tamanho da fonte. */
internal class Medidas(altura: Dp, escala: Float) {
    private val util = altura - 128.dp
    private val fator = escala.coerceAtLeast(1f)

    val musica = 76.dp * fator
    val artista = 94.dp * fator
    val lista = 134.dp * fator
    val pasta = 80.dp * fator
    val album = 168.dp * fator

    fun cabem(altura: Dp): Int = (util / altura).toInt().coerceAtLeast(1)
}

private fun inicial(texto: String): Char {
    val c = texto.searchKey().firstOrNull()?.uppercaseChar() ?: '#'
    return if (c in 'A'..'Z') c else '#'
}

internal fun montarCapitulo(
    library: Library,
    fita: Fita,
    aberto: String?,
    ordem: Ordem,
    generos: Boolean,
    medidas: Medidas,
): Capitulo {
    val collator = Collator.getInstance()
    fun musicas(titulo: String, faixas: List<Track>, letra: ((Track) -> String)?, playlistId: Long? = null): Capitulo {
        var anterior: Char? = null
        val porPagina = medidas.cabem(medidas.musica)
        val letras = ArrayList<Pair<Char, Int>>()
        val itens = faixas.mapIndexed { i, faixa ->
            val c = letra?.let { inicial(it(faixa)) }
            val nova = c != null && c != anterior
            if (nova && letras.none { it.first == c }) letras += c!! to i / porPagina
            anterior = c
            Item.Musica(faixa, i, c.takeIf { nova })
        }
        return Capitulo(titulo, itens, porPagina, faixas, playlistId, letras)
    }

    if (aberto != null) {
        when (fita) {
            Fita.Albuns -> library.albums.find { it.key == aberto }?.let { return musicas(it.name, it.tracks, null) }
            Fita.Artistas -> library.artists.find { it.key == aberto }?.let { return musicas(it.name, it.tracks, null) }
            Fita.Pastas -> {
                val grupos = if (aberto.startsWith("g:")) library.genres else library.folders
                grupos.find { it.key == aberto.drop(2) }?.let { return musicas(it.name, it.tracks, null) }
            }
            Fita.Listas -> when (aberto) {
                "fav" -> return musicas("Favoritas", library.favorites, null)
                "top" -> return musicas("Mais tocadas", library.mostPlayed, null)
                "new" -> return musicas("Recentes", library.recent, null)
                else -> library.playlists.find { "p:${it.id}" == aberto }
                    ?.let { return musicas(it.name, it.tracks, null, it.id) }
            }
            Fita.Cancoes -> Unit
        }
    }

    return when (fita) {
        Fita.Cancoes -> when (ordem) {
            Ordem.Titulo -> musicas(fita.rotulo, library.songs, { it.title })
            Ordem.Artista -> musicas(
                fita.rotulo,
                library.songs.sortedWith { a, b -> collator.compare(a.artist.orEmpty(), b.artist.orEmpty()) },
                { it.artist.orEmpty() },
            )
            Ordem.Novas -> musicas(fita.rotulo, library.songs.sortedByDescending { it.dateAdded }, null)
        }
        Fita.Albuns -> Capitulo(
            fita.rotulo,
            library.albums.map { Item.Album(it.key, it.name, it.tracks.first()) },
            medidas.cabem(medidas.album) * 2,
        )
        Fita.Artistas -> Capitulo(
            fita.rotulo,
            library.artists.map { grupo ->
                Item.Artista(
                    grupo.key,
                    grupo.name,
                    grupo.tracks.size,
                    grupo.tracks.map { it.albumId }.distinct().size,
                    grupo.name.hashCode(),
                )
            },
            medidas.cabem(medidas.artista),
        )
        Fita.Listas -> Capitulo(
            fita.rotulo,
            listOf(
                Item.Lista("fav", "Favoritas", ICONE_CORACAO, Color(0xFF7D1C18), library.favorites),
                Item.Lista("top", "Mais tocadas", ICONE_CHAMA, Color(0xFF6B4A17), library.mostPlayed),
                Item.Lista("new", "Recentes", ICONE_AMPULHETA, Color(0xFF243561), library.recent),
            ) + library.playlists.map {
                Item.Lista("p:${it.id}", it.name, ICONE_PERGAMINHO, Color(0xFF23463A), it.tracks)
            } + Item.GerenciarListas,
            medidas.cabem(medidas.lista),
        )
        Fita.Pastas -> Capitulo(
            if (generos) "Gêneros" else fita.rotulo,
            if (generos) {
                library.genres.map { Item.Pasta("g:${it.key}", it.name, it.subtitle) }
            } else {
                library.folders.map { Item.Pasta("f:${it.key}", it.name, it.subtitle) }
            },
            medidas.cabem(medidas.pasta),
        )
    }
}

private val PaginaSaver = listSaver<Pagina, String>(
    save = { listOf(it.fita.toString(), it.aberto.orEmpty(), it.numero.toString()) },
    restore = { Pagina(it[0].toInt(), it[1].ifEmpty { null }, it[2].toInt()) },
)

private val FitaShape = GenericShape { size, _ ->
    moveTo(0f, 0f)
    lineTo(size.width, 0f)
    lineTo(size.width, size.height)
    lineTo(size.width / 2f, size.height - size.width * 0.18f)
    lineTo(0f, size.height)
    close()
}

/** A biblioteca inteira em forma de livro. */
@Composable
internal fun GrimorioScreen(
    library: Library,
    bottomInset: Dp,
    onSearch: () -> Unit,
    onSettings: () -> Unit,
    onManageLists: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val suave = !LocalMotionReduced.current
    val viewModel = LocalLibrary.current
    val prefs by viewModel.prefs.collectAsStateWithLifecycle()
    val ordem = Ordem.entries.getOrElse(prefs.songOrder) { Ordem.Titulo }
    var generos by rememberSaveable { mutableStateOf(false) }
    var guardada by rememberSaveable(stateSaver = PaginaSaver) { mutableStateOf(Pagina(0, null, 0)) }
    // Página do índice de onde o capítulo foi aberto, para o "voltar".
    var retorno by rememberSaveable { mutableStateOf(0) }
    val livro = remember { Livro(guardada) }
    val papel = remember { pergaminho() }
    val escala = LocalDensity.current.fontScale

    LaunchedEffect(livro.atual) { guardada = livro.atual }

    // O livro começa abaixo da barra de status: encostadas no alto, as fitas puxavam o painel do celular.
    BoxWithConstraints(Modifier.fillMaxSize().background(Grimorio.Fundo).statusBarsPadding().padding(top = 8.dp)) {
        val alturaFolha = maxHeight - 48.dp - bottomInset
        val medidas = remember(alturaFolha, escala) { Medidas(alturaFolha, escala) }
        val capitulos = remember(library, ordem, generos, medidas) {
            val prontos = HashMap<Pair<Int, String?>, Capitulo>()
            val obter: (Pagina) -> Capitulo = { p ->
                prontos.getOrPut(p.fita to p.aberto) {
                    montarCapitulo(library, Fita.entries[p.fita], p.aberto, ordem, generos, medidas)
                }
            }
            obter
        }
        val total = remember(capitulos) { { p: Pagina -> capitulos(p).paginas } }

        // A biblioteca pode encolher (arquivo apagado, filtro): não ficar numa página que sumiu.
        LaunchedEffect(capitulos, livro.atual) {
            val ultima = total(livro.atual) - 1
            if (livro.atual.numero > ultima) livro.atual = livro.atual.copy(numero = ultima)
        }

        fun abrir(chave: String) {
            retorno = livro.atual.numero
            livro.folhear(scope, Pagina(livro.atual.fita, chave, 0), frente = true, suave = suave)
        }

        fun voltar() {
            livro.folhear(scope, Pagina(livro.atual.fita, null, retorno), frente = false, suave = suave)
        }
        BackHandler(enabled = livro.atual.aberto != null) { voltar() }

        Lombada(Modifier.fillMaxSize().padding(top = 40.dp, bottom = bottomInset))

        Folhas(
            livro = livro,
            total = total,
            papel = papel,
            suave = suave,
            modifier = Modifier.fillMaxSize().padding(start = 18.dp, end = 14.dp, top = 48.dp, bottom = bottomInset),
        ) { pagina ->
            PaginaDoLivro(
                pagina = pagina,
                capitulo = capitulos(pagina),
                medidas = medidas,
                ordem = ordem,
                generos = generos,
                onOrdem = {
                    viewModel.set(AppSettings.Ajuste.SONG_ORDER, (ordem.ordinal + 1) % Ordem.entries.size)
                    livro.atual = livro.atual.copy(numero = 0)
                },
                onGeneros = {
                    generos = !generos
                    livro.atual = livro.atual.copy(numero = 0)
                },
                onAbrir = ::abrir,
                onVoltar = ::voltar,
                onPular = { numero ->
                    val alvo = livro.atual.copy(numero = numero)
                    livro.folhear(scope, alvo, frente = numero > livro.atual.numero, suave = suave)
                },
                onSearch = onSearch,
                onSettings = onSettings,
                onManageLists = onManageLists,
            )
        }

        Fitas(livro.destino?.fita ?: livro.atual.fita) { fita ->
            val atual = livro.atual
            livro.folhear(scope, Pagina(fita, null, 0), frente = fita >= atual.fita, suave = suave)
        }
    }
}

@Composable
private fun Lombada(modifier: Modifier) {
    Canvas(modifier) {
        val couro = 20.dp.toPx()
        drawRect(Color(0xFF3A2113), size = Size(couro, size.height))
        drawRect(Color(0xFF1C100A), size = Size(couro * 0.3f, size.height))
        // Costura.
        var y = 12.dp.toPx()
        while (y < size.height - 20.dp.toPx()) {
            drawRect(Color(0xFFC9A86A), Offset(9.dp.toPx(), y), Size(3.dp.toPx(), 10.dp.toPx()))
            y += 28.dp.toPx()
        }
        // Borda das outras folhas, à direita.
        var x = size.width - 14.dp.toPx()
        while (x < size.width - 2.dp.toPx()) {
            drawRect(Color(0xFFCBB489), Offset(x, 16.dp.toPx()), Size(2.dp.toPx(), size.height - 24.dp.toPx()))
            drawRect(Color(0xFF8A7350), Offset(x + 2.dp.toPx(), 16.dp.toPx()), Size(1.dp.toPx(), size.height - 24.dp.toPx()))
            x += 3.dp.toPx()
        }
    }
}

/** Marcadores de tecido: puxar um deles folheia até o capítulo. */
@Composable
private fun Fitas(escolhida: Int, onEscolher: (Int) -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(start = 26.dp, end = 18.dp).height(80.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Fita.entries.forEachIndexed { i, fita ->
            val ativa = i == escolhida
            val altura by animateDpAsState(if (ativa) 78.dp else 52.dp, Motion3.bouncy(), label = "fita")
            Box(
                Modifier
                    .weight(1f)
                    .semantics { this.selected = ativa }
                    .pressable({ onEscolher(i) }, label = fita.rotulo, role = Role.Tab, haptic = true)
                    .width(64.dp)
                    .height(altura.coerceAtLeast(40.dp))
                    .clip(FitaShape)
                    .background(if (ativa) fita.cor else fita.cor.copy(alpha = 0.75f)),
                contentAlignment = Alignment.BottomCenter,
            ) {
                Text(
                    fita.rotulo,
                    Modifier.padding(bottom = 16.dp),
                    style = TextStyle(fontFamily = Titulo, fontSize = 10.sp, color = Color(0xFFF3E6C4)),
                    maxLines = 1,
                )
            }
        }
    }
}

/** Ligado quando o usuário pede menos movimento: sem virada, capa nem chamas. */
internal val LocalMotionReduced = staticCompositionLocalOf { false }
