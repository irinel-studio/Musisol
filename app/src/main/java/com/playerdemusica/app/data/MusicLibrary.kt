package com.playerdemusica.app.data

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class Track(
    val id: Long,
    val uri: Uri,
    val title: String,
    val artist: String?,
    val album: String?,
)

private const val MIN_DURATION_MS = 30_000

suspend fun loadTracks(context: Context): List<Track> = withContext(Dispatchers.IO) {
    val collection = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
    val columns = arrayOf(
        MediaStore.Audio.Media._ID,
        MediaStore.Audio.Media.TITLE,
        MediaStore.Audio.Media.ARTIST,
        MediaStore.Audio.Media.ALBUM,
        MediaStore.Audio.Media.RELATIVE_PATH,
    )
    val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0 AND " +
        "${MediaStore.Audio.Media.DURATION} >= $MIN_DURATION_MS"
    val ignoredFolders = listOf("WhatsApp", "Recordings", "Gravações")

    val tracks = mutableListOf<Track>()
    context.contentResolver.query(
        collection,
        columns,
        selection,
        null,
        "${MediaStore.Audio.Media.TITLE} COLLATE NOCASE ASC",
    )?.use { cursor ->
        while (cursor.moveToNext()) {
            val path = cursor.getString(4).orEmpty()
            if (ignoredFolders.any { path.contains(it, ignoreCase = true) }) continue

            val id = cursor.getLong(0)
            tracks += Track(
                id = id,
                uri = ContentUris.withAppendedId(collection, id),
                title = cursor.getString(1) ?: "Sem título",
                artist = cursor.getString(2)?.takeUnless { it == MediaStore.UNKNOWN_STRING },
                album = cursor.getString(3),
            )
        }
    }
    tracks
}
