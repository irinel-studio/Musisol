package com.playerdemusica.app.playback

import android.media.audiofx.Equalizer
import android.os.Bundle
import android.util.Log
import androidx.core.os.bundleOf
import androidx.media3.common.C
import com.playerdemusica.app.data.EqSettings

const val EXTRA_EQ_AVAILABLE = "eq_available"
const val EXTRA_EQ_BANDS = "eq_bands"
const val EXTRA_EQ_MIN = "eq_min"
const val EXTRA_EQ_MAX = "eq_max"
const val EXTRA_EQ_PRESETS = "eq_presets"
const val EXTRA_EQ_LEVELS = "eq_levels"

/** Equalizador do próprio Android, preso à sessão de áudio do player. */
class EqualizerController(private val publish: (Bundle) -> Unit) {
    private var equalizer: Equalizer? = null
    private var settings = EqSettings()

    fun attach(audioSessionId: Int) {
        release()
        if (audioSessionId != C.AUDIO_SESSION_ID_UNSET) {
            equalizer = try {
                Equalizer(0, audioSessionId)
            } catch (e: Exception) {
                Log.w("EqualizerController", "Equalizador indisponível", e)
                null
            }
        }
        apply()
    }

    fun update(new: EqSettings) {
        if (new == settings) return
        settings = new
        apply()
    }

    fun release() {
        equalizer?.release()
        equalizer = null
    }

    private fun apply() {
        val eq = equalizer
        if (eq != null) {
            try {
                val preset = settings.preset
                if (preset in 0 until eq.numberOfPresets) {
                    eq.usePreset(preset.toShort())
                } else {
                    settings.levels.forEachIndexed { band, level ->
                        if (band < eq.numberOfBands) eq.setBandLevel(band.toShort(), level.toShort())
                    }
                }
                eq.setEnabled(settings.enabled)
            } catch (e: Exception) {
                Log.w("EqualizerController", "Falha ao aplicar o equalizador", e)
            }
        }
        publish(info())
    }

    private fun info(): Bundle {
        val eq = equalizer ?: return bundleOf(EXTRA_EQ_AVAILABLE to false)
        return try {
            val bands = eq.numberOfBands.toInt()
            val range = eq.bandLevelRange
            bundleOf(
                EXTRA_EQ_AVAILABLE to true,
                EXTRA_EQ_BANDS to IntArray(bands) { eq.getCenterFreq(it.toShort()) / 1000 },
                EXTRA_EQ_MIN to range[0].toInt(),
                EXTRA_EQ_MAX to range[1].toInt(),
                EXTRA_EQ_PRESETS to Array(eq.numberOfPresets.toInt()) { eq.getPresetName(it.toShort()) },
                EXTRA_EQ_LEVELS to IntArray(bands) { eq.getBandLevel(it.toShort()).toInt() },
            )
        } catch (e: Exception) {
            Log.w("EqualizerController", "Falha ao ler o equalizador", e)
            bundleOf(EXTRA_EQ_AVAILABLE to false)
        }
    }
}
