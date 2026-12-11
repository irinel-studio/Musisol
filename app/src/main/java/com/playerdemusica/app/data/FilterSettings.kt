package com.playerdemusica.app.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settings by preferencesDataStore(name = "filters")

private val MIN_SECONDS = intPreferencesKey("min_seconds")
private val HIDE_VOICE = booleanPreferencesKey("hide_voice_folders")
private val HIDDEN_FOLDERS = stringSetPreferencesKey("hidden_folders")

@Singleton
class FilterSettings @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    val filters: Flow<Filters> = context.settings.data.map { preferences ->
        val defaults = Filters()
        Filters(
            minSeconds = preferences[MIN_SECONDS] ?: defaults.minSeconds,
            hideVoiceFolders = preferences[HIDE_VOICE] ?: defaults.hideVoiceFolders,
            hiddenFolders = preferences[HIDDEN_FOLDERS] ?: defaults.hiddenFolders,
        )
    }

    suspend fun setMinSeconds(seconds: Int) {
        context.settings.edit { it[MIN_SECONDS] = seconds }
    }

    suspend fun setHideVoiceFolders(hide: Boolean) {
        context.settings.edit { it[HIDE_VOICE] = hide }
    }

    suspend fun setFolderHidden(folder: String, hidden: Boolean) {
        context.settings.edit {
            val current = it[HIDDEN_FOLDERS].orEmpty()
            it[HIDDEN_FOLDERS] = if (hidden) current + folder else current - folder
        }
    }
}
