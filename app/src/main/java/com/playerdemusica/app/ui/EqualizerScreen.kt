package com.playerdemusica.app.ui

import androidx.activity.compose.BackHandler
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.playerdemusica.app.data.EqSettings
import com.playerdemusica.app.playback.EXTRA_EQ_AVAILABLE
import com.playerdemusica.app.playback.EXTRA_EQ_BANDS
import com.playerdemusica.app.playback.EXTRA_EQ_LEVELS
import com.playerdemusica.app.playback.EXTRA_EQ_MAX
import com.playerdemusica.app.playback.EXTRA_EQ_MIN
import com.playerdemusica.app.playback.EXTRA_EQ_PRESETS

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
            .fluidBackground(LocalArtColors.current, MaterialTheme.colorScheme.background, LocalMotion.current)
            .pointerInput(Unit) { detectTapGestures {} }
            .safeDrawingPadding(),
    ) {
        Header("Equalizador", onBack = onClose)

        if (!extras.getBoolean(EXTRA_EQ_AVAILABLE) || bands.isEmpty()) {
            Text(
                "Toque uma música para ajustar o equalizador. Se continuar indisponível, " +
                    "o aparelho não libera o equalizador para outros apps.",
                Modifier.padding(20.dp),
            )
            return@Column
        }

        Column(Modifier.verticalScroll(rememberScrollState())) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Ativado", Modifier.weight(1f))
                Switch(checked = eq.enabled, onCheckedChange = { viewModel.setEq(eq.copy(enabled = it)) })
            }

            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item {
                    FilterChip(
                        selected = eq.preset < 0,
                        onClick = { viewModel.setEq(EqSettings(true, -1, levels.toList())) },
                        label = { Text("Manual") },
                    )
                }
                itemsIndexed(presets.toList()) { index, name ->
                    FilterChip(
                        selected = eq.preset == index,
                        onClick = { viewModel.setEq(eq.copy(enabled = true, preset = index)) },
                        label = { Text(name) },
                    )
                }
            }

            bands.forEachIndexed { index, hz ->
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(frequencyLabel(hz), Modifier.width(64.dp), style = MaterialTheme.typography.labelMedium)
                    Slider(
                        value = levels.getOrElse(index) { 0 }.toFloat(),
                        valueRange = min.toFloat()..max.toFloat(),
                        onValueChange = { if (index < levels.size) levels[index] = it.toInt() },
                        onValueChangeFinished = { viewModel.setEq(EqSettings(true, -1, levels.toList())) },
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        "%+.0f dB".format(levels.getOrElse(index) { 0 } / 100f),
                        Modifier.width(56.dp),
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
            }
        }
    }
}

private fun frequencyLabel(hz: Int): String =
    if (hz >= 1000) "%.1f kHz".format(hz / 1000f).replace(".0", "") else "$hz Hz"
