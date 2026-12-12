package com.playerdemusica.app.data

import android.content.ContentResolver
import android.content.Context
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.Preferences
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

/** Equalizador de dez faixas, em milibéis. [preset] indexa [EqCurves.nomes]; o último é o "Meu". */
data class EqSettings(
    val enabled: Boolean = false,
    val preset: Int = 0,
    val levels: List<Int> = EqCurves.plana,
    val mine: List<Int> = EqCurves.plana,
)

object EqCurves {
    const val LIMITE = 1200
    val frequencias = listOf("31", "62", "125", "250", "500", "1k", "2k", "4k", "8k", "16k")
    val nomes = listOf("Normal", "Rock", "Pop", "Voz", "Grave", "Meu")
    val plana = List(10) { 0 }
    private val prontas = listOf(
        plana,
        listOf(600, 480, 240, -50, -200, -120, 190, 380, 520, 580),
        listOf(-120, 50, 240, 380, 430, 290, 120, 50, 100, 140),
        listOf(-360, -240, -100, 190, 480, 530, 430, 190, -50, -200),
        listOf(840, 720, 480, 240, 50, 0, 0, 0, 0, 0),
    )

    fun curva(preset: Int, mine: List<Int>): List<Int> = prontas.getOrNull(preset) ?: mine
}

enum class Effects(val label: String) { Off("Desligado"), Subtle("Sutil"), Intense("Intenso") }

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
    val songOrder: Int = 0,
    /** Quanto a biblioteca se move: 0 completas, 1 poucas (cenários parados), 2 nenhuma. */
    val animations: Int = 0,
    val skipSilence: Boolean = false,
    val autoContinue: Boolean = false,
    val longResume: Boolean = true,
    val pauseOnUnplug: Boolean = true,
    val resumeAfterCall: Boolean = true,
    val boost: Int = 0,
    val limiter: Boolean = true,
    val preamp: Int = 0,
    val treble: Int = 0,
    val bass: Int = 0,
    val wide: Int = 0,
    val reverb: Int = 0,
    val balance: Int = 0,
    val mono: Boolean = false,
    val sleepFade: Boolean = true,
    val sleepShake: Boolean = false,
    val swipeSong: Boolean = true,
    val doubleTapFavorite: Boolean = true,
    val keepAwake: Boolean = false,
    val coverOnStart: Boolean = true,
    val online: Boolean = true,
    val countPlays: Boolean = true,
    val softPause: Boolean = true,
    val stopOnClose: Boolean = false,
)

@Singleton
class AppSettings @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private object Keys {
        val EQ_ENABLED = booleanPreferencesKey("eq_enabled")
        val EQ_PRESET = intPreferencesKey("eq10_preset")
        val EQ_LEVELS = stringPreferencesKey("eq10_levels")
        val EQ_MINE = stringPreferencesKey("eq10_mine")
        val AUTO_LOOKUP = booleanPreferencesKey("auto_lookup_wifi")
        val LYRICS_FOLDER = stringPreferencesKey("lyrics_folder")
        val EFFECTS = intPreferencesKey("effects")
        val VISUALIZER_DELAY = intPreferencesKey("visualizer_delay_ms")
        val FADE = intPreferencesKey("fade_seconds")
        val SEEK_BACK = intPreferencesKey("seek_back_seconds")
        val SEEK_FORWARD = intPreferencesKey("seek_forward_seconds")
        val PREVIOUS_RESTART = intPreferencesKey("previous_restart_seconds")
        val SPEED = intPreferencesKey("playback_speed_percent")
        val PITCH = intPreferencesKey("pitch_semitones")
        val REPLAY_GAIN = intPreferencesKey("replay_gain")
        val RESUME_HEADSET = booleanPreferencesKey("resume_on_headset")
        val REDUCE_MOTION = intPreferencesKey("reduce_motion")
    }

    /** Ajustes simples, um para cada campo novo de [AppPrefs]. */
    object Ajuste {
        val SONG_ORDER = intPreferencesKey("song_order")
        val ANIMATIONS = intPreferencesKey("animations")
        val SKIP_SILENCE = booleanPreferencesKey("skip_silence")
        val AUTO_CONTINUE = booleanPreferencesKey("auto_continue")
        val LONG_RESUME = booleanPreferencesKey("long_resume")
        val PAUSE_ON_UNPLUG = booleanPreferencesKey("pause_on_unplug")
        val RESUME_AFTER_CALL = booleanPreferencesKey("resume_after_call")
        val BOOST = intPreferencesKey("volume_boost")
        val LIMITER = booleanPreferencesKey("limiter")
        val PREAMP = intPreferencesKey("preamp_db")
        val TREBLE = intPreferencesKey("treble")
        val BASS = intPreferencesKey("bass")
        val WIDE = intPreferencesKey("wide")
        val REVERB = intPreferencesKey("reverb")
        val BALANCE = intPreferencesKey("balance")
        val MONO = booleanPreferencesKey("mono")
        val SLEEP_FADE = booleanPreferencesKey("sleep_fade")
        val SLEEP_SHAKE = booleanPreferencesKey("sleep_shake")
        val SWIPE_SONG = booleanPreferencesKey("swipe_song")
        val DOUBLE_TAP_FAVORITE = booleanPreferencesKey("double_tap_favorite")
        val KEEP_AWAKE = booleanPreferencesKey("keep_awake")
        val COVER_ON_START = booleanPreferencesKey("cover_on_start")
        val ONLINE = booleanPreferencesKey("online_allowed")
        val COUNT_PLAYS = booleanPreferencesKey("count_plays")
        val SOFT_PAUSE = booleanPreferencesKey("soft_pause")
        val STOP_ON_CLOSE = booleanPreferencesKey("stop_on_close")
    }

    suspend fun <T> set(key: Preferences.Key<T>, value: T) {
        context.appSettings.edit { it[key] = value }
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
        val animations = preferences[Ajuste.ANIMATIONS] ?: defaults.animations
        val motionReduced = animations == 2 || when (reduceMotion) {
            ReduceMotion.Always -> true
            ReduceMotion.Never -> false
            ReduceMotion.FollowSystem -> systemReduced
        }
        AppPrefs(
            eq = EqSettings(
                enabled = preferences[Keys.EQ_ENABLED] ?: false,
                preset = preferences[Keys.EQ_PRESET] ?: 0,
                levels = curva(preferences[Keys.EQ_LEVELS]),
                mine = curva(preferences[Keys.EQ_MINE]),
            ),
            autoLookupOnWifi = preferences[Keys.AUTO_LOOKUP] ?: defaults.autoLookupOnWifi,
            lyricsFolder = preferences[Keys.LYRICS_FOLDER],
            effects = if (motionReduced) Effects.Off else choice,
            visualizerDelayMs = preferences[Keys.VISUALIZER_DELAY] ?: defaults.visualizerDelayMs,
            fadeSeconds = preferences[Keys.FADE] ?: defaults.fadeSeconds,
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
            songOrder = preferences[Ajuste.SONG_ORDER] ?: defaults.songOrder,
            animations = animations,
            skipSilence = preferences[Ajuste.SKIP_SILENCE] ?: defaults.skipSilence,
            autoContinue = preferences[Ajuste.AUTO_CONTINUE] ?: defaults.autoContinue,
            longResume = preferences[Ajuste.LONG_RESUME] ?: defaults.longResume,
            pauseOnUnplug = preferences[Ajuste.PAUSE_ON_UNPLUG] ?: defaults.pauseOnUnplug,
            resumeAfterCall = preferences[Ajuste.RESUME_AFTER_CALL] ?: defaults.resumeAfterCall,
            boost = preferences[Ajuste.BOOST] ?: defaults.boost,
            limiter = preferences[Ajuste.LIMITER] ?: defaults.limiter,
            preamp = preferences[Ajuste.PREAMP] ?: defaults.preamp,
            treble = preferences[Ajuste.TREBLE] ?: defaults.treble,
            bass = preferences[Ajuste.BASS] ?: defaults.bass,
            wide = preferences[Ajuste.WIDE] ?: defaults.wide,
            reverb = preferences[Ajuste.REVERB] ?: defaults.reverb,
            balance = preferences[Ajuste.BALANCE] ?: defaults.balance,
            mono = preferences[Ajuste.MONO] ?: defaults.mono,
            sleepFade = preferences[Ajuste.SLEEP_FADE] ?: defaults.sleepFade,
            sleepShake = preferences[Ajuste.SLEEP_SHAKE] ?: defaults.sleepShake,
            swipeSong = preferences[Ajuste.SWIPE_SONG] ?: defaults.swipeSong,
            doubleTapFavorite = preferences[Ajuste.DOUBLE_TAP_FAVORITE] ?: defaults.doubleTapFavorite,
            keepAwake = preferences[Ajuste.KEEP_AWAKE] ?: defaults.keepAwake,
            coverOnStart = preferences[Ajuste.COVER_ON_START] ?: defaults.coverOnStart,
            online = preferences[Ajuste.ONLINE] ?: defaults.online,
            countPlays = preferences[Ajuste.COUNT_PLAYS] ?: defaults.countPlays,
            softPause = preferences[Ajuste.SOFT_PAUSE] ?: defaults.softPause,
            stopOnClose = preferences[Ajuste.STOP_ON_CLOSE] ?: defaults.stopOnClose,
        )
    }

    suspend fun setEq(eq: EqSettings) {
        context.appSettings.edit {
            it[Keys.EQ_ENABLED] = eq.enabled
            it[Keys.EQ_PRESET] = eq.preset
            it[Keys.EQ_LEVELS] = eq.levels.joinToString(",")
            it[Keys.EQ_MINE] = eq.mine.joinToString(",")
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

private fun curva(texto: String?): List<Int> =
    texto?.split(',')?.mapNotNull { it.toIntOrNull() }?.takeIf { it.size == 10 } ?: EqCurves.plana

/** Lê a escala de animação do sistema: 0 quer dizer "Remover animações". */
private fun reducesMotion(resolver: ContentResolver): Boolean = runCatching {
    Settings.Global.getFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
}.getOrDefault(false)
