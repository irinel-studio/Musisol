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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.playerdemusica.app.R
import com.playerdemusica.app.data.AppPrefs
import com.playerdemusica.app.data.Effects
import com.playerdemusica.app.data.Library
import com.playerdemusica.app.data.ReduceMotion
import com.playerdemusica.app.data.ReplayGainMode
import com.playerdemusica.app.data.ThemeMode
import com.playerdemusica.app.data.meta.LookupProgress
import com.playerdemusica.app.data.searchKey
import java.util.Locale
import kotlin.math.roundToInt

private val DURATIONS = listOf(0, 15, 30, 60)
private val FADES = listOf(0, 2, 4, 6, 8)
private val SEEK_STEPS = listOf(5, 10, 15, 30)
private val PREVIOUS_STEPS = listOf(0, 3, 5, 10)
private val SPEEDS = listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 2f)

private enum class Category(val title: String, val subtitle: String, @DrawableRes val icon: Int) {
    Playback("Reprodução", "Anterior, transições, velocidade e segundo plano", R.drawable.ic_play),
    Sound("Som", "Equalizador e volume entre músicas", R.drawable.ic_equalizer),
    Headset("Fone e carro", "Retomar ao conectar e pausas do fone", R.drawable.ic_note),
    Shelf("Biblioteca", "O que aparece e como as músicas são lidas", R.drawable.ic_album),
    Look("Aparência", "Tema, efeitos e movimento", R.drawable.ic_tune),
    Privacy("Dados e privacidade", "Busca online, letras e gravações nos arquivos", R.drawable.ic_magic),
}

/** Uma opção: título, frase de efeito, palavras extras para a busca e o controle. */
private class Entry(
    val category: Category,
    val title: String,
    val description: String,
    val keywords: String,
    val control: @Composable () -> Unit,
)

@Composable
fun SettingsScreen(library: Library, onBack: () -> Unit, onOpenEqualizer: () -> Unit) {
    BackHandler(onBack = onBack)
    val viewModel = LocalLibrary.current
    val context = LocalContext.current
    val prefs by viewModel.prefs.collectAsStateWithLifecycle()
    val progress by viewModel.lookupProgress.collectAsStateWithLifecycle()
    var category by remember { mutableStateOf<Category?>(null) }
    var query by remember { mutableStateOf("") }

    // Primeiro sai da busca, depois da subtela, e só então fecha os ajustes.
    BackHandler(enabled = query.isNotEmpty() || category != null) {
        if (query.isNotEmpty()) query = "" else category = null
    }

    val lyricsFolder = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) viewModel.setLyricsFolder(uri)
    }

    val entries = settingsEntries(
        prefs = prefs,
        library = library,
        progress = progress,
        viewModel = viewModel,
        onOpenEqualizer = onOpenEqualizer,
        onPickLyricsFolder = { lyricsFolder.launch(null) },
        onOpenAppSettings = {
            context.startActivity(
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}"))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        },
    )
    val key = query.searchKey().trim()
    val results = if (key.isEmpty()) {
        emptyList()
    } else {
        entries.filter { entry ->
            listOf(entry.title, entry.description, entry.keywords, entry.category.title)
                .joinToString(" ")
                .searchKey()
                .contains(key)
        }
    }
    val selected: Category? = category
    val inCategory = selected?.let { current -> entries.filter { it.category == current } }.orEmpty()

    Column(
        Modifier
            .fillMaxSize()
            .solarBackground(LocalArtColors.current, LocalIsDark.current, LocalMotion.current)
            .pointerInput(Unit) { detectTapGestures {} }
            .safeDrawingPadding(),
    ) {
        Header(
            title = selected?.title ?: "Ajustes",
            onBack = {
                when {
                    query.isNotEmpty() -> { query = "" }
                    selected != null -> { category = null }
                    else -> onBack()
                }
            },
        )
        SearchField(query) { query = it }

        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(bottom = 40.dp)) {
            when {
                key.isNotEmpty() -> {
                    if (results.isEmpty()) {
                        item { Note("Nada encontrado para \"${query.trim()}\".", Modifier.padding(start = 32.dp, top = 20.dp)) }
                    }
                    results.forEach { entry ->
                        item {
                            GroupLabel(entry.category.title)
                            GlassCard { EntryView(entry) }
                        }
                    }
                }

                selected == null -> item {
                    GlassCard {
                        Column {
                            Category.entries.forEachIndexed { index, cat ->
                                if (index > 0) Hairline()
                                ActionRow(cat.icon, cat.title, cat.subtitle) { category = cat }
                            }
                        }
                    }
                }

                else -> {
                    item { Note(selected.subtitle, Modifier.padding(start = 32.dp, top = 12.dp)) }
                    item {
                        GlassCard {
                            Column {
                                inCategory.forEachIndexed { index, entry ->
                                    if (index > 0) Hairline()
                                    EntryView(entry)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Todas as opções, com o controle de cada uma. A ordem aqui é a ordem na tela. */
private fun settingsEntries(
    prefs: AppPrefs,
    library: Library,
    progress: LookupProgress,
    viewModel: LibraryViewModel,
    onOpenEqualizer: () -> Unit,
    onPickLyricsFolder: () -> Unit,
    onOpenAppSettings: () -> Unit,
): List<Entry> = listOf(
    // Reprodução
    Entry(
        Category.Playback,
        "Passo ao voltar",
        "Quanto o botão de voltar pula dentro da música.",
        "retroceder rebobinar segundos seek pular",
    ) {
        ChipRow(SEEK_STEPS, prefs.seekBackSeconds, { "$it s" }, viewModel::setSeekBackSeconds)
    },
    Entry(
        Category.Playback,
        "Passo ao avançar",
        "Quanto o botão de avançar pula dentro da música.",
        "adiantar avancar segundos seek pular",
    ) {
        ChipRow(SEEK_STEPS, prefs.seekForwardSeconds, { "$it s" }, viewModel::setSeekForwardSeconds)
    },
    Entry(
        Category.Playback,
        "Anterior reinicia a música",
        "Se a música já passou deste tempo, Anterior volta ao início. Com \"Sempre\", vai sempre para a faixa anterior.",
        "anterior voltar reiniciar comeco inicio",
    ) {
        ChipRow(
            PREVIOUS_STEPS,
            prefs.previousRestartSeconds,
            { if (it == 0) "Sempre" else "$it s" },
            viewModel::setPreviousRestartSeconds,
        )
    },
    Entry(
        Category.Playback,
        "Transição suave entre músicas",
        "O volume desce no fim da música e sobe no começo da próxima. As faixas não se sobrepõem.",
        "fade transicao suave crossfade volume",
    ) {
        ChipRow(FADES, prefs.fadeSeconds, { if (it == 0) "Desligada" else "${it}s" }, viewModel::setFadeSeconds)
    },
    Entry(
        Category.Playback,
        "Velocidade",
        "Vale para cada música que começa. Não muda o tom, que tem ajuste próprio.",
        "velocidade rapido lento ritmo",
    ) {
        ChipRow(SPEEDS, prefs.playbackSpeed, ::speedLabel, viewModel::setPlaybackSpeed)
    },
    Entry(
        Category.Playback,
        "Tom",
        "Muda a altura sem mudar a velocidade. Cada passo é um semitom.",
        "tom semitom altura afinacao pitch",
    ) {
        SliderControl(
            value = prefs.pitchSemitones.toFloat(),
            range = -6f..6f,
            steps = 11,
            label = { pitchLabel(it.roundToInt()) },
        ) { viewModel.setPitchSemitones(it.roundToInt()) }
    },
    Entry(
        Category.Playback,
        "Segundo plano",
        "No HyperOS, \"Sem restrições\" e \"Início automático\" evitam pausas com a tela apagada.",
        "bateria restricao economia pausar background",
    ) {
        PillButton("Abrir ajustes do app", null, primary = false, onClick = onOpenAppSettings)
    },

    // Som
    Entry(
        Category.Sound,
        "Equalizador",
        "Presets e ajuste por banda.",
        "eq equalizador graves agudos bandas",
    ) {
        PillButton("Abrir", R.drawable.ic_equalizer, primary = false, onClick = onOpenEqualizer)
    },
    Entry(
        Category.Sound,
        "Nivelar volume entre músicas",
        "Usa o ganho gravado nas tags para que músicas altas não fiquem muito mais altas. Só reduz: " +
            "faixas baixas não sobem, e faixas sem a tag seguem sem ajuste.",
        "replaygain normalizar nivelar volume album faixa",
    ) {
        Segmented(
            options = ReplayGainMode.entries.map { it.label },
            selected = prefs.replayGain.ordinal,
            modifier = Modifier.fillMaxWidth(),
        ) { viewModel.setReplayGain(ReplayGainMode.entries[it]) }
    },

    // Fone e carro
    Entry(
        Category.Headset,
        "Retomar ao conectar o fone",
        "Se a música pausou porque o fone saiu, volta a tocar quando ele for conectado de novo, " +
            "em até 10 minutos. Vale enquanto o player ainda estiver ativo.",
        "fone bluetooth retomar tocar conectar play",
    ) {
        SwitchControl(prefs.resumeOnHeadset, viewModel::setResumeOnHeadset)
    },
    Entry(
        Category.Headset,
        "Pausa ao tirar o fone",
        "A música pausa quando o fone com fio ou Bluetooth é desconectado.",
        "fone desconectar pausar bluetooth ruido",
    ) {
        Note("Sempre ativo")
    },

    // Biblioteca
    Entry(
        Category.Shelf,
        "Ignorar áudios menores que",
        "Arquivos curtos, como toques e notas de voz, ficam fora da biblioteca.",
        "duracao curto minimo segundos toque",
    ) {
        ChipRow(DURATIONS, library.filters.minSeconds, { if (it == 0) "Nada" else "${it}s" }, viewModel::setMinSeconds)
    },
    Entry(
        Category.Shelf,
        "Ocultar WhatsApp, Telegram e gravações",
        "Tira da biblioteca as pastas de mensagens e gravações de voz.",
        "whatsapp telegram gravacoes voz ocultar",
    ) {
        SwitchControl(library.filters.hideVoiceFolders, viewModel::setHideVoiceFolders)
    },
    Entry(
        Category.Shelf,
        "Pastas exibidas",
        "Desligue uma pasta para tirá-la da biblioteca.",
        "pasta pastas folder ocultar esconder",
    ) {
        Column {
            library.allFolders.forEachIndexed { index, folder ->
                if (index > 0) Hairline()
                FolderSwitch(
                    label = folder.ifEmpty { "Armazenamento" },
                    checked = folder !in library.filters.hiddenFolders,
                ) { shown -> viewModel.setFolderHidden(folder, !shown) }
            }
        }
    },

    // Aparência
    Entry(
        Category.Look,
        "Tema",
        "Escuro é o padrão. \"Do sistema\" segue o tema do aparelho.",
        "claro escuro tema cores aparencia",
    ) {
        Segmented(
            options = ThemeMode.entries.map { it.label },
            selected = prefs.theme.ordinal,
            modifier = Modifier.fillMaxWidth(),
        ) { viewModel.setTheme(ThemeMode.entries[it]) }
    },
    Entry(
        Category.Look,
        "Efeitos reativos ao som",
        "Ondas e pulsação da capa seguem o som. Ficam desligados enquanto reduzir movimento estiver ativo.",
        "efeitos ondas visualizador animacao som",
    ) {
        Segmented(
            options = Effects.entries.map { it.label },
            selected = Effects.entries.indexOf(prefs.effectsChoice),
            modifier = Modifier.fillMaxWidth(),
        ) { viewModel.setEffects(Effects.entries[it]) }
    },
    Entry(
        Category.Look,
        "Atraso do visualizador",
        "Aumente se as ondas chegarem antes do som, o que é comum no Bluetooth.",
        "latencia atraso bluetooth ondas sincronia",
    ) {
        SliderControl(
            value = prefs.visualizerDelayMs.toFloat(),
            range = 0f..1000f,
            steps = 19,
            label = { "${it.roundToInt()} ms" },
        ) { viewModel.setVisualizerDelay(it.roundToInt()) }
    },
    Entry(
        Category.Look,
        "Reduzir movimento",
        "\"Do sistema\" segue a opção Remover animações da acessibilidade. Ao ligar, os efeitos reativos param.",
        "animacao acessibilidade movimento reduzir animacoes",
    ) {
        Column {
            Segmented(
                options = ReduceMotion.entries.map { it.label },
                selected = prefs.reduceMotion.ordinal,
                modifier = Modifier.fillMaxWidth(),
            ) { viewModel.setReduceMotion(ReduceMotion.entries[it]) }
            if (prefs.motionReduced) {
                Spacer(Modifier.height(8.dp))
                Note("Reduzido agora")
            }
        }
    },

    // Dados e privacidade
    Entry(
        Category.Privacy,
        "Buscar informações da biblioteca",
        "Completa capa, nome e artista das músicas incompletas, consultando serviços online.",
        "capas metadados artista album busca online informacoes",
    ) {
        LookupControl(progress, viewModel::startLibraryLookup, viewModel::cancelLibraryLookup)
    },
    Entry(
        Category.Privacy,
        "Buscar sozinho no Wi-Fi",
        "Completa as informações novas quando o aparelho está no Wi-Fi.",
        "automatico wifi rede internet busca",
    ) {
        SwitchControl(prefs.autoLookupOnWifi, viewModel::setAutoLookup)
    },
    Entry(
        Category.Privacy,
        "Gravar correções nos arquivos",
        "Copia as correções feitas no app para as tags das músicas. O Android pede confirmação.",
        "tags gravar arquivo metadados salvar correcoes",
    ) {
        PillButton("Gravar", R.drawable.ic_edit, primary = false, onClick = viewModel::writeAllEdits)
    },
    Entry(
        Category.Privacy,
        "Pasta de letras .lrc",
        "O Android só libera arquivos .lrc de uma pasta que você escolher.",
        "letra lyrics lrc pasta",
    ) {
        PillButton(
            if (prefs.lyricsFolder == null) "Escolher pasta" else "Trocar pasta",
            R.drawable.ic_lyrics,
            primary = false,
            onClick = onPickLyricsFolder,
        )
    },
)

private fun speedLabel(speed: Float): String {
    val text = String.format(Locale.ROOT, "%.2f", speed).trimEnd('0').trimEnd('.')
    return text.replace('.', ',') + "×"
}

private fun pitchLabel(semitones: Int): String = when {
    semitones == 0 -> "Sem ajuste"
    semitones > 0 -> "+$semitones semitons"
    else -> "$semitones semitons"
}

@Composable
private fun SearchField(query: String, onChange: (String) -> Unit) {
    val accent = LocalArtColors.current.accent
    Row(
        Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .weight(1f)
                .height(48.dp)
                .frost(RoundedCornerShape(Radii.pill))
                .padding(horizontal = 18.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            if (query.isEmpty()) {
                Text(
                    "Buscar nos ajustes",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            BasicTextField(
                value = query,
                onValueChange = onChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
                cursorBrush = SolidColor(accent),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (query.isNotEmpty()) {
            Spacer(Modifier.width(8.dp))
            PlainIconButton(R.drawable.ic_close, "Limpar busca") { onChange("") }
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
private fun Note(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        modifier,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/** Título, frase de efeito e controle de uma opção. */
@Composable
private fun EntryView(entry: Entry) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) {
        Text(entry.title, style = MaterialTheme.typography.bodyLarge)
        Note(entry.description)
        Spacer(Modifier.height(10.dp))
        entry.control()
    }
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
private fun <T> ChipRow(options: List<T>, selected: T, name: (T) -> String, onSelect: (T) -> Unit) {
    val accent = LocalArtColors.current.accent
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(options) { option ->
            val active = option == selected
            Text(
                name(option),
                Modifier
                    .clip(RoundedCornerShape(Radii.pill))
                    .background(
                        if (active) accent.copy(alpha = 0.22f) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f),
                    )
                    .pressable({ onSelect(option) }, label = name(option), pressedScale = 0.92f)
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                style = MaterialTheme.typography.labelLarge,
                color = if (active) accent else MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun SliderControl(
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    steps: Int,
    label: (Float) -> String,
    onFinished: (Float) -> Unit,
) {
    val accent = LocalArtColors.current.accent
    var current by remember(value) { mutableFloatStateOf(value) }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Spacer(Modifier.weight(1f))
        Text(
            label(current),
            style = MaterialTheme.typography.labelLarge.merge(Tabular),
            color = accent,
        )
    }
    Slider(
        value = current,
        onValueChange = { current = it },
        valueRange = range,
        steps = steps,
        onValueChangeFinished = { onFinished(current) },
        colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent),
    )
}

@Composable
private fun SwitchControl(checked: Boolean, onChange: (Boolean) -> Unit) {
    val accent = LocalArtColors.current.accent
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(checkedTrackColor = accent),
        )
    }
}

@Composable
private fun FolderSwitch(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    val accent = LocalArtColors.current.accent
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .pressable({ onChange(!checked) }, label = label, pressedScale = 0.99f)
            .padding(horizontal = 16.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, Modifier.weight(1f).padding(end = 12.dp), style = MaterialTheme.typography.bodyMedium)
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(checkedTrackColor = accent),
        )
    }
}

@Composable
private fun LookupControl(progress: LookupProgress, onStart: () -> Unit, onCancel: () -> Unit) {
    val accent = LocalArtColors.current.accent
    if (progress.running) {
        Column {
            Text(
                "Buscando ${progress.done} de ${progress.total} · ${progress.updated} corrigidas",
                style = MaterialTheme.typography.bodyLarge.merge(Tabular),
            )
            LinearProgressIndicator(
                progress = { if (progress.total == 0) 0f else progress.done.toFloat() / progress.total },
                modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp).clip(RoundedCornerShape(4.dp)),
                color = accent,
            )
            PillButton("Parar", R.drawable.ic_close, primary = false, onClick = onCancel)
        }
    } else {
        Column {
            if (progress.total > 0) {
                Note("Última busca: ${progress.updated} de ${progress.total} corrigidas")
                Spacer(Modifier.height(8.dp))
            }
            PillButton("Buscar agora", R.drawable.ic_magic, primary = false, onClick = onStart)
        }
    }
}
