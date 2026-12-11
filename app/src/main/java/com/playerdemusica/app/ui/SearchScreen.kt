package com.playerdemusica.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.playerdemusica.app.R
import com.playerdemusica.app.data.Library
import com.playerdemusica.app.data.search

@Composable
fun SearchScreen(library: Library, bottomPadding: PaddingValues, onClose: () -> Unit) {
    val playback = LocalPlayback.current
    var query by rememberSaveable { mutableStateOf("") }
    var openKey by rememberSaveable { mutableStateOf<String?>(null) }
    val results = remember(library, query) { library.search(query) }

    val open = when {
        openKey?.startsWith("a:") == true -> library.albums.find { "a:${it.key}" == openKey }
        openKey?.startsWith("r:") == true -> library.artists.find { "r:${it.key}" == openKey }
        else -> null
    }
    if (open != null) {
        BackHandler { openKey = null }
        Column(Modifier.fillMaxSize()) {
            Header(open.name, onBack = { openKey = null })
            TrackList(open.tracks, bottomPadding, showPlayAll = true)
        }
        return
    }

    BackHandler(onBack = onClose)
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(start = 4.dp, end = 12.dp, top = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ActionIcon(R.drawable.ic_back, "Voltar", onClick = onClose)
            TextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.weight(1f).focusRequester(focus),
                placeholder = { Text("Músicas, álbuns, artistas") },
                singleLine = true,
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                ),
            )
            if (query.isNotEmpty()) ActionIcon(R.drawable.ic_close, "Limpar") { query = "" }
        }

        LazyColumn(Modifier.fillMaxSize(), contentPadding = bottomPadding) {
            if (query.isNotBlank() && results.isEmpty) {
                item { Text("Nada encontrado.", Modifier.padding(20.dp)) }
            }
            if (results.artists.isNotEmpty()) {
                item { SectionTitle("Artistas") }
                items(results.artists, key = { "r:${it.key}" }) { group ->
                    GroupRow(group) { openKey = "r:${group.key}" }
                }
            }
            if (results.albums.isNotEmpty()) {
                item { SectionTitle("Álbuns") }
                items(results.albums, key = { "a:${it.key}" }) { group ->
                    GroupRow(group) { openKey = "a:${group.key}" }
                }
            }
            if (results.songs.isNotEmpty()) {
                item { SectionTitle("Músicas") }
                itemsIndexed(results.songs, key = { _, track -> "s:${track.id}" }) { index, track ->
                    TrackRow(track) { playback.play(results.songs, index) }
                }
            }
        }
    }
}
