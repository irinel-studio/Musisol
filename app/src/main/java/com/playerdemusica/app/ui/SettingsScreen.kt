package com.playerdemusica.app.ui

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.playerdemusica.app.R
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
    val accent = LocalArtColors.current.accent

    val lyricsFolder = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) viewModel.setLyricsFolder(uri)
    }

    Column(
        Modifier
            .fillMaxSize()
            .fluidBackground(LocalArtColors.current, MaterialTheme.colorScheme.background, LocalMotion.current)
            .pointerInput(Unit) { detectTapGestures {} }
            .safeDrawingPadding(),
    ) {
        Header("Ajustes", onBack = onBack)
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 40.dp)) {
            item { GroupLabel("Visual") }
            item {
                GlassCard {
                    Column {
                        Chips("Tema", ThemeMode.entries, prefs.theme, { it.label }, viewModel::setTheme)
                        Hairline()
                        Chips("Efeitos reativos ao som", Effects.entries, prefs.effects, { it.label }, viewModel::setEffects)
                        Hairline()
                        var delay by remember(prefs.visualizerDelayMs) { mutableFloatStateOf(prefs.visualizerDelayMs.toFloat()) }
                        Column(Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                            Row {
                                Text("Atraso do visualizador", Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                                Text(
                                    "${delay.toInt()} ms",
                                    style = MaterialTheme.typography.labelLarge.merge(Tabular),
                                    color = accent,
                                )
                            }
                            Note("Aumente se as ondas chegarem antes do som (comum no Bluetooth).")
                            Slider(
                                value = delay,
                                onValueChange = { delay = it },
                                valueRange = 0f..1000f,
                                steps = 19,
                                onValueChangeFinished = { viewModel.setVisualizerDelay(delay.toInt()) },
                                colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent),
                            )
                        }
                    }
                }
            }

            item { GroupLabel("Som") }
            item {
                GlassCard {
                    Column {
                        ActionRow(R.drawable.ic_equalizer, "Equalizador", "Presets e ajuste por banda", onOpenEqualizer)
                        Hairline()
                        Chips(
                            "Transição suave entre músicas",
                            FADES,
                            prefs.fadeSeconds,
                            { if (it == 0) "Desligada" else "${it}s" },
                            viewModel::setFadeSeconds,
                        )
                    }
                }
            }

            item { GroupLabel("Informações e capas") }
            item {
                GlassCard {
                    Column {
                        if (progress.running) {
                            Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                                Text(
                                    "Buscando ${progress.done} de ${progress.total} · ${progress.updated} corrigidas",
                                    style = MaterialTheme.typography.bodyLarge.merge(Tabular),
                                )
                                LinearProgressIndicator(
                                    progress = { if (progress.total == 0) 0f else progress.done.toFloat() / progress.total },
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp).clip(RoundedCornerShape(4.dp)),
                                    color = accent,
                                )
                                PillButton("Parar", R.drawable.ic_close, primary = false, onClick = viewModel::cancelLibraryLookup)
                            }
                        } else {
                            ActionRow(
                                R.drawable.ic_magic,
                                "Buscar informações da biblioteca",
                                if (progress.total > 0) {
                                    "Última busca: ${progress.updated} de ${progress.total} corrigidas"
                                } else {
                                    "Capa, nome e artista das músicas incompletas"
                                },
                                viewModel::startLibraryLookup,
                            )
                        }
                        Hairline()
                        SwitchRow("Buscar automaticamente no Wi-Fi", prefs.autoLookupOnWifi, viewModel::setAutoLookup)
                        Hairline()
                        ActionRow(
                            R.drawable.ic_edit,
                            "Gravar correções nos arquivos",
                            "Copia as correções para as tags; o Android pede confirmação",
                            viewModel::writeAllEdits,
                        )
                    }
                }
            }

            item { GroupLabel("Letras") }
            item {
                GlassCard {
                    ActionRow(
                        R.drawable.ic_lyrics,
                        if (prefs.lyricsFolder == null) "Escolher pasta de letras .lrc" else "Trocar pasta de letras .lrc",
                        "O Android só libera .lrc de uma pasta que você escolher",
                    ) { lyricsFolder.launch(null) }
                }
            }

            item { GroupLabel("Bateria") }
            item {
                GlassCard {
                    ActionRow(
                        R.drawable.ic_timer,
                        "Abrir ajustes do app",
                        "HyperOS: \"Sem restrições\" e \"Início automático\" evitam pausas em segundo plano",
                    ) {
                        context.startActivity(
                            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}"))
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                        )
                    }
                }
            }

            item { GroupLabel("Biblioteca") }
            item {
                GlassCard {
                    Column {
                        Chips("Ignorar áudios menores que", DURATIONS, filters.minSeconds, {
                            if (it == 0) "Nada" else "${it}s"
                        }, viewModel::setMinSeconds)
                        Hairline()
                        SwitchRow("Ocultar WhatsApp, Telegram e gravações", filters.hideVoiceFolders, viewModel::setHideVoiceFolders)
                    }
                }
            }
            item { GroupLabel("Pastas exibidas") }
            item {
                GlassCard {
                    Column {
                        library.allFolders.forEachIndexed { index, folder ->
                            if (index > 0) Hairline()
                            SwitchRow(
                                folder.ifEmpty { "Armazenamento" },
                                folder !in filters.hiddenFolders,
                            ) { shown -> viewModel.setFolderHidden(folder, !shown) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GroupLabel(text: String) {
    Text(
        text.uppercase(),
        Modifier.padding(start = 32.dp, top = 20.dp, bottom = 4.dp),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun Note(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun ActionRow(@DrawableRes icon: Int, title: String, subtitle: String, onClick: () -> Unit) {
    val accent = LocalArtColors.current.accent
    Row(
        Modifier
            .fillMaxWidth()
            .pressable(onClick, label = title, pressedScale = 0.98f)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(accent.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(painterResource(icon), contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
        }
        Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Note(subtitle)
        }
        Icon(
            painterResource(R.drawable.ic_back),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
            modifier = Modifier.size(16.dp).rotate(180f),
        )
    }
}

@Composable
private fun <T> Chips(
    label: String,
    options: List<T>,
    selected: T,
    name: (T) -> String,
    onSelect: (T) -> Unit,
) {
    val accent = LocalArtColors.current.accent
    Column(Modifier.padding(vertical = 10.dp)) {
        Text(label, Modifier.padding(horizontal = 16.dp), style = MaterialTheme.typography.bodyLarge)
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(options) { option ->
                val active = option == selected
                Text(
                    name(option),
                    Modifier
                        .clip(RoundedCornerShape(Radii.pill))
                        .background(if (active) accent.copy(alpha = 0.22f) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f))
                        .pressable({ onSelect(option) }, label = name(option), pressedScale = 0.92f)
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    style = MaterialTheme.typography.labelLarge,
                    color = if (active) accent else MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    val accent = LocalArtColors.current.accent
    Row(
        Modifier
            .fillMaxWidth()
            .pressable({ onChange(!checked) }, label = label, pressedScale = 0.99f)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, Modifier.weight(1f).padding(end = 12.dp), style = MaterialTheme.typography.bodyLarge)
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(checkedTrackColor = accent),
        )
    }
}
