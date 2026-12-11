package com.playerdemusica.app.data

import android.content.Context
import android.database.Cursor
import android.provider.MediaStore
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MediaStoreScanner @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    /** Lê todas as músicas do aparelho. Os filtros do usuário são aplicados depois. */
    suspend fun scan(): List<Track> = withContext(Dispatchers.IO) {
        val columns = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.GENRE,
            MediaStore.Audio.Media.RELATIVE_PATH,
            MediaStore.Audio.Media.TRACK,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.DATE_ADDED,
            MediaStore.Audio.Media.DISPLAY_NAME,
            MediaStore.Audio.Media.YEAR,
        )
        val cursor = context.contentResolver.query(
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
            columns,
            "${MediaStore.Audio.Media.IS_MUSIC} != 0",
            null,
            null,
        ) ?: error("O MediaStore não respondeu")

        cursor.use {
            buildList {
                while (it.moveToNext()) {
                    add(
                        Track(
                            id = it.getLong(0),
                            title = it.text(1) ?: "Sem título",
                            artist = it.text(2),
                            album = it.text(3),
                            albumId = it.getLong(4),
                            genre = it.text(5),
                            folder = it.getString(6).orEmpty().trimEnd('/'),
                            trackNumber = it.getInt(7),
                            durationMs = it.getLong(8),
                            dateAdded = it.getLong(9),
                            fileName = it.getString(10).orEmpty(),
                            year = it.getInt(11),
                        ),
                    )
                }
            }
        }
    }

    private fun Cursor.text(column: Int): String? =
        getString(column)?.takeUnless { it.isBlank() || it == MediaStore.UNKNOWN_STRING }
}
