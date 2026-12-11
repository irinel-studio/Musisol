package com.playerdemusica.app.playback

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.first

private val Context.resume by preferencesDataStore(name = "resume")

data class SavedQueue(val trackIds: List<Long>, val index: Int, val positionMs: Long)

/** Última fila tocada, para retomar pelo fone, pelo carro ou pelo widget. */
@Singleton
class ResumeStore @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val ids = stringPreferencesKey("ids")
    private val index = intPreferencesKey("index")
    private val position = longPreferencesKey("position")

    suspend fun save(queue: SavedQueue) {
        context.resume.edit {
            it[ids] = queue.trackIds.take(MAX_ITEMS).joinToString(",")
            it[index] = queue.index
            it[position] = queue.positionMs
        }
    }

    suspend fun load(): SavedQueue {
        val preferences = context.resume.data.first()
        return SavedQueue(
            trackIds = preferences[ids].orEmpty().split(',').mapNotNull { it.toLongOrNull() },
            index = preferences[index] ?: 0,
            positionMs = preferences[position] ?: 0L,
        )
    }

    private companion object {
        const val MAX_ITEMS = 1_000
    }
}
