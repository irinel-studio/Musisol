package com.playerdemusica.app.playback

import android.net.Uri
import android.os.Bundle
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.session.SessionCommand
import com.playerdemusica.app.data.Track
import java.io.File

const val ACTION_FAVORITE = "com.playerdemusica.app.FAVORITE"
const val ACTION_SLEEP = "com.playerdemusica.app.SLEEP"

/** Minutos até pausar; 0 desliga; [SLEEP_END_OF_TRACK] pausa ao fim da faixa. */
const val EXTRA_MINUTES = "minutes"
const val SLEEP_END_OF_TRACK = -1

/** Parar depois desta quantidade de músicas, no lugar de um tempo. */
const val EXTRA_TRACKS = "tracks"
const val EXTRA_SLEEP_TRACKS = "sleep_tracks"

/** Repetir só um trecho: começo e fim em milissegundos; -1 desmarca. */
const val ACTION_LOOP = "com.playerdemusica.app.LOOP"
const val EXTRA_LOOP_A = "loop_a"
const val EXTRA_LOOP_B = "loop_b"
val LoopCommand = SessionCommand(ACTION_LOOP, Bundle.EMPTY)

/** Estado do temporizador publicado pelo serviço nos extras da sessão. */
const val EXTRA_SLEEP_AT = "sleep_at"
const val EXTRA_SLEEP_END_OF_TRACK = "sleep_end_of_track"

val FavoriteCommand = SessionCommand(ACTION_FAVORITE, Bundle.EMPTY)
val SleepCommand = SessionCommand(ACTION_SLEEP, Bundle.EMPTY)

fun Track.toMediaItem(): MediaItem {
    val metadata = MediaMetadata.Builder()
        .setTitle(title)
        .setArtist(artist)
        .setAlbumTitle(album)
        .setGenre(genre)
        .setRecordingYear(year.takeIf { it > 0 })
        .setArtworkUri(artworkPath?.let { Uri.fromFile(File(it)) })
        .setIsBrowsable(false)
        .setIsPlayable(true)
        .build()
    return MediaItem.Builder()
        .setMediaId(id.toString())
        .setUri(uri)
        .setRequestMetadata(MediaItem.RequestMetadata.Builder().setMediaUri(uri).build())
        .setMediaMetadata(metadata)
        .build()
}

/** Item para um arquivo aberto de fora do app ("Abrir com"). */
fun uriMediaItem(uri: Uri): MediaItem = MediaItem.Builder()
    .setMediaId(uri.toString())
    .setUri(uri)
    .setRequestMetadata(MediaItem.RequestMetadata.Builder().setMediaUri(uri).build())
    .build()
