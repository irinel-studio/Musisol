package com.playerdemusica.app.ui

import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.unit.sp
import com.playerdemusica.app.ui.pixel.retratoEmPixel
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.foundation.Image
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.playerdemusica.app.R
import com.playerdemusica.app.data.Group
import com.playerdemusica.app.data.Track
import com.playerdemusica.app.data.countLabel
import kotlinx.coroutines.delay

/** Cabeçalho compacto para telas internas: voltar, título e ações. */
@Composable
fun Header(
    title: String,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(start = if (onBack == null) 20.dp else 12.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            BotaoMoldura(R.drawable.ic_back, "Voltar", onClick = onBack)
            Spacer(Modifier.size(12.dp))
        }
        Text(
            title,
            Modifier.weight(1f),
            style = MaterialTheme.typography.headlineSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), content = actions)
    }
}

@Composable
fun ActionIcon(
    @DrawableRes icon: Int,
    description: String,
    tint: Color = LocalContentColor.current,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) = PlainIconButton(icon, description, modifier, tint = tint, onClick = onClick)

@Composable
fun TwoLines(title: String, subtitle: String, modifier: Modifier = Modifier, titleColor: Color = Color.Unspecified) {
    Column(modifier) {
        Text(
            title,
            style = MaterialTheme.typography.titleMedium,
            color = titleColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun SectionTitle(text: String) {
    Text(
        text.uppercase(),
        Modifier.padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 4.dp),
        style = MaterialTheme.typography.titleLarge.copy(fontSize = 14.sp, letterSpacing = .5.sp),
        color = Grimorio.OuroClaro,
    )
}

/**
 * Liga a entrada escalonada só na primeira exibição da lista.
 * A janela cobre o atraso máximo do escalonamento (350 ms) mais a mola; se fechar antes,
 * as últimas linhas pulariam para o lugar final sem animar.
 */
@Composable
fun rememberEntering(): Boolean {
    var entering by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) {
        delay(1400)
        entering = false
    }
    return entering
}

@Composable
fun TrackList(
    tracks: List<Track>,
    bottomPadding: PaddingValues,
    playlistId: Long? = null,
) {
    val playback = LocalPlayback.current
    val entering = rememberEntering()
    LazyColumn(Modifier.fillMaxSize(), contentPadding = bottomPadding) {
        itemsIndexed(
            tracks,
            key = { index, track -> if (playlistId != null) "$index-${track.id}" else track.id },
        ) { index, track ->
            TrackRow(track, playlistId, Modifier.enter(index, entering && index < 12)) {
                playback.play(tracks, index)
            }
        }
    }
}

/** Duração no formato 3:45, ou 1:02:10 para faixas longas. */
internal fun durationText(ms: Long): String {
    val total = ms / 1000
    val hours = total / 3600
    val minutes = (total % 3600) / 60
    val seconds = total % 60
    return if (hours > 0) "%d:%02d:%02d".format(hours, minutes, seconds) else "%d:%02d".format(minutes, seconds)
}

/** Estado vazio: ícone emoldurado, explicação curta e, se houver, um botão para resolver. */
@Composable
fun ListEmptyState(
    @DrawableRes icon: Int,
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    action: String? = null,
    @DrawableRes actionIcon: Int? = null,
    onAction: () -> Unit = {},
) {
    Column(
        modifier.padding(horizontal = 32.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier.size(64.dp).molduraDeOuro(),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painterResource(icon),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(28.dp),
            )
        }
        Text(
            title,
            Modifier.padding(top = 16.dp),
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
        )
        Text(
            message,
            Modifier.padding(top = 6.dp),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        if (action != null) {
            PillButton(action, actionIcon, Modifier.padding(top = 20.dp), primary = false, onClick = onAction)
        }
    }
}

@Composable
fun TrackRow(
    track: Track,
    playlistId: Long? = null,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val now = LocalNowPlaying.current
    val current = now?.trackId == track.id
    var menu by remember { mutableStateOf(false) }

    Row(
        modifier
            .fillMaxWidth()
            .pressable(onClick, label = "Tocar ${track.title}", pressedScale = 0.97f, onLongClick = { menu = true })
            .marcaDoQueToca(current)
            .padding(start = 20.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(contentAlignment = Alignment.Center) {
            CapaEmoldurada(track, 50.dp)
            if (current) {
                Box(
                    Modifier.size(44.dp).background(Color.Black.copy(alpha = 0.55f)),
                    contentAlignment = Alignment.Center,
                ) {
                    PlayingBars(now?.playing == true, Grimorio.OuroClaro, Modifier.size(width = 17.dp, height = 16.dp))
                }
            }
        }
        TwoLines(
            track.title,
            listOfNotNull(track.artist ?: "Artista desconhecido", track.album).joinToString(" · "),
            Modifier.weight(1f).padding(start = 14.dp),
            titleColor = if (current) Grimorio.OuroClaro else Color.Unspecified,
        )
        Text(
            durationText(track.durationMs),
            Modifier.padding(start = 8.dp),
            style = MaterialTheme.typography.labelMedium.merge(Tabular),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
        Box {
            PlainIconButton(
                R.drawable.ic_more,
                "Opções de ${track.title}",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            ) { menu = true }
            TrackMenu(track, playlistId, menu) { menu = false }
        }
    }
}

@Composable
internal fun TrackMenu(track: Track, playlistId: Long?, expanded: Boolean, onDismiss: () -> Unit) {
    val playback = LocalPlayback.current
    val viewModel = LocalLibrary.current
    var pickPlaylist by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf(false) }
    var lookingUp by remember { mutableStateOf(false) }

    if (expanded) {
        val library by viewModel.library.collectAsStateWithLifecycle()
        val favorite = library?.favoriteIds?.contains(track.id) == true

        FolhetoDaMusica(track, onDismiss) {
            @Composable
            fun option(icone: List<String>, text: String, action: () -> Unit) = OpcaoDoFolheto(icone, text) {
                onDismiss()
                action()
            }

            option(PIXEL_SEGUIR, "Tocar a seguir") { playback.playNext(track) }
            option(PIXEL_FILA, "Adicionar à fila") { playback.addToQueue(listOf(track)) }
            option(
                if (favorite) PIXEL_CORACAO else PIXEL_CORACAO_VAZIO,
                if (favorite) "Remover das favoritas" else "Adicionar às favoritas",
            ) { viewModel.toggleFavorite(track.id) }
            option(PIXEL_MAIS, "Adicionar à playlist…") { pickPlaylist = true }
            if (playlistId != null) {
                option(PIXEL_FECHAR, "Remover desta playlist") { viewModel.removeFromPlaylist(playlistId, track.id) }
            }
            option(PIXEL_OLHO, "Buscar informações online") { lookingUp = true }
            option(PIXEL_PENA, "Editar informações") { editing = true }
        }
    }

    if (pickPlaylist) AddToPlaylistDialog(listOf(track.id)) { pickPlaylist = false }
    if (editing) EditTrackDialog(track) { editing = false }
    if (lookingUp) LookupDialog(track) { lookingUp = false }
}

/**
 * Tela de um álbum, artista, pasta, gênero ou playlist:
 * capa grande com brilho, título centralizado e ações principais.
 */
@Composable
fun CollectionScreen(
    title: String,
    subtitle: String,
    tracks: List<Track>,
    bottomPadding: PaddingValues,
    onBack: () -> Unit,
    playlistId: Long? = null,
    round: Boolean = false,
    empty: String = "Nada aqui ainda.",
    menu: (@Composable () -> Unit)? = null,
) {
    val playback = LocalPlayback.current
    val entering = rememberEntering() && !LocalMotionReduced.current
    // Só as listas do usuário recebem músicas.
    var adicionando by rememberSaveable(playlistId) { mutableStateOf(false) }
    if (adicionando && playlistId != null) {
        EscolherMusicas(title, playlistId, tracks, bottomPadding) { adicionando = false }
        return
    }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = bottomPadding) {
        item(key = "hero") {
            Column(Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
                Row(
                    Modifier.fillMaxWidth().padding(start = 8.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    PlainIconButton(R.drawable.ic_back, "Voltar", onClick = onBack)
                    Column(Modifier.weight(1f).padding(horizontal = 8.dp)) {
                        Text(
                            title,
                            style = MaterialTheme.typography.headlineSmall,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontStyle = FontStyle.Italic,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    menu?.invoke()
                }
                if (tracks.isNotEmpty()) {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 6.dp).enter(0, entering),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(18.dp),
                    ) {
                        if (round) {
                            Image(
                                retratoEmPixel(title.hashCode(), false), contentDescription = null,
                                modifier = Modifier.size(128.dp), filterQuality = FilterQuality.None,
                            )
                        } else {
                            CapaEmoldurada(tracks.first(), 128.dp)
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            PillButton("Tocar tudo", null, Modifier.fillMaxWidth()) { playback.play(tracks, 0) }
                            PillButton("Ao acaso", null, Modifier.fillMaxWidth(), primary = false) {
                                playback.shuffle(tracks)
                            }
                        }
                    }
                } else {
                    Text(
                        empty,
                        Modifier.fillMaxWidth().padding(32.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
                if (playlistId != null) {
                    PillButton(
                        "Adicionar músicas",
                        null,
                        Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 6.dp),
                        primary = tracks.isEmpty(),
                    ) { adicionando = true }
                }
            }
        }
        itemsIndexed(
            tracks,
            key = { index, track -> if (playlistId != null) "$index-${track.id}" else track.id },
        ) { index, track ->
            TrackRow(track, playlistId, Modifier.enter(index + 1, entering && index < 10)) {
                playback.play(tracks, index)
            }
        }
    }
}

@Composable
fun GroupList(
    groups: List<Group>,
    bottomPadding: PaddingValues,
    round: Boolean = false,
    onOpen: (Group) -> Unit,
) {
    val entering = rememberEntering()
    LazyColumn(Modifier.fillMaxSize(), contentPadding = bottomPadding) {
        itemsIndexed(groups, key = { _, group -> group.key }) { index, group ->
            GroupRow(group, round, Modifier.enter(index, entering && index < 12)) { onOpen(group) }
        }
    }
}

@Composable
fun GroupRow(group: Group, round: Boolean = false, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Row(
        modifier
            .fillMaxWidth()
            .pressable(onClick, label = "Abrir ${group.name}", pressedScale = 0.98f)
            .padding(horizontal = 16.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (round) {
            Image(
                retratoEmPixel(group.name.hashCode(), false), contentDescription = null, modifier = Modifier.size(56.dp),
                filterQuality = FilterQuality.None,
            )
        } else {
            CapaEmoldurada(group.tracks.firstOrNull(), 56.dp)
        }
        TwoLines(group.name, group.subtitle, Modifier.weight(1f).padding(start = 14.dp))
        Icon(
            painterResource(R.drawable.ic_back),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
            // A seta "voltar" girada vira um "abrir".
            modifier = Modifier.padding(end = 12.dp).size(18.dp).rotate(180f),
        )
    }
}

@Composable
fun AlbumGrid(albums: List<Group>, bottomPadding: PaddingValues, onOpen: (Group) -> Unit) {
    val entering = rememberEntering()
    LazyVerticalGrid(
        columns = GridCells.Adaptive(156.dp),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 4.dp,
            bottom = bottomPadding.calculateBottomPadding(),
        ),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        itemsIndexed(albums, key = { _, album -> album.key }) { index, album ->
            Column(
                Modifier
                    .enter(index, entering && index < 10)
                    .pressable({ onOpen(album) }, label = "Abrir ${album.name}", pressedScale = 0.96f),
            ) {
                val artwork by rememberArtwork(album.tracks.first().art, sizePx = 420)
                Artwork(
                    artwork,
                    RoundedCornerShape(Radii.card),
                    Modifier.fillMaxWidth().aspectRatio(1f),
                )
                TwoLines(album.name, album.subtitle, Modifier.padding(top = 10.dp, start = 2.dp, end = 2.dp))
            }
        }
    }
}

@Composable
fun AddToPlaylistDialog(trackIds: List<Long>, onDismiss: () -> Unit) {
    val viewModel = LocalLibrary.current
    val library by viewModel.library.collectAsStateWithLifecycle()
    var name by remember { mutableStateOf("") }

    CaixaDoLivro(
        onDismissRequest = onDismiss,
        title = { Text("Adicionar à playlist") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                library?.playlists.orEmpty().forEach { playlist ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(Radii.row))
                            .clickable {
                                viewModel.addToPlaylist(playlist.id, trackIds)
                                onDismiss()
                            }
                            .padding(vertical = 12.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(painterResource(R.drawable.ic_playlist), contentDescription = null, modifier = Modifier.size(20.dp))
                        Text(playlist.name, Modifier.padding(start = 12.dp).weight(1f))
                        Text(
                            countLabel(playlist.tracks.size),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nova playlist") },
                    singleLine = true,
                    shape = RoundedCornerShape(Radii.row),
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank(),
                onClick = {
                    viewModel.createPlaylist(name.trim(), trackIds)
                    onDismiss()
                },
            ) { Text("Criar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}

@Composable
fun TextInputDialog(
    title: String,
    initial: String,
    confirm: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var text by remember { mutableStateOf(initial) }
    CaixaDoLivro(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                singleLine = true,
                shape = RoundedCornerShape(Radii.row),
            )
        },
        confirmButton = {
            TextButton(
                enabled = text.isNotBlank(),
                onClick = {
                    onConfirm(text.trim())
                    onDismiss()
                },
            ) { Text(confirm) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}
