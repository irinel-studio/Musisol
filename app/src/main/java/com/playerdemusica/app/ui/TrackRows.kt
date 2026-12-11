package com.playerdemusica.app.ui

import androidx.annotation.DrawableRes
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.playerdemusica.app.R
import com.playerdemusica.app.data.Group
import com.playerdemusica.app.data.Track

@Composable
fun Header(
    title: String,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(start = if (onBack == null) 20.dp else 4.dp, end = 4.dp, top = 12.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            IconButton(onClick = onBack) {
                Icon(painterResource(R.drawable.ic_back), contentDescription = "Voltar")
            }
        }
        Text(
            title,
            Modifier.weight(1f),
            style = MaterialTheme.typography.headlineMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        actions()
    }
}

@Composable
fun ActionIcon(
    @DrawableRes icon: Int,
    description: String,
    tint: Color = LocalContentColor.current,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    IconButton(onClick = onClick, modifier = modifier) {
        Icon(painterResource(icon), contentDescription = description, tint = tint)
    }
}

@Composable
fun TwoLines(title: String, subtitle: String, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(
            subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun SectionTitle(text: String) {
    Text(
        text,
        Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 4.dp),
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary,
    )
}

@Composable
fun PlayAllRow(tracks: List<Track>) {
    val playback = LocalPlayback.current
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        FilledTonalButton(onClick = { playback.play(tracks, 0) }, modifier = Modifier.weight(1f)) {
            Icon(painterResource(R.drawable.ic_play), contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Tocar")
        }
        FilledTonalButton(onClick = { playback.shuffle(tracks) }, modifier = Modifier.weight(1f)) {
            Icon(painterResource(R.drawable.ic_shuffle), contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Aleatório")
        }
    }
}

@Composable
fun TrackList(
    tracks: List<Track>,
    bottomPadding: PaddingValues,
    playlistId: Long? = null,
    showPlayAll: Boolean = false,
) {
    val playback = LocalPlayback.current
    LazyColumn(Modifier.fillMaxSize(), contentPadding = bottomPadding) {
        if (showPlayAll && tracks.isNotEmpty()) item(key = "play-all") { PlayAllRow(tracks) }
        itemsIndexed(
            tracks,
            key = { index, track -> if (playlistId != null) "$index-${track.id}" else track.id },
        ) { index, track ->
            TrackRow(track, playlistId) { playback.play(tracks, index) }
        }
    }
}

@Composable
fun TrackRow(track: Track, playlistId: Long? = null, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(start = 20.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val artwork by rememberArtwork(track.art, sizePx = 144)
        Artwork(artwork, RoundedCornerShape(14.dp), Modifier.size(48.dp))
        TwoLines(
            track.title,
            track.artist ?: "Artista desconhecido",
            Modifier.weight(1f).padding(start = 14.dp),
        )
        TrackMenuButton(track, playlistId)
    }
}

@Composable
private fun TrackMenuButton(track: Track, playlistId: Long?) {
    val playback = LocalPlayback.current
    val viewModel = LocalLibrary.current
    var menu by remember { mutableStateOf(false) }
    var pickPlaylist by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf(false) }
    var lookingUp by remember { mutableStateOf(false) }

    Box {
        ActionIcon(R.drawable.ic_more, "Opções de ${track.title}") { menu = true }
        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
            val library by viewModel.library.collectAsStateWithLifecycle()
            val favorite = library?.favoriteIds?.contains(track.id) == true

            @Composable
            fun option(text: String, action: () -> Unit) = DropdownMenuItem(
                text = { Text(text) },
                onClick = {
                    menu = false
                    action()
                },
            )

            option("Tocar a seguir") { playback.playNext(track) }
            option("Adicionar à fila") { playback.addToQueue(listOf(track)) }
            option(if (favorite) "Remover das favoritas" else "Adicionar às favoritas") {
                viewModel.toggleFavorite(track.id)
            }
            option("Adicionar à playlist…") { pickPlaylist = true }
            if (playlistId != null) {
                option("Remover desta playlist") { viewModel.removeFromPlaylist(playlistId, track.id) }
            }
            option("Buscar informações online") { lookingUp = true }
            option("Editar informações") { editing = true }
        }
    }

    if (pickPlaylist) AddToPlaylistDialog(listOf(track.id)) { pickPlaylist = false }
    if (editing) EditTrackDialog(track) { editing = false }
    if (lookingUp) LookupDialog(track) { lookingUp = false }
}

@Composable
fun AddToPlaylistDialog(trackIds: List<Long>, onDismiss: () -> Unit) {
    val viewModel = LocalLibrary.current
    val library by viewModel.library.collectAsStateWithLifecycle()
    var name by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Adicionar à playlist") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                library?.playlists.orEmpty().forEach { playlist ->
                    Text(
                        playlist.name,
                        Modifier
                            .fillMaxWidth()
                            .clickable {
                                viewModel.addToPlaylist(playlist.id, trackIds)
                                onDismiss()
                            }
                            .padding(vertical = 12.dp),
                    )
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nova playlist") },
                    singleLine = true,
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
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(value = text, onValueChange = { text = it }, singleLine = true)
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

@Composable
fun GroupList(groups: List<Group>, bottomPadding: PaddingValues, onOpen: (Group) -> Unit) {
    LazyColumn(Modifier.fillMaxSize(), contentPadding = bottomPadding) {
        items(groups, key = { it.key }) { group ->
            GroupRow(group) { onOpen(group) }
        }
    }
}

@Composable
fun GroupRow(group: Group, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val artwork by rememberArtwork(group.tracks.first().art, sizePx = 144)
        Artwork(artwork, RoundedCornerShape(14.dp), Modifier.size(48.dp))
        TwoLines(group.name, group.subtitle, Modifier.weight(1f).padding(start = 14.dp))
    }
}

@Composable
fun AlbumGrid(albums: List<Group>, bottomPadding: PaddingValues, onOpen: (Group) -> Unit) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(150.dp),
        modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
        contentPadding = bottomPadding,
    ) {
        items(albums, key = { it.key }) { album ->
            Column(Modifier.clickable { onOpen(album) }.padding(6.dp)) {
                val artwork by rememberArtwork(album.tracks.first().art, sizePx = 400)
                Artwork(artwork, RoundedCornerShape(24.dp), Modifier.fillMaxWidth().aspectRatio(1f))
                TwoLines(album.name, album.subtitle, Modifier.padding(top = 8.dp))
            }
        }
    }
}
