package com.playerdemusica.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.playerdemusica.app.R
import com.playerdemusica.app.data.Library

private val DURATIONS = listOf(0, 15, 30, 60)

@Composable
fun SettingsScreen(
    library: Library,
    viewModel: LibraryViewModel,
    bottomPadding: PaddingValues,
    onBack: () -> Unit,
) {
    val filters = library.filters

    Column(Modifier.fillMaxSize()) {
        Header("Ajustes", R.drawable.ic_back, "Voltar", onBack)
        LazyColumn(Modifier.fillMaxSize(), contentPadding = bottomPadding) {
            item {
                Column(Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
                    Text("Ignorar áudios menores que")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DURATIONS.forEach { seconds ->
                            FilterChip(
                                selected = filters.minSeconds == seconds,
                                onClick = { viewModel.setMinSeconds(seconds) },
                                label = { Text(if (seconds == 0) "Nada" else "${seconds}s") },
                            )
                        }
                    }
                }
            }
            item {
                SwitchRow(
                    label = "Ocultar WhatsApp, Telegram e gravações",
                    checked = filters.hideVoiceFolders,
                    onChange = viewModel::setHideVoiceFolders,
                )
            }
            item {
                Text(
                    "Pastas exibidas",
                    Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                    style = MaterialTheme.typography.titleMedium,
                )
            }
            items(library.allFolders, key = { it }) { folder ->
                SwitchRow(
                    label = folder.ifEmpty { "Armazenamento" },
                    checked = folder !in filters.hiddenFolders,
                    onChange = { shown -> viewModel.setFolderHidden(folder, !shown) },
                )
            }
        }
    }
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, Modifier.weight(1f).padding(end = 12.dp))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
