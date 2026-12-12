package com.playerdemusica.app.playback

import android.media.audiofx.DynamicsProcessing
import android.media.audiofx.LoudnessEnhancer
import android.media.audiofx.PresetReverb
import android.media.audiofx.Virtualizer
import android.util.Log
import androidx.media3.common.AuxEffectInfo
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import com.playerdemusica.app.data.AppPrefs

/** Teto superior de cada uma das dez faixas, em Hz. */
private val CORTES = floatArrayOf(44f, 88f, 177f, 355f, 710f, 1_420f, 2_840f, 5_680f, 11_360f, 20_000f)

/** Quanto os reforços de grave e agudo somam em cada faixa, no máximo, em dB. */
private val GRAVES = floatArrayOf(9f, 8f, 5f, 2f, 0f, 0f, 0f, 0f, 0f, 0f)
private val AGUDOS = floatArrayOf(0f, 0f, 0f, 0f, 0f, 0f, 2f, 5f, 7f, 8f)

/** Ganho de 200% no volume, em milibéis. */
private const val REFORCO_MAXIMO = 1_200

/**
 * Efeitos de som do Android presos à sessão de áudio do player. Cada um é criado só quando usado,
 * e a falta de um no aparelho não derruba os outros.
 */
@androidx.annotation.OptIn(UnstableApi::class)
class SoundController(private val player: ExoPlayer) {
    private var sessionId = C.AUDIO_SESSION_ID_UNSET
    private var prefs = AppPrefs()
    private var dynamics: DynamicsProcessing? = null
    private var loudness: LoudnessEnhancer? = null
    private var virtualizer: Virtualizer? = null
    private var reverb: PresetReverb? = null

    fun attach(audioSessionId: Int) {
        release()
        sessionId = audioSessionId
        apply()
    }

    fun update(new: AppPrefs) {
        prefs = new
        Sides.balance = new.balance / 100f
        Sides.mono = new.mono
        apply()
    }

    fun release() {
        dynamics?.release()
        loudness?.release()
        virtualizer?.release()
        reverb?.release()
        dynamics = null
        loudness = null
        virtualizer = null
        reverb = null
    }

    private fun apply() {
        if (sessionId == C.AUDIO_SESSION_ID_UNSET) return
        tentar("equalizador") { applyDynamics() }
        tentar("volume extra") { applyLoudness() }
        tentar("som aberto") { applyVirtualizer() }
        tentar("ambiente") { applyReverb() }
    }

    private fun applyDynamics() {
        val p = prefs
        val shaping = p.eq.enabled || p.preamp != 0 || p.bass > 0 || p.treble > 0
        val needed = shaping || (p.boost > 0 && p.limiter)
        if (!needed) {
            dynamics?.setEnabled(false)
            return
        }
        val effect = dynamics ?: create().also { dynamics = it }
        val eq = DynamicsProcessing.Eq(true, true, CORTES.size)
        for (i in CORTES.indices) {
            val base = if (p.eq.enabled) p.eq.levels.getOrElse(i) { 0 } / 100f else 0f
            val gain = base + GRAVES[i] * p.bass / 100f + AGUDOS[i] * p.treble / 100f
            eq.setBand(i, DynamicsProcessing.EqBand(true, CORTES[i], gain))
        }
        effect.setPreEqAllChannelsTo(eq)
        effect.setInputGainAllChannelsTo(p.preamp.toFloat())
        effect.setLimiterAllChannelsTo(DynamicsProcessing.Limiter(true, p.limiter, 0, 1f, 60f, 10f, -2f, 0f))
        effect.setEnabled(true)
    }

    private fun create(): DynamicsProcessing {
        val config = DynamicsProcessing.Config.Builder(
            DynamicsProcessing.VARIANT_FAVOR_FREQUENCY_RESOLUTION,
            2,
            true,
            CORTES.size,
            false,
            0,
            false,
            0,
            true,
        ).build()
        return DynamicsProcessing(0, sessionId, config)
    }

    private fun applyLoudness() {
        if (prefs.boost <= 0) {
            loudness?.setEnabled(false)
            return
        }
        val effect = loudness ?: LoudnessEnhancer(sessionId).also { loudness = it }
        effect.setTargetGain(REFORCO_MAXIMO * prefs.boost / 100)
        effect.setEnabled(true)
    }

    private fun applyVirtualizer() {
        if (prefs.wide <= 0) {
            virtualizer?.setEnabled(false)
            return
        }
        val effect = virtualizer ?: Virtualizer(0, sessionId).also { virtualizer = it }
        effect.setStrength((prefs.wide * 10).toShort())
        effect.setEnabled(true)
    }

    /** O eco é um efeito auxiliar: fica na sessão 0 e o player manda o som para ele. */
    private fun applyReverb() {
        if (prefs.reverb <= 0) {
            if (reverb != null) {
                player.setAuxEffectInfo(AuxEffectInfo(AuxEffectInfo.NO_AUX_EFFECT_ID, 0f))
                reverb?.release()
                reverb = null
            }
            return
        }
        val effect = reverb ?: PresetReverb(0, 0).also { reverb = it }
        effect.setPreset(
            when (prefs.reverb) {
                1 -> PresetReverb.PRESET_SMALLROOM
                2 -> PresetReverb.PRESET_LARGEROOM
                else -> PresetReverb.PRESET_LARGEHALL
            },
        )
        effect.setEnabled(true)
        player.setAuxEffectInfo(AuxEffectInfo(effect.id, 1f))
    }

    private fun tentar(nome: String, acao: () -> Unit) {
        try {
            acao()
        } catch (e: Exception) {
            Log.w("SoundController", "Efeito indisponível: $nome", e)
        }
    }
}
