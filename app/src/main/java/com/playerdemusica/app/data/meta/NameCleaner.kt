package com.playerdemusica.app.data.meta

import com.playerdemusica.app.data.searchKey

/** Transforma nomes bagunçados de arquivo em algo pesquisável. */
object NameCleaner {
    data class Guess(val artist: String?, val title: String)

    private val EXTENSION = Regex("\\.(mp3|flac|m4a|mp4|ogg|oga|opus|wav|aac|wma|alac|aiff?)$", RegexOption.IGNORE_CASE)
    private val JUNK_BRACKETS = Regex(
        "[(\\[{][^)\\]}]*(official|oficial|video|vídeo|clipe|clip|audio|áudio|lyric|letra|visualizer|" +
            "\\bhd\\b|\\bhq\\b|\\b4k\\b|kbps|\\bmv\\b|download|free)[^)\\]}]*[)\\]}]",
        RegexOption.IGNORE_CASE,
    )
    private val TRACK_NUMBER = Regex("^\\s*(cd\\s*\\d+\\s*)?\\d{1,3}\\s*([-._)]\\s*|\\s+)")
    private val SITES = Regex("\\b(www\\.)?[\\w-]+\\.(com|net|org|br|info|me)\\b", RegexOption.IGNORE_CASE)
    private val SPACES = Regex("\\s+")
    private val GENERIC = Regex("^(audio|track|faixa|musica|música|song|rec|record|unknown|desconhecido)?[\\s_-]*\\d*$", RegexOption.IGNORE_CASE)

    fun clean(text: String): String = text
        .replace(EXTENSION, "")
        .replace('_', ' ')
        .replace(JUNK_BRACKETS, " ")
        .replace(SITES, " ")
        .replace(TRACK_NUMBER, "")
        .replace(SPACES, " ")
        .trim(' ', '-', '.', '–')

    /** Verdadeiro para títulos que são só o nome do arquivo, como "audio_01". */
    fun looksLikeFileName(title: String): Boolean {
        val trimmed = title.trim()
        return EXTENSION.containsMatchIn(trimmed) ||
            GENERIC.matches(trimmed.replace('_', ' ')) ||
            (trimmed.contains('_') && !trimmed.contains(' '))
    }

    /** Melhor palpite de artista e título a partir das tags e do nome do arquivo. */
    fun guess(fileName: String, title: String?, artist: String?): Guess {
        val usableTitle = title?.takeUnless { it.isBlank() || looksLikeFileName(it) }
        val source = clean(usableTitle ?: fileName)
        val parts = source.split(" - ", " – ", " — ", limit = 2)
        return if (artist == null && parts.size == 2 && parts[0].isNotBlank() && parts[1].isNotBlank()) {
            Guess(parts[0].trim(), parts[1].trim())
        } else {
            Guess(artist, source.ifBlank { clean(fileName) })
        }
    }

    /** Semelhança entre 0 e 1, ignorando acentos, caixa e pontuação. */
    fun similarity(a: String, b: String): Double {
        val left = tokens(a)
        val right = tokens(b)
        if (left.isEmpty() || right.isEmpty()) return 0.0
        val common = left.intersect(right).size.toDouble()
        val jaccard = common / left.union(right).size
        val containment = common / minOf(left.size, right.size)
        return 0.5 * jaccard + 0.5 * containment
    }

    private fun tokens(text: String): Set<String> =
        clean(text).searchKey().split(Regex("[^\\p{L}\\p{N}]+")).filter { it.isNotEmpty() }.toSet()
}
