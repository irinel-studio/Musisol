package com.playerdemusica.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.playerdemusica.app.data.Group
import com.playerdemusica.app.data.Library
import com.playerdemusica.app.data.Track

private enum class Tab(val label: String) {
    Songs("Músicas"),
    Recent("Recentes"),
    Albums("Álbuns"),
    Artists("Artistas"),
    Folders("Pastas"),
    Genres("Gêneros"),
}

@Composable
fun LibraryScreen(
    library: Library,
    viewModel: LibraryViewModel,
    onPlay: (List<Track>, Int) -> Unit,
) {
    var tab by rememberSaveable { mutableStateOf(Tab.Songs) }
    var openKey by rememberSaveable { mutableStateOf<String?>(null) }
    var showSettings by rememberSaveable { mutableStateOf(false) }

    if (showSettings) {
        BackHandler { showSettings = false }
        SettingsScreen(library, viewModel, onBack = { showSettings = false })
        return
    }

    val groups = when (tab) {
        Tab.Songs, Tab.Recent -> null
        Tab.Albums -> library.albums
        Tab.Artists -> library.artists
        Tab.Folders -> library.folders
        Tab.Genres -> library.genres
    }
    val open = groups?.find { it.key == openKey }

    Column(Modifier.fillMaxSize()) {
        if (open != null) {
            BackHandler { openKey = null }
            Header(open.name, "Voltar") { openKey = null }
            TrackList(open.tracks, onPlay)
            return@Column
        }

        Header("Biblioteca", "Ajustes") { showSettings = true }
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(Tab.entries) { entry ->
                FilterChip(
                    selected = entry == tab,
                    onClick = {
                        tab = entry
                        openKey = null
                    },
                    label = { Text(entry.label) },
                )
            }
        }

        when {
            library.songs.isEmpty() ->
                Text("Nenhuma música visível. Confira os ajustes.", Modifier.padding(20.dp))

            groups != null -> GroupList(groups) { openKey = it.key }
            tab == Tab.Recent -> TrackList(library.recent, onPlay)
            else -> TrackList(library.songs, onPlay)
        }
    }
}

@Composable
fun Header(title: String, action: String, onAction: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            title,
            Modifier.weight(1f),
            style = MaterialTheme.typography.headlineSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        TextButton(onClick = onAction) { Text(action) }
    }
}

@Composable
private fun TrackList(tracks: List<Track>, onPlay: (List<Track>, Int) -> Unit) {
    LazyColumn(Modifier.fillMaxSize()) {
        itemsIndexed(tracks, key = { _, track -> track.id }) { index, track ->
            TwoLines(track.title, track.artist ?: "Artista desconhecido") {
                onPlay(tracks, index)
            }
        }
    }
}

@Composable
private fun GroupList(groups: List<Group>, onOpen: (Group) -> Unit) {
    LazyColumn(Modifier.fillMaxSize()) {
        items(groups, key = { it.key }) { group ->
            TwoLines(group.name, group.subtitle) { onOpen(group) }
        }
    }
}

@Composable
private fun TwoLines(title: String, subtitle: String, onClick: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 12.dp),
    ) {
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
