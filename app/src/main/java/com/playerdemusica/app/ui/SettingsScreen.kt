package com.playerdemusica.app.ui

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.playerdemusica.app.data.Effects
import com.playerdemusica.app.data.Library
import com.playerdemusica.app.data.ThemeMode

private val DURATIONS = listOf(0, 15, 30, 60)
private val FADES = listOf(0, 2, 4, 6, 8)

@Composable
fun SettingsScreen(library: Library, onBack: () -> Unit, onOpenEqualizer: () -> Unit) {
    BackHandler(onBack = onBack)
    val viewModel = LocalLibrary.current
    val context = LocalContext.current
    val prefs by viewModel.prefs.collectAsStateWithLifecycle()
    val progress by viewModel.lookupProgress.collectAsStateWithLifecycle()
    val filters = library.filters

    val lyricsFolder = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) viewModel.setLyricsFolder(uri)
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background.copy(alpha = 0.97f))
            .pointerInput(Unit) { detectTapGestures {} }
            .safeDrawingPadding(),
    ) {
        Header("Ajustes", onBack = onBack)
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 32.dp)) {
            item { SectionTitle("Visual") }
            item {
                Chips("Tema", ThemeMode.entries, prefs.theme, { it.label }, viewModel::setTheme)
            }
            item {
                Chips("Efeitos reativos ao som", Effects.entries, prefs.effects, { it.label }, viewModel::setEffects)
            }
            item {
                var delay by remember(prefs.visualizerDelayMs) { mutableFloatStateOf(prefs.visualizerDelayMs.toFloat()) }
                Column(Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                    Text("Atraso do visualizador: ${delay.toInt()} ms")
                    Note("Aumente se as ondas chegarem antes do som (comum no Bluetooth).")
                    Slider(
                        value = delay,
                        onValueChange = { delay = it },
                        valueRange = 0f..1000f,
                        steps = 19,
                        onValueChangeFinished = { viewModel.setVisualizerDelay(delay.toInt()) },
                    )
                }
            }

            item { SectionTitle("Som") }
            item {
                OutlinedButton(onClick = onOpenEqualizer, modifier = Modifier.padding(horizontal = 20.dp)) {
                    Text("Equalizador")
                }
            }
            item {
                Chips(
                    "Transição suave entre músicas",
                    FADES,
                    prefs.fadeSeconds,
                    { if (it == 0) "Desligada" else "${it}s" },
                    viewModel::setFadeSeconds,
                )
            }

            item { SectionTitle("Informações e capas") }
            item {
                Column(Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                    if (progress.running) {
                        Text("Buscando: ${progress.done} de ${progress.total} · ${progress.updated} corrigidas")
                        LinearProgressIndicator(
                            progress = { if (progress.total == 0) 0f else progress.done.toFloat() / progress.total },
                            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                        )
                        OutlinedButton(onClick = viewModel::cancelLibraryLookup) { Text("Parar") }
                    } else {
                        OutlinedButton(onClick = viewModel::startLibraryLookup) {
                            Text("Buscar informações da biblioteca")
                        }
                        Note(
                            if (progress.total > 0) {
                                "Última busca: ${progress.updated} de ${progress.total} corrigidas."
                            } else {
                                "Procura capa, nome e artista das músicas incompletas. " +
                                    "Só aplica o que combina bem; o resto fica para você revisar."
                            },
                        )
                    }
                }
            }
            item {
                SwitchRow(
                    label = "Buscar automaticamente no Wi-Fi",
                    checked = prefs.autoLookupOnWifi,
                    onChange = viewModel::setAutoLookup,
                )
            }
            item {
                Column(Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                    OutlinedButton(onClick = viewModel::writeAllEdits) { Text("Gravar correções nos arquivos") }
                    Note("Copia as correções do app para as tags das músicas. O Android pede confirmação.")
                }
            }

            item { SectionTitle("Letras") }
            item {
                Column(Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                    OutlinedButton(onClick = { lyricsFolder.launch(null) }) {
                        Text(if (prefs.lyricsFolder == null) "Escolher pasta de letras .lrc" else "Trocar pasta de letras .lrc")
                    }
                    Note("O Android só deixa o app ler arquivos .lrc de uma pasta que você liberar.")
                }
            }

            item { SectionTitle("Bateria") }
            item {
                Column(Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                    OutlinedButton(onClick = { context.startActivity(appDetails(context.packageName)) }) {
                        Text("Abrir ajustes do app")
                    }
                    Note(
                        "Na HyperOS, em \"Economia de bateria\" escolha \"Sem restrições\" e ative " +
                            "\"Início automático\" para a música não parar em segundo plano.",
                    )
                }
            }

            item { SectionTitle("Biblioteca") }
            item {
                Chips("Ignorar áudios menores que", DURATIONS, filters.minSeconds, {
                    if (it == 0) "Nada" else "${it}s"
                }, viewModel::setMinSeconds)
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
                    style = MaterialTheme.typography.titleSmall,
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

@SuppressLint("BatteryLife")
private fun appDetails(packageName: String) =
    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName"))
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

@Composable
private fun Note(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun <T> Chips(
    label: String,
    options: List<T>,
    selected: T,
    name: (T) -> String,
    onSelect: (T) -> Unit,
) {
    Column(Modifier.padding(vertical = 8.dp)) {
        Text(label, Modifier.padding(horizontal = 20.dp))
        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(options) { option ->
                FilterChip(
                    selected = option == selected,
                    onClick = { onSelect(option) },
                    label = { Text(name(option)) },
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
