package com.playerdemusica.app.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.appSettings by preferencesDataStore(name = "app")

/** Equalizador: [preset] -1 significa ajuste manual com [levels] em milibéis. */
data class EqSettings(
    val enabled: Boolean = false,
    val preset: Int = -1,
    val levels: List<Int> = emptyList(),
)

enum class Effects(val label: String) { Off("Desligado"), Subtle("Sutil"), Intense("Intenso") }

enum class ThemeMode(val label: String) { Dark("Escuro"), Light("Claro"), System("Do sistema") }

data class AppPrefs(
    val eq: EqSettings = EqSettings(),
    val autoLookupOnWifi: Boolean = false,
    val lyricsFolder: String? = null,
    val effects: Effects = Effects.Subtle,
    /** Atraso entre a análise do som e o que sai no fone; o Bluetooth pede mais. */
    val visualizerDelayMs: Int = 250,
    /** 0 desliga a transição suave entre músicas. */
    val fadeSeconds: Int = 0,
    val theme: ThemeMode = ThemeMode.Dark,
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
    }

    val values: Flow<AppPrefs> = context.appSettings.data.map { preferences ->
        val defaults = AppPrefs()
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
            effects = Effects.entries.getOrNull(preferences[Keys.EFFECTS] ?: -1) ?: defaults.effects,
            visualizerDelayMs = preferences[Keys.VISUALIZER_DELAY] ?: defaults.visualizerDelayMs,
            fadeSeconds = preferences[Keys.FADE] ?: defaults.fadeSeconds,
            theme = ThemeMode.entries.getOrNull(preferences[Keys.THEME] ?: -1) ?: defaults.theme,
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
}
