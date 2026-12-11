package com.playerdemusica.app.ui

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.playerdemusica.app.R
import com.playerdemusica.app.data.Library
import com.playerdemusica.app.data.countLabel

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
    var songsTab by rememberSaveable { mutableIntStateOf(0) }
    var exploreTab by rememberSaveable { mutableIntStateOf(0) }

    val groups = when (section) {
        Section.Albums -> library.albums
        Section.Artists -> library.artists
        Section.Explore -> if (exploreTab == 1) library.genres else library.folders
        else -> null
    }
    val open = groups?.find { it.key == openKey }
    if (open != null) {
        BackHandler { openKey = null }
        CollectionScreen(
            title = open.name,
            subtitle = open.subtitle,
            tracks = open.tracks,
            bottomPadding = bottomPadding,
            onBack = { openKey = null },
            round = section == Section.Artists,
        )
        return
    }

    Column(Modifier.fillMaxSize()) {
        LargeTitle(
            title = section.label,
            subtitle = when (section) {
                Section.Albums -> "${library.albums.size} álbuns"
                Section.Artists -> "${library.artists.size} artistas"
                Section.Explore -> "${library.folders.size} pastas"
                else -> countLabel(library.songs.size)
            },
        ) {
            GlassIconButton(R.drawable.ic_search, "Buscar", onClick = onSearch)
            if (section == Section.Songs) {
                GlassIconButton(R.drawable.ic_shuffle, "Tocar tudo em ordem aleatória") {
                    playback.shuffle(library.songs)
                }
            }
            GlassIconButton(R.drawable.ic_tune, "Ajustes", onClick = onSettings)
        }

        when (section) {
            Section.Songs -> Segmented(
                listOf("Todas", "Recentes"),
                songsTab,
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
            ) { songsTab = it }

            Section.Explore -> Segmented(
                listOf("Pastas", "Gêneros"),
                exploreTab,
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
            ) {
                exploreTab = it
                openKey = null
            }

            else -> Unit
        }

        if (library.songs.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                Text(
                    "Nenhuma música visível.\nConfira os filtros em Ajustes.",
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            return@Column
        }

        val tab = when (section) {
            Section.Songs -> songsTab
            Section.Explore -> exploreTab
            else -> 0
        }
        AnimatedContent(
            targetState = tab,
            transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(120)) },
            label = "tab",
            modifier = Modifier.padding(top = 8.dp),
        ) { current ->
            when (section) {
                Section.Albums -> AlbumGrid(library.albums, bottomPadding) { openKey = it.key }
                Section.Artists -> GroupList(library.artists, bottomPadding, round = true) { openKey = it.key }
                Section.Explore -> GroupList(
                    if (current == 1) library.genres else library.folders,
                    bottomPadding,
                ) { openKey = it.key }
                else -> TrackList(if (current == 1) library.recent else library.songs, bottomPadding)
            }
        }
    }
}
