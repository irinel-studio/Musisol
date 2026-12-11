package com.playerdemusica.app.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.playerdemusica.app.R
import com.playerdemusica.app.data.Library
import com.playerdemusica.app.data.Track
import com.playerdemusica.app.data.countLabel

private data class ListEntry(
    val key: String,
    val name: String,
    val tracks: List<Track>,
    val playlistId: Long? = null,
)

@Composable
fun PlaylistsScreen(library: Library, bottomPadding: PaddingValues, onSearch: () -> Unit) {
    val viewModel = LocalLibrary.current
    var openKey by rememberSaveable { mutableStateOf<String?>(null) }
    var creating by remember { mutableStateOf(false) }
    val importer = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) viewModel.importPlaylist(uri)
    }

    val entries = listOf(
        ListEntry("favorites", "Favoritas", library.favorites),
        ListEntry("top", "Mais tocadas", library.mostPlayed),
        ListEntry("recent", "Adicionadas recentemente", library.recent),
    ) + library.playlists.map { ListEntry("p${it.id}", it.name, it.tracks, it.id) }

    val open = entries.find { it.key == openKey }
    if (open != null) {
        PlaylistDetail(open, bottomPadding) { openKey = null }
        return
    }

    Column(Modifier.fillMaxSize()) {
        Header("Playlists") {
            ActionIcon(R.drawable.ic_search, "Buscar", onClick = onSearch)
            ActionIcon(R.drawable.ic_add, "Nova playlist") { creating = true }
        }
        TextButton(
            onClick = { importer.launch(arrayOf("*/*")) },
            modifier = Modifier.padding(horizontal = 8.dp),
        ) { Text("Importar playlist .m3u") }

        LazyColumn(Modifier.fillMaxSize(), contentPadding = bottomPadding) {
            items(entries, key = { it.key }) { entry ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable { openKey = entry.key }
                        .padding(horizontal = 20.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val artwork by rememberArtwork(entry.tracks.firstOrNull()?.art, sizePx = 144)
                    Artwork(artwork, RoundedCornerShape(14.dp), Modifier.size(48.dp))
                    TwoLines(
                        entry.name,
                        countLabel(entry.tracks.size),
                        Modifier.weight(1f).padding(start = 14.dp),
                    )
                }
            }
        }
    }

    if (creating) {
        TextInputDialog(
            title = "Nova playlist",
            initial = "",
            confirm = "Criar",
            onConfirm = { viewModel.createPlaylist(it, emptyList()) },
            onDismiss = { creating = false },
        )
    }
}

@Composable
private fun PlaylistDetail(entry: ListEntry, bottomPadding: PaddingValues, onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    val viewModel = LocalLibrary.current
    var menu by remember { mutableStateOf(false) }
    var renaming by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf(false) }
    val exporter = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("audio/x-mpegurl"),
    ) { uri ->
        if (uri != null && entry.playlistId != null) viewModel.exportPlaylist(entry.playlistId, uri)
    }

    Column(Modifier.fillMaxSize()) {
        Header(entry.name, onBack = onBack) {
            if (entry.playlistId != null) {
                Box {
                    ActionIcon(R.drawable.ic_more, "Opções da playlist") { menu = true }
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        DropdownMenuItem(
                            text = { Text("Renomear") },
                            onClick = {
                                menu = false
                                renaming = true
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("Exportar .m3u") },
                            onClick = {
                                menu = false
                                exporter.launch("${entry.name}.m3u")
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("Excluir") },
                            onClick = {
                                menu = false
                                deleting = true
                            },
                        )
                    }
                }
            }
        }
        if (entry.tracks.isEmpty()) {
            Text(
                "Nenhuma música aqui ainda. Use \"Adicionar à playlist\" no menu de uma música.",
                Modifier.padding(20.dp),
            )
        } else {
            TrackList(entry.tracks, bottomPadding, playlistId = entry.playlistId, showPlayAll = true)
        }
    }

    val id = entry.playlistId ?: return
    if (renaming) {
        TextInputDialog(
            title = "Renomear playlist",
            initial = entry.name,
            confirm = "Salvar",
            onConfirm = { viewModel.renamePlaylist(id, it) },
            onDismiss = { renaming = false },
        )
    }
    if (deleting) {
        AlertDialog(
            onDismissRequest = { deleting = false },
            title = { Text("Excluir \"${entry.name}\"?") },
            text = { Text("As músicas continuam no aparelho; só a playlist é apagada.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        deleting = false
                        onBack()
                        viewModel.deletePlaylist(id)
                    },
                ) { Text("Excluir") }
            },
            dismissButton = { TextButton(onClick = { deleting = false }) { Text("Cancelar") } },
        )
    }
}
