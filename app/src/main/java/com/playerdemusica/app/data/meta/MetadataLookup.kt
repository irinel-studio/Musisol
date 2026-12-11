package com.playerdemusica.app.data.meta

import android.util.Log
import com.playerdemusica.app.data.Track
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Busca título, artista, álbum e capa em serviços públicos e gratuitos. */
@Singleton
class MetadataLookup @Inject constructor() {
    private val musicBrainzGate = Mutex()
    private var lastMusicBrainz = 0L

    suspend fun search(track: Track): List<Candidate> {
        val guess = NameCleaner.guess(track.fileName, track.title, track.artist)
        val query = listOfNotNull(guess.artist, guess.title).joinToString(" ")
        if (query.isBlank()) return emptyList()

        val found = mutableListOf<Candidate>()
        found += safely("Deezer") {
            Http.getText("https://api.deezer.com/search?limit=10&q=${Http.encode(query)}")
                ?.let(Parsers::deezer)
        }
        found += safely("iTunes") {
            Http.getText(
                "https://itunes.apple.com/search?media=music&entity=song&limit=10&country=BR&term=${Http.encode(query)}",
            )?.let(Parsers::itunes)
        }

        var scored = found.map { it.scored(guess, track.durationMs) }
        if (scored.none { it.confident }) {
            scored = scored + safely("MusicBrainz") { musicBrainz(query) }
                .map { it.scored(guess, track.durationMs) }
        }

        return scored
            .sortedByDescending { it.score }
            .distinctBy { listOf(it.title.lowercase(), it.artist.lowercase(), it.album?.lowercase()) }
            .take(12)
    }

    /** O MusicBrainz pede no máximo uma consulta por segundo. */
    private suspend fun musicBrainz(query: String): List<Candidate>? = musicBrainzGate.withLock {
        val wait = 1_100 - (System.currentTimeMillis() - lastMusicBrainz)
        if (wait > 0) delay(wait)
        lastMusicBrainz = System.currentTimeMillis()
        Http.getText("https://musicbrainz.org/ws/2/recording?fmt=json&limit=10&query=${Http.encode(query)}")
            ?.let(Parsers::musicBrainz)
    }

    suspend fun lyrics(track: Track): String? {
        val guess = NameCleaner.guess(track.fileName, track.title, track.artist)
        val artist = guess.artist ?: return null
        val exact = safelyOne("LRCLIB") {
            Http.getText(
                "https://lrclib.net/api/get?artist_name=${Http.encode(artist)}" +
                    "&track_name=${Http.encode(guess.title)}" +
                    (track.album?.let { "&album_name=${Http.encode(it)}" } ?: "") +
                    "&duration=${track.durationMs / 1000}",
            )?.let(Parsers::lrclib)
        }
        return exact ?: safelyOne("LRCLIB") {
            Http.getText("https://lrclib.net/api/search?q=${Http.encode("$artist ${guess.title}")}")
                ?.let(Parsers::lrclib)
        }
    }

    suspend fun download(url: String): ByteArray? =
        safelyOne("capa") { Http.get(url, accept = "image/*") }

    private suspend fun safely(name: String, block: suspend () -> List<Candidate>?): List<Candidate> =
        safelyOne(name, block).orEmpty()

    private suspend fun <T> safelyOne(name: String, block: suspend () -> T?): T? = try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.w("MetadataLookup", "Falha ao consultar $name", e)
        null
    }
}
