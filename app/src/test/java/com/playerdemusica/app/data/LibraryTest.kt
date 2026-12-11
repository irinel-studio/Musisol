package com.playerdemusica.app.data

import org.junit.Assert.assertEquals
import org.junit.Test

class LibraryTest {

    private fun track(
        id: Long,
        title: String = "Faixa $id",
        artist: String? = "Artista",
        albumId: Long = 1,
        folder: String = "Music",
        trackNumber: Int = 0,
        seconds: Long = 180,
        dateAdded: Long = id,
    ) = Track(
        id = id,
        title = title,
        artist = artist,
        album = "Álbum",
        albumId = albumId,
        genre = null,
        folder = folder,
        trackNumber = trackNumber,
        durationMs = seconds * 1000,
        dateAdded = dateAdded,
    )

    private fun ids(tracks: List<Track>) = tracks.map { it.id }

    @Test
    fun `esconde audios curtos e pastas de voz por padrao`() {
        val library = buildLibrary(
            listOf(
                track(1),
                track(2, seconds = 10),
                track(3, folder = "Android/media/com.whatsapp/WhatsApp/Media"),
            ),
            Filters(),
        )

        assertEquals(listOf(1L), ids(library.songs))
        assertEquals(2, library.allFolders.size)
    }

    @Test
    fun `respeita a pasta ocultada pelo usuario`() {
        val library = buildLibrary(
            listOf(track(1), track(2, folder = "Download")),
            Filters(hiddenFolders = setOf("Download")),
        )

        assertEquals(listOf(1L), ids(library.songs))
        assertEquals(listOf("Music"), library.folders.map { it.key })
    }

    @Test
    fun `ordena o album pelo numero da faixa`() {
        val library = buildLibrary(
            listOf(
                track(1, title = "A", trackNumber = 2),
                track(2, title = "B", trackNumber = 1),
            ),
            Filters(),
        )

        assertEquals(listOf(2L, 1L), ids(library.albums.single().tracks))
    }

    @Test
    fun `marca album com varios artistas e lista os recentes primeiro`() {
        val library = buildLibrary(
            listOf(track(1, artist = "Um"), track(2, artist = "Dois")),
            Filters(),
        )

        assertEquals("Vários artistas · 2 músicas", library.albums.single().subtitle)
        assertEquals(listOf(2L, 1L), ids(library.recent))
    }
}
