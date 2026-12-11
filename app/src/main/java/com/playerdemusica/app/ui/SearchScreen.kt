package com.playerdemusica.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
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
        CollectionScreen(
            title = open.name,
            subtitle = open.subtitle,
            tracks = open.tracks,
            bottomPadding = bottomPadding,
            onBack = { openKey = null },
            round = openKey?.startsWith("r:") == true,
        )
        return
    }

    BackHandler(onBack = onClose)
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GlassIconButton(R.drawable.ic_back, "Voltar", onClick = onClose)
            Spacer(Modifier.width(10.dp))
            Row(
                Modifier
                    .weight(1f)
                    .height(48.dp)
                    .frost(RoundedCornerShape(Radii.pill))
                    .padding(start = 16.dp, end = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    painterResource(R.drawable.ic_search),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(10.dp))
                BasicTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
                    cursorBrush = SolidColor(LocalArtColors.current.accent),
                    modifier = Modifier.weight(1f).focusRequester(focus),
                    decorationBox = { field ->
                        if (query.isEmpty()) {
                            Text(
                                "Músicas, álbuns, artistas",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        field()
                    },
                )
                if (query.isNotEmpty()) {
                    PlainIconButton(R.drawable.ic_close, "Limpar", size = 40.dp, iconSize = 18.dp) { query = "" }
                }
            }
        }

        LazyColumn(Modifier.fillMaxSize(), contentPadding = bottomPadding) {
            if (query.isBlank()) {
                item {
                    Text(
                        "Busque por nome, artista ou álbum.\nAcentos e maiúsculas não importam.",
                        Modifier.fillMaxWidth().padding(40.dp),
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else if (results.isEmpty) {
                item {
                    Text(
                        "Nada encontrado para \"$query\".",
                        Modifier.fillMaxWidth().padding(40.dp),
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (results.artists.isNotEmpty()) {
                item { SectionTitle("Artistas") }
                items(results.artists, key = { "r:${it.key}" }) { group ->
                    GroupRow(group, round = true) { openKey = "r:${group.key}" }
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
