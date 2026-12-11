package com.playerdemusica.app.ui

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.playerdemusica.app.R
import com.playerdemusica.app.data.Group
import com.playerdemusica.app.data.Library
import com.playerdemusica.app.data.Track
import com.playerdemusica.app.data.countLabel
import java.text.Collator

/** Destinos da barra inferior. */
enum class Section(val label: String, @DrawableRes val icon: Int) {
    Songs("Músicas", R.drawable.ic_note),
    Albums("Álbuns", R.drawable.ic_album),
    Artists("Artistas", R.drawable.ic_person),
    Playlists("Playlists", R.drawable.ic_playlist),
    Explore("Pastas", R.drawable.ic_folder),
}

/** Uma forma de ordenar. Tocar na que já está escolhida inverte a direção. */
private class SortChoice<T>(val label: String, val order: Comparator<T>)

private val collator: Collator = Collator.getInstance()

private fun textOrder(text: (Track) -> String?): Comparator<Track> =
    Comparator<Track> { a, b -> collator.compare(text(a).orEmpty(), text(b).orEmpty()) }

private val trackChoices: List<SortChoice<Track>> = listOf(
    SortChoice("Título", textOrder { it.title }),
    SortChoice("Artista", textOrder { it.artist }.then(textOrder { it.title })),
    SortChoice("Álbum", textOrder { it.album }.then(compareBy<Track> { it.trackNumber })),
    SortChoice("Data de adição", compareBy<Track> { it.dateAdded }),
    SortChoice("Duração", compareBy<Track> { it.durationMs }),
)

private val groupNameChoice = SortChoice<Group>("Nome", Comparator<Group> { a, b -> collator.compare(a.name, b.name) })
private val groupCountChoice = SortChoice<Group>("Nº de músicas", compareBy<Group> { it.tracks.size })
private val groupChoices: List<SortChoice<Group>> = listOf(groupNameChoice, groupCountChoice)
private val albumChoices: List<SortChoice<Group>> = listOf(
    groupNameChoice,
    SortChoice<Group>("Artista", Comparator<Group> { a, b -> collator.compare(a.subtitle, b.subtitle) }),
    groupCountChoice,
)

private fun <T> List<T>.sortedWithChoice(choices: List<SortChoice<T>>, index: Int, descending: Boolean): List<T> {
    val order = choices[index.coerceIn(0, choices.lastIndex)].order
    return sortedWith(if (descending) order.reversed() else order)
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
    var sortIndex by rememberSaveable(section) { mutableIntStateOf(0) }
    var descending by rememberSaveable(section) { mutableStateOf(false) }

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

    // Opções de ordenação de cada seção; a lista de rótulos mostra o que está disponível.
    val labels = when (section) {
        Section.Songs -> trackChoices.map { it.label }
        Section.Albums -> albumChoices.map { it.label }
        Section.Artists, Section.Explore -> groupChoices.map { it.label }
        Section.Playlists -> emptyList()
    }
    // "Recentes" mostra as músicas da mais nova para a mais antiga: não se ordena.
    val sortable = labels.isNotEmpty() && !(section == Section.Songs && songsTab == 1)
    val choice = sortIndex.coerceIn(0, (labels.size - 1).coerceAtLeast(0))

    val songsSorted = remember(library.songs, section, choice, descending) {
        if (section == Section.Songs) library.songs.sortedWithChoice(trackChoices, choice, descending) else library.songs
    }
    val albumsSorted = remember(library.albums, section, choice, descending) {
        if (section == Section.Albums) library.albums.sortedWithChoice(albumChoices, choice, descending) else library.albums
    }
    val artistsSorted = remember(library.artists, section, choice, descending) {
        if (section == Section.Artists) library.artists.sortedWithChoice(groupChoices, choice, descending) else library.artists
    }
    val foldersSorted = remember(library.folders, section, choice, descending) {
        if (section == Section.Explore) library.folders.sortedWithChoice(groupChoices, choice, descending) else library.folders
    }
    val genresSorted = remember(library.genres, section, choice, descending) {
        if (section == Section.Explore) library.genres.sortedWithChoice(groupChoices, choice, descending) else library.genres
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

        if (sortable) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Spacer(Modifier.weight(1f))
                SortControl(labels, choice, descending) { index ->
                    if (index == choice) {
                        descending = !descending
                    } else {
                        sortIndex = index
                        descending = false
                    }
                }
            }
        }

        if (library.songs.isEmpty()) {
            ListEmptyState(
                icon = R.drawable.ic_note,
                title = "Nenhuma música visível",
                message = "Confira a duração mínima, as pastas ocultas e os demais filtros em Ajustes.",
                modifier = Modifier.fillMaxWidth().padding(top = 24.dp),
                action = "Abrir ajustes",
                actionIcon = R.drawable.ic_tune,
                onAction = onSettings,
            )
            return@Column
        }

        val tab = when (section) {
            Section.Songs -> songsTab
            Section.Explore -> exploreTab
            else -> 0
        }
        AnimatedContent(
            targetState = tab,
            transitionSpec = {
                (fadeIn(tween(220)) + scaleIn(tween(220), initialScale = 0.98f)) togetherWith
                    (fadeOut(tween(120)) + scaleOut(tween(120), targetScale = 0.98f))
            },
            label = "tab",
            modifier = Modifier.padding(top = 8.dp),
        ) { current ->
            when (section) {
                Section.Albums -> AlbumGrid(albumsSorted, bottomPadding) { openKey = it.key }
                Section.Artists -> GroupList(artistsSorted, bottomPadding, round = true) { openKey = it.key }
                Section.Explore -> GroupList(
                    if (current == 1) genresSorted else foldersSorted,
                    bottomPadding,
                ) { openKey = it.key }
                else -> TrackList(if (current == 1) library.recent else songsSorted, bottomPadding)
            }
        }
    }
}

/** Botão com o critério atual; ao abrir, lista os critérios com o escolhido em negrito. */
@Composable
private fun SortControl(labels: List<String>, selected: Int, descending: Boolean, onSelect: (Int) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        Row(
            Modifier
                .height(40.dp)
                .frost(RoundedCornerShape(Radii.pill))
                .pressable({ expanded = true }, label = "Ordenar a lista", pressedScale = 0.95f)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "Ordenar: ${labels[selected]} ${if (descending) "↓" else "↑"}",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            shape = RoundedCornerShape(Radii.card),
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
        ) {
            DropdownMenuItem(
                text = {
                    Text(
                        "Toque no critério atual para inverter",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
                enabled = false,
                onClick = {},
            )
            labels.forEachIndexed { index, label ->
                DropdownMenuItem(
                    text = {
                        Text(
                            label,
                            fontWeight = if (index == selected) FontWeight.Bold else FontWeight.Normal,
                        )
                    },
                    onClick = {
                        expanded = false
                        onSelect(index)
                    },
                )
            }
        }
    }
}
