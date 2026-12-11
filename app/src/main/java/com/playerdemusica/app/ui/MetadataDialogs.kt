package com.playerdemusica.app.ui

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.playerdemusica.app.data.Track
import com.playerdemusica.app.data.meta.Candidate
import com.playerdemusica.app.data.meta.Http
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val SOURCE_NAMES = mapOf(
    "deezer" to "Deezer",
    "itunes" to "iTunes",
    "musicbrainz" to "MusicBrainz",
)

@Composable
private fun WriteToFileOption(checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .pressable({ onChange(!checked) }, label = "Gravar também no arquivo", role = null, pressedScale = 0.98f),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = checked, onCheckedChange = onChange)
        Column(Modifier.weight(1f)) {
            Text("Gravar também no arquivo")
            Text(
                "Sem isso, a correção fica só no app. O Android pede confirmação.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun LookupDialog(track: Track, onDismiss: () -> Unit) {
    val viewModel = LocalLibrary.current
    var writeToFile by remember { mutableStateOf(false) }
    val results by produceState<List<Candidate>?>(null, track.id) {
        value = viewModel.searchOnline(track)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Informações online") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    "Toque na opção certa para \"${track.title}\".",
                    style = MaterialTheme.typography.bodySmall,
                )
                val list = results
                when {
                    list == null -> Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }

                    list.isEmpty() -> Text(
                        "Nada encontrado. Verifique a internet ou corrija o nome em \"Editar informações\".",
                        Modifier.padding(vertical = 16.dp),
                    )

                    else -> list.forEach { candidate ->
                        CandidateRow(candidate) {
                            viewModel.applyCandidate(track, candidate, writeToFile)
                            onDismiss()
                        }
                    }
                }
                WriteToFileOption(writeToFile) { writeToFile = it }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Fechar") } },
    )
}

@Composable
private fun CandidateRow(candidate: Candidate, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .pressable(onClick, label = "Usar ${candidate.title}", role = null, pressedScale = 0.98f)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val cover by rememberRemoteImage(candidate.coverUrl)
        Artwork(cover, RoundedCornerShape(10.dp), Modifier.size(56.dp))
        Column(Modifier.weight(1f).padding(start = 12.dp)) {
            Text(
                candidate.title,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                listOfNotNull(candidate.artist, candidate.album, candidate.year?.toString()).joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                (SOURCE_NAMES[candidate.source] ?: candidate.source) +
                    if (candidate.confident) " · combina bem" else "",
                style = MaterialTheme.typography.labelSmall,
                color = if (candidate.confident) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Miniatura baixada da internet, só para a lista de sugestões. */
@Composable
private fun rememberRemoteImage(url: String?) = produceState<Bitmap?>(null, url) {
    value = url?.let {
        runCatching { Http.get(it, accept = "image/*") }.getOrNull()
            ?.let { bytes -> withContext(Dispatchers.Default) { decode(bytes, 168) } }
    }
}

@Composable
fun EditTrackDialog(track: Track, onDismiss: () -> Unit) {
    val viewModel = LocalLibrary.current
    var title by remember { mutableStateOf(track.title) }
    var artist by remember { mutableStateOf(track.artist.orEmpty()) }
    var album by remember { mutableStateOf(track.album.orEmpty()) }
    var genre by remember { mutableStateOf(track.genre.orEmpty()) }
    var year by remember { mutableStateOf(track.year.takeIf { it > 0 }?.toString().orEmpty()) }
    var cover by remember { mutableStateOf<Uri?>(null) }
    var writeToFile by remember { mutableStateOf(false) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) cover = uri
    }
    val currentArt by rememberArtwork(track.art, sizePx = 300)
    val pickedArt by rememberArtwork(cover?.let { ArtSource(it, isImage = true) }, sizePx = 300)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Editar informações") },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Artwork(pickedArt ?: currentArt, RoundedCornerShape(16.dp), Modifier.size(88.dp))
                    TextButton(
                        onClick = {
                            picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                    ) { Text("Trocar capa") }
                }
                Field("Título", title) { title = it }
                Field("Artista", artist) { artist = it }
                Field("Álbum", album) { album = it }
                Field("Gênero", genre) { genre = it }
                Field("Ano", year, KeyboardType.Number) { year = it.filter(Char::isDigit).take(4) }
                WriteToFileOption(writeToFile) { writeToFile = it }
                TextButton(
                    onClick = {
                        viewModel.clearEdit(track)
                        onDismiss()
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                ) { Text("Desfazer correções do app") }
            }
        },
        confirmButton = {
            TextButton(
                enabled = title.isNotBlank(),
                onClick = {
                    viewModel.saveEdit(
                        track = track,
                        title = title.trim(),
                        artist = artist.trim().ifEmpty { null },
                        album = album.trim().ifEmpty { null },
                        genre = genre.trim().ifEmpty { null },
                        year = year.toIntOrNull(),
                        cover = cover,
                        writeToFile = writeToFile,
                    )
                    onDismiss()
                },
            ) { Text("Salvar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}

@Composable
private fun Field(
    label: String,
    value: String,
    keyboard: KeyboardType = KeyboardType.Text,
    onChange: (String) -> Unit,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = keyboard),
        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
    )
}
