package com.playerdemusica.app.data

import android.content.ContentUris
import android.net.Uri
import android.provider.MediaStore
import androidx.room.Entity
import androidx.room.PrimaryKey

/** Uma música do aparelho, como guardada no cache local. */
@Entity(tableName = "tracks")
data class Track(
    /** Mesmo id usado pelo MediaStore. */
    @PrimaryKey val id: Long,
    val title: String,
    val artist: String?,
    val album: String?,
    val albumId: Long,
    val genre: String?,
    /** Caminho relativo da pasta, sem barra no final. */
    val folder: String,
    /** Número da faixa; o MediaStore soma disco * 1000. */
    val trackNumber: Int,
    val durationMs: Long,
    /** Segundos desde 1970. */
    val dateAdded: Long,
    val fileName: String = "",
    val year: Int = 0,
    /** Capa escolhida pelo usuário ou baixada, guardada pelo app. */
    val artworkPath: String? = null,
) {
    val uri: Uri
        get() = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id)

    /** Caminho relativo ao armazenamento, como "Music/Album/faixa.mp3". */
    val relativePath: String
        get() = if (folder.isEmpty()) fileName else "$folder/$fileName"
}

fun Track.withEdit(edit: TrackEdit): Track = copy(
    title = edit.title ?: title,
    artist = edit.artist ?: artist,
    album = edit.album ?: album,
    genre = edit.genre ?: genre,
    year = edit.year ?: year,
    artworkPath = edit.artworkPath ?: artworkPath,
)
