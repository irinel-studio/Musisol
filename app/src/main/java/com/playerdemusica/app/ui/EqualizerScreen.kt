package com.playerdemusica.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.playerdemusica.app.data.EqSettings
import com.playerdemusica.app.playback.EXTRA_EQ_AVAILABLE
import com.playerdemusica.app.playback.EXTRA_EQ_BANDS
import com.playerdemusica.app.playback.EXTRA_EQ_LEVELS
import com.playerdemusica.app.playback.EXTRA_EQ_MAX
import com.playerdemusica.app.playback.EXTRA_EQ_MIN
import com.playerdemusica.app.playback.EXTRA_EQ_PRESETS
import kotlin.math.roundToInt

@Composable
fun EqualizerScreen(onClose: () -> Unit) {
    BackHandler(onBack = onClose)
    val viewModel = LocalLibrary.current
    val playback = LocalPlayback.current
    val prefs by viewModel.prefs.collectAsStateWithLifecycle()
    val extras = playback.extras
    val eq = prefs.eq

    val bands = extras.getIntArray(EXTRA_EQ_BANDS) ?: IntArray(0)
    val current = extras.getIntArray(EXTRA_EQ_LEVELS) ?: IntArray(0)
    val presets = extras.getStringArray(EXTRA_EQ_PRESETS) ?: emptyArray()
    val min = extras.getInt(EXTRA_EQ_MIN, -1500)
    val max = extras.getInt(EXTRA_EQ_MAX, 1500)
    val levels = remember(current.toList()) { mutableStateListOf(*current.toTypedArray()) }

    Column(
        Modifier
            .fillMaxSize()
            .pointerInput(Unit) { detectTapGestures {} }
            .safeDrawingPadding(),
    ) {
        Header("Equalizador", onBack = onClose)

        if (!extras.getBoolean(EXTRA_EQ_AVAILABLE) || bands.isEmpty()) {
            Text(
                "Toque uma música para ajustar o equalizador. Se continuar indisponível, " +
                    "o aparelho não libera o equalizador para outros apps.",
                Modifier.padding(20.dp),
                style = MaterialTheme.typography.bodyLarge,
            )
        } else {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .padding(horizontal = 20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "Equalizador ativado",
                        Modifier.weight(1f),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Switch(checked = eq.enabled, onCheckedChange = { viewModel.setEq(eq.copy(enabled = it)) })
                }

                SectionLabel("Predefinições", if (eq.enabled) null else "Ative o equalizador para escolher.")
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    item {
                        FilterChip(
                            modifier = Modifier.heightIn(min = 40.dp),
                            selected = eq.preset < 0,
                            enabled = eq.enabled,
                            onClick = { viewModel.setEq(EqSettings(true, -1, levels.toList())) },
                            label = { Text("Manual") },
                        )
                    }
                    itemsIndexed(presets.toList()) { index, name ->
                        FilterChip(
                            modifier = Modifier.heightIn(min = 40.dp),
                            selected = eq.preset == index,
                            enabled = eq.enabled,
                            onClick = { viewModel.setEq(eq.copy(enabled = true, preset = index)) },
                            label = { Text(name) },
                        )
                    }
                }

                SectionLabel("Bandas", "Cada faixa vai de ${min / 100} a +${max / 100} dB.")
                bands.forEachIndexed { index, hz ->
                    val label = frequencyLabel(hz)
                    val level = levels.getOrElse(index) { 0 }
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            label,
                            Modifier.width(72.dp),
                            style = MaterialTheme.typography.labelLarge,
                            color = if (eq.enabled) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                        Slider(
                            value = level.toFloat(),
                            valueRange = min.toFloat()..max.toFloat(),
                            enabled = eq.enabled,
                            onValueChange = { if (index < levels.size) levels[index] = it.roundToInt() },
                            onValueChangeFinished = { viewModel.setEq(EqSettings(true, -1, levels.toList())) },
                            modifier = Modifier
                                .weight(1f)
                                .semantics { contentDescription = "Ganho em $label" },
                        )
                        Text(
                            gainLabel(level),
                            Modifier.width(64.dp),
                            style = MaterialTheme.typography.labelLarge,
                            textAlign = TextAlign.End,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionLabel(title: String, hint: String?) {
    Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 6.dp)) {
        Text(title, style = MaterialTheme.typography.titleSmall)
        if (hint != null) {
            Text(
                hint,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Frequência em Hz ou kHz, ex.: "60 Hz", "1 kHz", "1,5 kHz". */
private fun frequencyLabel(hz: Int): String = when {
    hz >= 1000 && hz % 1000 == 0 -> "${hz / 1000} kHz"
    hz >= 1000 -> "%.1f kHz".format(hz / 1000f)
    else -> "$hz Hz"
}

/** Ganho em decibéis a partir de centésimos de dB: "0 dB", "+3 dB", "-6 dB". */
private fun gainLabel(millibels: Int): String {
    val db = (millibels / 100f).roundToInt()
    return if (db == 0) "0 dB" else "%+d dB".format(db)
}
