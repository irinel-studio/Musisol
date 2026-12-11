package com.playerdemusica.app.data

import android.content.ContentResolver
import android.content.Context
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged

private val Context.appSettings by preferencesDataStore(name = "app")

/** Equalizador: [preset] -1 significa ajuste manual com [levels] em milibéis. */
data class EqSettings(
    val enabled: Boolean = false,
    val preset: Int = -1,
    val levels: List<Int> = emptyList(),
)

enum class Effects(val label: String) { Off("Desligado"), Subtle("Sutil"), Intense("Intenso") }

enum class ThemeMode(val label: String) { Dark("Escuro"), Light("Claro"), System("Do sistema") }

/** Ganho das tags ReplayGain: nenhum, o da faixa ou o do álbum (com a faixa como reserva). */
enum class ReplayGainMode(val label: String) { Off("Desligado"), Track("Faixa"), Album("Álbum") }

/** Reduzir movimento: segue o sistema, ou fica sempre ligado ou sempre desligado. */
enum class ReduceMotion(val label: String) { FollowSystem("Do sistema"), Always("Sempre"), Never("Nunca") }

data class AppPrefs(
    val eq: EqSettings = EqSettings(),
    val autoLookupOnWifi: Boolean = false,
    val lyricsFolder: String? = null,
    /** Efeito que vale de fato: Desligado enquanto [motionReduced] estiver ligado. */
    val effects: Effects = Effects.Subtle,
    /** Atraso entre a análise do som e o que sai no fone; o Bluetooth pede mais. */
    val visualizerDelayMs: Int = 250,
    /** 0 desliga a transição suave entre músicas. */
    val fadeSeconds: Int = 0,
    val theme: ThemeMode = ThemeMode.Dark,
    /** Escolha do usuário para os efeitos, sem o ajuste de reduzir movimento. */
    val effectsChoice: Effects = Effects.Subtle,
    /** Passo do botão de voltar dentro da música. */
    val seekBackSeconds: Int = 10,
    /** Passo do botão de avançar dentro da música. */
    val seekForwardSeconds: Int = 30,
    /** Depois de quantos segundos o Anterior volta ao início; 0 vai sempre para a faixa anterior. */
    val previousRestartSeconds: Int = 3,
    /** Velocidade aplicada a cada música que começa, de 0,5 a 2. */
    val playbackSpeed: Float = 1f,
    /** Tom em semitons, de -6 a 6, sem mudar a velocidade. */
    val pitchSemitones: Int = 0,
    val replayGain: ReplayGainMode = ReplayGainMode.Off,
    /** Volta a tocar ao reconectar o fone, se a pausa veio de tirá-lo. */
    val resumeOnHeadset: Boolean = true,
    val reduceMotion: ReduceMotion = ReduceMotion.FollowSystem,
    /** Resolvido a partir de [reduceMotion] e do pedido do sistema. */
    val motionReduced: Boolean = false,
)

@Singleton
class AppSettings @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private object Keys {
        val EQ_ENABLED = booleanPreferencesKey("eq_enabled")
        val EQ_PRESET = intPreferencesKey("eq_preset")
        val EQ_LEVELS = stringPreferencesKey("eq_levels")
        val AUTO_LOOKUP = booleanPreferencesKey("auto_lookup_wifi")
        val LYRICS_FOLDER = stringPreferencesKey("lyrics_folder")
        val EFFECTS = intPreferencesKey("effects")
        val VISUALIZER_DELAY = intPreferencesKey("visualizer_delay_ms")
        val FADE = intPreferencesKey("fade_seconds")
        val THEME = intPreferencesKey("theme")
        val SEEK_BACK = intPreferencesKey("seek_back_seconds")
        val SEEK_FORWARD = intPreferencesKey("seek_forward_seconds")
        val PREVIOUS_RESTART = intPreferencesKey("previous_restart_seconds")
        val SPEED = intPreferencesKey("playback_speed_percent")
        val PITCH = intPreferencesKey("pitch_semitones")
        val REPLAY_GAIN = intPreferencesKey("replay_gain")
        val RESUME_HEADSET = booleanPreferencesKey("resume_on_headset")
        val REDUCE_MOTION = intPreferencesKey("reduce_motion")
    }

    /** Muda quando o usuário liga ou desliga a animação do sistema ("Remover animações"). */
    private val systemReducesMotion: Flow<Boolean> = callbackFlow {
        val resolver = context.contentResolver
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                trySend(reducesMotion(resolver))
            }
        }
        resolver.registerContentObserver(
            Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE),
            false,
            observer,
        )
        trySend(reducesMotion(resolver))
        awaitClose { resolver.unregisterContentObserver(observer) }
    }.distinctUntilChanged()

    val values: Flow<AppPrefs> = combine(context.appSettings.data, systemReducesMotion) { preferences, systemReduced ->
        val defaults = AppPrefs()
        val choice = Effects.entries.getOrNull(preferences[Keys.EFFECTS] ?: -1) ?: defaults.effectsChoice
        val reduceMotion = ReduceMotion.entries.getOrNull(preferences[Keys.REDUCE_MOTION] ?: -1)
            ?: defaults.reduceMotion
        val motionReduced = when (reduceMotion) {
            ReduceMotion.Always -> true
            ReduceMotion.Never -> false
            ReduceMotion.FollowSystem -> systemReduced
        }
        AppPrefs(
            eq = EqSettings(
                enabled = preferences[Keys.EQ_ENABLED] ?: false,
                preset = preferences[Keys.EQ_PRESET] ?: -1,
                levels = preferences[Keys.EQ_LEVELS]
                    ?.split(',')
                    ?.mapNotNull { it.toIntOrNull() }
                    .orEmpty(),
            ),
            autoLookupOnWifi = preferences[Keys.AUTO_LOOKUP] ?: defaults.autoLookupOnWifi,
            lyricsFolder = preferences[Keys.LYRICS_FOLDER],
            effects = if (motionReduced) Effects.Off else choice,
            visualizerDelayMs = preferences[Keys.VISUALIZER_DELAY] ?: defaults.visualizerDelayMs,
            fadeSeconds = preferences[Keys.FADE] ?: defaults.fadeSeconds,
            theme = ThemeMode.entries.getOrNull(preferences[Keys.THEME] ?: -1) ?: defaults.theme,
            effectsChoice = choice,
            seekBackSeconds = preferences[Keys.SEEK_BACK] ?: defaults.seekBackSeconds,
            seekForwardSeconds = preferences[Keys.SEEK_FORWARD] ?: defaults.seekForwardSeconds,
            previousRestartSeconds = preferences[Keys.PREVIOUS_RESTART] ?: defaults.previousRestartSeconds,
            playbackSpeed = (preferences[Keys.SPEED] ?: 100) / 100f,
            pitchSemitones = preferences[Keys.PITCH] ?: defaults.pitchSemitones,
            replayGain = ReplayGainMode.entries.getOrNull(preferences[Keys.REPLAY_GAIN] ?: -1)
                ?: defaults.replayGain,
            resumeOnHeadset = preferences[Keys.RESUME_HEADSET] ?: defaults.resumeOnHeadset,
            reduceMotion = reduceMotion,
            motionReduced = motionReduced,
        )
    }

    suspend fun setEq(eq: EqSettings) {
        context.appSettings.edit {
            it[Keys.EQ_ENABLED] = eq.enabled
            it[Keys.EQ_PRESET] = eq.preset
            it[Keys.EQ_LEVELS] = eq.levels.joinToString(",")
        }
    }

    suspend fun setAutoLookup(enabled: Boolean) {
        context.appSettings.edit { it[Keys.AUTO_LOOKUP] = enabled }
    }

    suspend fun setLyricsFolder(uri: String?) {
        context.appSettings.edit {
            if (uri == null) it.remove(Keys.LYRICS_FOLDER) else it[Keys.LYRICS_FOLDER] = uri
        }
    }

    suspend fun setEffects(effects: Effects) {
        context.appSettings.edit { it[Keys.EFFECTS] = effects.ordinal }
    }

    suspend fun setVisualizerDelay(ms: Int) {
        context.appSettings.edit { it[Keys.VISUALIZER_DELAY] = ms }
    }

    suspend fun setFadeSeconds(seconds: Int) {
        context.appSettings.edit { it[Keys.FADE] = seconds }
    }

    suspend fun setTheme(theme: ThemeMode) {
        context.appSettings.edit { it[Keys.THEME] = theme.ordinal }
    }

    suspend fun setSeekBackSeconds(seconds: Int) {
        context.appSettings.edit { it[Keys.SEEK_BACK] = seconds }
    }

    suspend fun setSeekForwardSeconds(seconds: Int) {
        context.appSettings.edit { it[Keys.SEEK_FORWARD] = seconds }
    }

    suspend fun setPreviousRestartSeconds(seconds: Int) {
        context.appSettings.edit { it[Keys.PREVIOUS_RESTART] = seconds }
    }

    /** Guarda em centésimos para não depender de ponto flutuante no DataStore. */
    suspend fun setPlaybackSpeed(speed: Float) {
        context.appSettings.edit { it[Keys.SPEED] = (speed * 100).roundToInt() }
    }

    suspend fun setPitchSemitones(semitones: Int) {
        context.appSettings.edit { it[Keys.PITCH] = semitones }
    }

    suspend fun setReplayGain(mode: ReplayGainMode) {
        context.appSettings.edit { it[Keys.REPLAY_GAIN] = mode.ordinal }
    }

    suspend fun setResumeOnHeadset(enabled: Boolean) {
        context.appSettings.edit { it[Keys.RESUME_HEADSET] = enabled }
    }

    suspend fun setReduceMotion(mode: ReduceMotion) {
        context.appSettings.edit { it[Keys.REDUCE_MOTION] = mode.ordinal }
    }
}

/** Lê a escala de animação do sistema: 0 quer dizer "Remover animações". */
private fun reducesMotion(resolver: ContentResolver): Boolean = runCatching {
    Settings.Global.getFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
}.getOrDefault(false)
