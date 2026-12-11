package com.playerdemusica.app.playback

import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import com.playerdemusica.app.data.Library
import com.playerdemusica.app.data.Track

/** Navegação para Android Auto e outros controles que listam a biblioteca. */
object BrowseTree {
    const val ROOT = "root"
    private const val SONGS = "songs"
    private const val ALBUMS = "albums"
    private const val ARTISTS = "artists"
    private const val PLAYLISTS = "playlists"
    private const val FAVORITES = "favorites"
    private const val ALBUM = "album:"
    private const val ARTIST = "artist:"
    private const val PLAYLIST = "playlist:"

    fun root(): MediaItem = folder(ROOT, "PlayerDeMusica", MediaMetadata.MEDIA_TYPE_FOLDER_MIXED)

    fun children(library: Library, parentId: String): List<MediaItem>? = when {
        parentId == ROOT -> listOf(
            folder(FAVORITES, "Favoritas", MediaMetadata.MEDIA_TYPE_PLAYLIST),
            folder(PLAYLISTS, "Playlists", MediaMetadata.MEDIA_TYPE_FOLDER_PLAYLISTS),
            folder(ALBUMS, "Álbuns", MediaMetadata.MEDIA_TYPE_FOLDER_ALBUMS),
            folder(ARTISTS, "Artistas", MediaMetadata.MEDIA_TYPE_FOLDER_ARTISTS),
            folder(SONGS, "Músicas", MediaMetadata.MEDIA_TYPE_FOLDER_MIXED),
        )
        parentId == SONGS -> library.songs.map(Track::toMediaItem)
        parentId == FAVORITES -> library.favorites.map(Track::toMediaItem)
        parentId == ALBUMS -> library.albums.map {
            folder(ALBUM + it.key, it.name, MediaMetadata.MEDIA_TYPE_ALBUM, it.subtitle)
        }
        parentId == ARTISTS -> library.artists.map {
            folder(ARTIST + it.key, it.name, MediaMetadata.MEDIA_TYPE_ARTIST, it.subtitle)
        }
        parentId == PLAYLISTS -> library.playlists.map {
            folder(PLAYLIST + it.id, it.name, MediaMetadata.MEDIA_TYPE_PLAYLIST)
        }
        parentId.startsWith(ALBUM) ->
            library.albums.find { ALBUM + it.key == parentId }?.tracks?.map(Track::toMediaItem)
        parentId.startsWith(ARTIST) ->
            library.artists.find { ARTIST + it.key == parentId }?.tracks?.map(Track::toMediaItem)
        parentId.startsWith(PLAYLIST) ->
            library.playlists.find { PLAYLIST + it.id == parentId }?.tracks?.map(Track::toMediaItem)
        else -> null
    }

    private fun folder(id: String, title: String, type: Int, subtitle: String? = null): MediaItem =
        MediaItem.Builder()
            .setMediaId(id)
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(title)
                    .setSubtitle(subtitle)
                    .setIsBrowsable(true)
                    .setIsPlayable(false)
                    .setMediaType(type)
                    .build(),
            )
            .build()
}
