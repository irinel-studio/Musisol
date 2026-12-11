package com.playerdemusica.app.data

import com.playerdemusica.app.data.lyrics.Lrc
import com.playerdemusica.app.data.meta.NameCleaner
import com.playerdemusica.app.data.meta.Parsers
import com.playerdemusica.app.data.meta.scored
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ParsingTest {

    @Test
    fun `m3u encontra musicas pelo nome e pela pasta`() {
        val tracks = listOf(
            track(1, folder = "Music/A", fileName = "song.mp3"),
            track(2, folder = "Music/B", fileName = "song.mp3"),
            track(3, folder = "Music", fileName = "outra.flac"),
        )
        val text = """
            #EXTM3U
            #EXTINF:180,Artista - Song
            /storage/emulated/0/Music/B/song.mp3
            ..\Music\outra.flac
            file:///storage/emulated/0/Music/nao%20existe.mp3
        """.trimIndent()

        val matched = M3u.match(M3u.parse(text), tracks)

        assertEquals(listOf(2L, 3L), matched.map { it.id })
        assertTrue(M3u.write(matched).contains("/storage/emulated/0/Music/B/song.mp3"))
    }

    @Test
    fun `limpa nomes de arquivo bagunçados`() {
        assertEquals("Artista - Música", NameCleaner.clean("01 - Artista - Música (Official Video) [HD].mp3"))
        assertTrue(NameCleaner.looksLikeFileName("audio_01"))
        assertTrue(NameCleaner.looksLikeFileName("Track 12"))
        assertFalse(NameCleaner.looksLikeFileName("Garota de Ipanema"))

        val guess = NameCleaner.guess("02_Tom_Jobim_-_Wave.mp3", "audio_02", null)
        assertEquals("Tom Jobim", guess.artist)
        assertEquals("Wave", guess.title)
    }

    @Test
    fun `pontua candidato pelo nome e pela duracao`() {
        val json = """
            {"data":[{"title":"Wave","duration":181,"artist":{"name":"Tom Jobim"},
              "album":{"title":"Wave","cover_xl":"https://e/c.jpg"}}]}
        """.trimIndent()
        val candidate = Parsers.deezer(json).single()
        val guess = NameCleaner.Guess("Tom Jobim", "Wave")

        assertTrue(candidate.scored(guess, 180_000).confident)
        assertFalse(candidate.scored(guess, 300_000).confident)
        assertEquals("https://e/c.jpg", candidate.coverUrl)
    }

    @Test
    fun `le respostas do itunes e do musicbrainz`() {
        val itunes = Parsers.itunes(
            """{"results":[{"trackName":"A","artistName":"B","collectionName":"C",
               "artworkUrl100":"https://x/100x100bb.jpg","releaseDate":"1999-01-01T00:00:00Z"}]}""",
        ).single()
        assertEquals("https://x/1000x1000bb.jpg", itunes.coverUrl)
        assertEquals(1999, itunes.year)

        val brainz = Parsers.musicBrainz(
            """{"recordings":[{"title":"A","length":1000,"artist-credit":[{"name":"B"}],
               "releases":[{"id":"r1","title":"C"}]}]}""",
        ).single()
        assertEquals("https://coverartarchive.org/release/r1/front-500", brainz.coverUrl)
    }

    @Test
    fun `le letras lrc sincronizadas e simples`() {
        val synced = Lrc.parse(
            "[ar:Alguém]\n[offset:+500]\n[00:01.00][00:10.50]Refrão\n[00:05.2]Verso",
            "teste",
        )!!
        assertTrue(synced.synced)
        assertEquals(listOf(500L, 4_700L, 10_000L), synced.lines.map { it.timeMs })
        assertEquals(1, Lrc.currentIndex(synced.lines, 5_000))
        assertEquals(-1, Lrc.currentIndex(synced.lines, 100))

        val plain = Lrc.parse("\nLinha um\nLinha dois\n", "teste")!!
        assertFalse(plain.synced)
        assertEquals(2, plain.lines.size)
        assertNull(Lrc.parse("   ", "teste"))
        assertEquals("letra", Parsers.lrclib("""{"plainLyrics":"letra","syncedLyrics":null}"""))
    }
}
