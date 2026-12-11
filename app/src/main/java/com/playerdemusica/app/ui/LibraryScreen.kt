package com.playerdemusica.app.ui

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.playerdemusica.app.R
import com.playerdemusica.app.data.Group
import com.playerdemusica.app.data.Library
import com.playerdemusica.app.data.Track

/** Destinos da barra inferior. */
enum class Section(val label: String, @DrawableRes val icon: Int) {
    Songs("Músicas", R.drawable.ic_note),
    Albums("Álbuns", R.drawable.ic_album),
    Artists("Artistas", R.drawable.ic_person),
    Explore("Explorar", R.drawable.ic_folder),
}

@Composable
fun LibraryScreen(
    library: Library,
    section: Section,
    viewModel: LibraryViewModel,
    onPlay: (List<Track>, Int) -> Unit,
    bottomPadding: PaddingValues,
) {
    var openKey by rememberSaveable(section) { mutableStateOf<String?>(null) }
    var showSettings by rememberSaveable(section) { mutableStateOf(false) }
    var onlyRecent by rememberSaveable { mutableStateOf(false) }
    var byGenre by rememberSaveable { mutableStateOf(false) }

    if (showSettings) {
        BackHandler { showSettings = false }
        SettingsScreen(library, viewModel, bottomPadding) { showSettings = false }
        return
    }

    val groups = when (section) {
        Section.Songs -> null
        Section.Albums -> library.albums
        Section.Artists -> library.artists
        Section.Explore -> if (byGenre) library.genres else library.folders
    }
    val open = groups?.find { it.key == openKey }

    Column(Modifier.fillMaxSize()) {
        if (open != null) {
            BackHandler { openKey = null }
            Header(open.name, R.drawable.ic_back, "Voltar") { openKey = null }
            TrackList(open.tracks, onPlay, bottomPadding)
            return@Column
        }

        Header(section.label, R.drawable.ic_tune, "Ajustes") { showSettings = true }

        when (section) {
            Section.Songs -> Choice("Todas", "Recentes", onlyRecent) { onlyRecent = it }
            Section.Explore -> Choice("Pastas", "Gêneros", byGenre) {
                byGenre = it
                openKey = null
            }
            else -> Unit
        }

        when {
            library.songs.isEmpty() ->
                Text("Nenhuma música visível. Confira os ajustes.", Modifier.padding(20.dp))

            section == Section.Albums ->
                AlbumGrid(library.albums, bottomPadding) { openKey = it.key }

            groups != null -> GroupList(groups, bottomPadding) { openKey = it.key }

            else -> TrackList(
                if (onlyRecent) library.recent else library.songs,
                onPlay,
                bottomPadding,
            )
        }
    }
}

@Composable
private fun Choice(first: String, second: String, secondSelected: Boolean, onSelect: (Boolean) -> Unit) {
    Row(
        Modifier.padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        FilterChip(!secondSelected, { onSelect(false) }, label = { Text(first) })
        FilterChip(secondSelected, { onSelect(true) }, label = { Text(second) })
    }
}

@Composable
fun Header(title: String, @DrawableRes icon: Int, action: String, onAction: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 12.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            title,
            Modifier.weight(1f),
            style = MaterialTheme.typography.headlineMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        IconButton(onClick = onAction) {
            Icon(painterResource(icon), contentDescription = action)
        }
    }
}

@Composable
private fun TrackList(
    tracks: List<Track>,
    onPlay: (List<Track>, Int) -> Unit,
    bottomPadding: PaddingValues,
) {
    LazyColumn(Modifier.fillMaxSize(), contentPadding = bottomPadding) {
        itemsIndexed(tracks, key = { _, track -> track.id }) { index, track ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable { onPlay(tracks, index) }
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val artwork by rememberArtwork(track.uri, sizePx = 144)
                Artwork(artwork, RoundedCornerShape(14.dp), Modifier.size(48.dp))
                TwoLines(
                    track.title,
                    track.artist ?: "Artista desconhecido",
                    Modifier.weight(1f).padding(start = 14.dp),
                )
            }
        }
    }
}

@Composable
private fun AlbumGrid(
    albums: List<Group>,
    bottomPadding: PaddingValues,
    onOpen: (Group) -> Unit,
) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(150.dp),
        modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
        contentPadding = bottomPadding,
    ) {
        items(albums, key = { it.key }) { album ->
            Column(Modifier.clickable { onOpen(album) }.padding(6.dp)) {
                val artwork by rememberArtwork(album.tracks.first().uri, sizePx = 400)
                Artwork(artwork, RoundedCornerShape(24.dp), Modifier.fillMaxWidth().aspectRatio(1f))
                TwoLines(album.name, album.subtitle, Modifier.padding(top = 8.dp))
            }
        }
    }
}

@Composable
private fun GroupList(groups: List<Group>, bottomPadding: PaddingValues, onOpen: (Group) -> Unit) {
    LazyColumn(Modifier.fillMaxSize(), contentPadding = bottomPadding) {
        items(groups, key = { it.key }) { group ->
            TwoLines(
                group.name,
                group.subtitle,
                Modifier
                    .fillMaxWidth()
                    .clickable { onOpen(group) }
                    .padding(horizontal = 20.dp, vertical = 12.dp),
            )
        }
    }
}

@Composable
private fun TwoLines(title: String, subtitle: String, modifier: Modifier) {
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
