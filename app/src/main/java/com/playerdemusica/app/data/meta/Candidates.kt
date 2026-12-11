package com.playerdemusica.app.data.meta

import org.json.JSONArray
import org.json.JSONObject

/** Uma sugestão de informações vinda de um serviço online. */
data class Candidate(
    val source: String,
    val title: String,
    val artist: String,
    val album: String?,
    val genre: String?,
    val year: Int?,
    val durationMs: Long?,
    val coverUrl: String?,
    val score: Double = 0.0,
) {
    val confident: Boolean get() = score >= CONFIDENT_SCORE
}

const val CONFIDENT_SCORE = 0.85

/** Pontua o candidato contra o que se sabe da faixa local. */
fun Candidate.scored(guess: NameCleaner.Guess, durationMs: Long): Candidate {
    val titleScore = NameCleaner.similarity(title, guess.title)
    val artistScore = guess.artist?.let { NameCleaner.similarity(artist, it) }
    var score = if (artistScore != null) 0.6 * titleScore + 0.4 * artistScore else 0.8 * titleScore
    val remote = this.durationMs
    if (remote != null && remote > 0 && durationMs > 0) {
        val diff = kotlin.math.abs(remote - durationMs)
        score += when {
            diff <= 3_000 -> 0.15
            diff <= 8_000 -> 0.0
            else -> -0.35
        }
    } else {
        score -= 0.1
    }
    return copy(score = score.coerceIn(0.0, 1.0))
}

object Parsers {
    private fun JSONObject.text(name: String): String? =
        optString(name, "").takeIf { it.isNotBlank() && it != "null" }

    private fun year(date: String?): Int? = date?.take(4)?.toIntOrNull()

    private inline fun JSONArray?.objects(block: (JSONObject) -> Candidate?): List<Candidate> {
        if (this == null) return emptyList()
        return (0 until length()).mapNotNull { index -> optJSONObject(index)?.let(block) }
    }

    fun deezer(json: String): List<Candidate> = JSONObject(json).optJSONArray("data").objects { item ->
        val title = item.text("title") ?: return@objects null
        val artist = item.optJSONObject("artist")?.text("name") ?: return@objects null
        val album = item.optJSONObject("album")
        Candidate(
            source = "deezer",
            title = title,
            artist = artist,
            album = album?.text("title"),
            genre = null,
            year = null,
            durationMs = item.optLong("duration", 0L).takeIf { it > 0 }?.times(1000),
            coverUrl = album?.text("cover_xl") ?: album?.text("cover_big"),
        )
    }

    fun itunes(json: String): List<Candidate> = JSONObject(json).optJSONArray("results").objects { item ->
        val title = item.text("trackName") ?: return@objects null
        val artist = item.text("artistName") ?: return@objects null
        Candidate(
            source = "itunes",
            title = title,
            artist = artist,
            album = item.text("collectionName"),
            genre = item.text("primaryGenreName"),
            year = year(item.text("releaseDate")),
            durationMs = item.optLong("trackTimeMillis", 0L).takeIf { it > 0 },
            coverUrl = item.text("artworkUrl100")?.replace("100x100bb", "1000x1000bb"),
        )
    }

    fun musicBrainz(json: String): List<Candidate> = JSONObject(json).optJSONArray("recordings").objects { item ->
        val title = item.text("title") ?: return@objects null
        val artist = item.optJSONArray("artist-credit")?.optJSONObject(0)?.text("name")
            ?: return@objects null
        val release = item.optJSONArray("releases")?.optJSONObject(0)
        Candidate(
            source = "musicbrainz",
            title = title,
            artist = artist,
            album = release?.text("title"),
            genre = null,
            year = year(item.text("first-release-date")),
            durationMs = item.optLong("length", 0L).takeIf { it > 0 },
            coverUrl = release?.text("id")?.let { "https://coverartarchive.org/release/$it/front-500" },
        )
    }

    /** Letra da LRCLIB: prefere a sincronizada. */
    fun lrclib(json: String): String? {
        val trimmed = json.trim()
        val item = if (trimmed.startsWith("[")) {
            val array = JSONArray(trimmed)
            val all = (0 until array.length()).mapNotNull { array.optJSONObject(it) }
            all.firstOrNull { it.text("syncedLyrics") != null } ?: all.firstOrNull()
        } else {
            JSONObject(trimmed)
        } ?: return null
        return item.text("syncedLyrics") ?: item.text("plainLyrics")
    }
}
