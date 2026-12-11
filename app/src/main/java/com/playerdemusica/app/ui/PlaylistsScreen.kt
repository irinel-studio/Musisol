package com.playerdemusica.app.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.playerdemusica.app.R
import com.playerdemusica.app.data.Group
import com.playerdemusica.app.data.Library
import com.playerdemusica.app.data.Track
import com.playerdemusica.app.data.countLabel

private data class ListEntry(
    val key: String,
    val name: String,
    val tracks: List<Track>,
    val playlistId: Long? = null,
    @DrawableRes val icon: Int = R.drawable.ic_playlist,
    val colors: List<Color> = emptyList(),
)

@Composable
fun PlaylistsScreen(library: Library, bottomPadding: PaddingValues, onSearch: () -> Unit) {
    val viewModel = LocalLibrary.current
    var openKey by rememberSaveable { mutableStateOf<String?>(null) }
    var creating by remember { mutableStateOf(false) }
    val importer = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) viewModel.importPlaylist(uri)
    }

    val smart = listOf(
        ListEntry("favorites", "Favoritas", library.favorites, icon = R.drawable.ic_heart, colors = listOf(Color(0xFFFF6B9A), Color(0xFFB24BF3))),
        ListEntry("top", "Mais tocadas", library.mostPlayed, icon = R.drawable.ic_equalizer, colors = listOf(Color(0xFFFFB547), Color(0xFFFF6A3D))),
        ListEntry("recent", "Recentes", library.recent, icon = R.drawable.ic_add, colors = listOf(Color(0xFF4DD4FF), Color(0xFF4B6BFB))),
    )
    val mine = library.playlists.map { ListEntry("p${it.id}", it.name, it.tracks, it.id) }

    val open = (smart + mine).find { it.key == openKey }
    if (open != null) {
        BackHandler { openKey = null }
        PlaylistDetail(open, bottomPadding) { openKey = null }
        return
    }

    val entering = rememberEntering()
    LazyColumn(Modifier.fillMaxSize(), contentPadding = bottomPadding) {
        item(key = "title") {
            LargeTitle("Playlists", subtitle = "${library.playlists.size} suas") {
                GlassIconButton(R.drawable.ic_search, "Buscar", onClick = onSearch)
                GlassIconButton(R.drawable.ic_add, "Nova playlist") { creating = true }
            }
        }
        item(key = "smart") {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                smart.forEachIndexed { index, entry ->
                    SmartTile(entry, Modifier.weight(1f).enter(index, entering)) { openKey = entry.key }
                }
            }
        }
        item(key = "import") {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                PillButton("Nova playlist", R.drawable.ic_add, Modifier.weight(1f), primary = false) { creating = true }
                PillButton("Importar .m3u", R.drawable.ic_folder, Modifier.weight(1f), primary = false) {
                    importer.launch(arrayOf("*/*"))
                }
            }
        }
        item(key = "mine-title") { SectionTitle("Suas playlists") }
        if (mine.isEmpty()) {
            item(key = "empty") {
                ListEmptyState(
                    icon = R.drawable.ic_playlist,
                    title = "Nenhuma playlist ainda",
                    message = "Crie uma playlist ou use \"Adicionar à playlist\" no menu de uma música.",
                    modifier = Modifier.fillMaxWidth(),
                    action = "Nova playlist",
                    actionIcon = R.drawable.ic_add,
                    onAction = { creating = true },
                )
            }
        }
        itemsIndexed(mine, key = { _, entry -> entry.key }) { index, entry ->
            GroupRow(
                Group(entry.key, entry.name, countLabel(entry.tracks.size), entry.tracks),
                modifier = Modifier.enter(index + 3, entering && index < 10),
            ) { openKey = entry.key }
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
private fun SmartTile(entry: ListEntry, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier
            .height(124.dp)
            .frost(RoundedCornerShape(Radii.card))
            .pressable(onClick, label = "Abrir ${entry.name}", pressedScale = 0.95f)
            .padding(12.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Box(
            Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(Radii.row))
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(painterResource(entry.icon), contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
        }
        Column {
            Text(entry.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                countLabel(entry.tracks.size),
                style = MaterialTheme.typography.labelMedium.merge(Tabular),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun PlaylistDetail(entry: ListEntry, bottomPadding: PaddingValues, onBack: () -> Unit) {
    val viewModel = LocalLibrary.current
    var menu by remember { mutableStateOf(false) }
    var renaming by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf(false) }
    val exporter = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("audio/x-mpegurl"),
    ) { uri ->
        if (uri != null && entry.playlistId != null) viewModel.exportPlaylist(entry.playlistId, uri)
    }

    CollectionScreen(
        title = entry.name,
        subtitle = if (entry.playlistId == null) "Lista automática · ${countLabel(entry.tracks.size)}" else countLabel(entry.tracks.size),
        tracks = entry.tracks,
        bottomPadding = bottomPadding,
        onBack = onBack,
        playlistId = entry.playlistId,
        empty = "Nenhuma música aqui ainda.\nUse \"Adicionar à playlist\" no menu de uma música.",
        menu = if (entry.playlistId == null) {
            null
        } else {
            {
                Box {
                    GlassIconButton(R.drawable.ic_more, "Opções da playlist") { menu = true }
                    DropdownMenu(
                        expanded = menu,
                        onDismissRequest = { menu = false },
                        shape = RoundedCornerShape(Radii.card),
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    ) {
                        DropdownMenuItem(
                            text = { Text("Renomear") },
                            leadingIcon = { Icon(painterResource(R.drawable.ic_edit), null, Modifier.size(20.dp)) },
                            onClick = {
                                menu = false
                                renaming = true
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("Exportar .m3u") },
                            leadingIcon = { Icon(painterResource(R.drawable.ic_folder), null, Modifier.size(20.dp)) },
                            onClick = {
                                menu = false
                                exporter.launch("${entry.name}.m3u")
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("Excluir") },
                            leadingIcon = { Icon(painterResource(R.drawable.ic_close), null, Modifier.size(20.dp)) },
                            onClick = {
                                menu = false
                                deleting = true
                            },
                        )
                    }
                }
            }
        },
    )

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
            shape = RoundedCornerShape(Radii.bar),
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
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
