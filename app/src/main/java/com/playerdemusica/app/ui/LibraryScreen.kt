package com.playerdemusica.app.ui

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.playerdemusica.app.R
import com.playerdemusica.app.data.Library

/** Destinos da barra inferior. */
enum class Section(val label: String, @DrawableRes val icon: Int) {
    Songs("Músicas", R.drawable.ic_note),
    Albums("Álbuns", R.drawable.ic_album),
    Artists("Artistas", R.drawable.ic_person),
    Playlists("Playlists", R.drawable.ic_playlist),
    Explore("Pastas", R.drawable.ic_folder),
}

@Composable
fun LibraryScreen(
    library: Library,
    section: Section,
    bottomPadding: PaddingValues,
    onSearch: () -> Unit,
    onSettings: () -> Unit,
) {
    val playback = LocalPlayback.current
    var openKey by rememberSaveable(section) { mutableStateOf<String?>(null) }
    var onlyRecent by rememberSaveable { mutableStateOf(false) }
    var byGenre by rememberSaveable { mutableStateOf(false) }

    val groups = when (section) {
        Section.Albums -> library.albums
        Section.Artists -> library.artists
        Section.Explore -> if (byGenre) library.genres else library.folders
        else -> null
    }
    val open = groups?.find { it.key == openKey }

    Column(Modifier.fillMaxSize()) {
        if (open != null) {
            BackHandler { openKey = null }
            Header(open.name, onBack = { openKey = null })
            TrackList(open.tracks, bottomPadding, showPlayAll = true)
            return@Column
        }

        Header(section.label) {
            ActionIcon(R.drawable.ic_search, "Buscar", onClick = onSearch)
            if (section == Section.Songs) {
                ActionIcon(R.drawable.ic_shuffle, "Tocar tudo em ordem aleatória") {
                    playback.shuffle(library.songs)
                }
            }
            ActionIcon(R.drawable.ic_tune, "Ajustes", onClick = onSettings)
        }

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

            else -> TrackList(if (onlyRecent) library.recent else library.songs, bottomPadding)
        }
    }
}

@Composable
private fun Choice(first: String, second: String, secondSelected: Boolean, onSelect: (Boolean) -> Unit) {
    Row(
        Modifier.padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        FilterChip(selected = !secondSelected, onClick = { onSelect(false) }, label = { Text(first) })
        FilterChip(selected = secondSelected, onClick = { onSelect(true) }, label = { Text(second) })
    }
}
