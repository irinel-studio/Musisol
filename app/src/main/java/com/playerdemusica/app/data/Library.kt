package com.playerdemusica.app.data

import java.text.Collator

data class Filters(
    val minSeconds: Int = 30,
    val hideVoiceFolders: Boolean = true,
    val hiddenFolders: Set<String> = emptySet(),
)

/** Um álbum, artista, pasta ou gênero e as músicas dele. */
data class Group(
    val key: String,
    val name: String,
    val subtitle: String,
    val tracks: List<Track>,
)

data class Library(
    val songs: List<Track>,
    val recent: List<Track>,
    val albums: List<Group>,
    val artists: List<Group>,
    val folders: List<Group>,
    val genres: List<Group>,
    /** Todas as pastas com áudio, inclusive as ocultas, para a tela de ajustes. */
    val allFolders: List<String>,
    val filters: Filters,
)

private val VOICE_FOLDERS = listOf("WhatsApp", "Recordings", "Gravações", "Telegram")
private const val RECENT_LIMIT = 100

fun buildLibrary(all: List<Track>, filters: Filters): Library {
    val collator = Collator.getInstance()
    val byTitle = Comparator<Track> { a, b -> collator.compare(a.title, b.title) }

    val visible = all.filter { it.isVisible(filters) }.sortedWith(byTitle)

    fun groups(
        key: (Track) -> String,
        name: (Track) -> String,
        subtitle: (List<Track>) -> String = { countLabel(it.size) },
        order: Comparator<Track> = byTitle,
    ): List<Group> = visible
        .groupBy(key)
        .map { (groupKey, tracks) ->
            Group(groupKey, name(tracks.first()), subtitle(tracks), tracks.sortedWith(order))
        }
        .sortedWith { a, b -> collator.compare(a.name, b.name) }

    return Library(
        songs = visible,
        recent = visible.sortedByDescending { it.dateAdded }.take(RECENT_LIMIT),
        albums = groups(
            key = { it.albumId.toString() },
            name = { it.album ?: "Álbum desconhecido" },
            subtitle = { tracks ->
                val artists = tracks.mapNotNull { it.artist }.distinct()
                val artist = when (artists.size) {
                    0 -> "Artista desconhecido"
                    1 -> artists.first()
                    else -> "Vários artistas"
                }
                "$artist · ${countLabel(tracks.size)}"
            },
            order = compareBy<Track> { it.trackNumber }.then(byTitle),
        ),
        artists = groups(
            key = { it.artist.orEmpty() },
            name = { it.artist ?: "Artista desconhecido" },
        ),
        folders = groups(
            key = { it.folder },
            name = { it.folder.substringAfterLast('/').ifEmpty { "Armazenamento" } },
            subtitle = { "${it.first().folder} · ${countLabel(it.size)}" },
        ),
        genres = groups(
            key = { it.genre.orEmpty() },
            name = { it.genre ?: "Sem gênero" },
        ),
        allFolders = all.map { it.folder }.distinct().sortedWith(collator::compare),
        filters = filters,
    )
}

private fun Track.isVisible(filters: Filters): Boolean {
    if (durationMs < filters.minSeconds * 1000L) return false
    if (folder in filters.hiddenFolders) return false
    if (filters.hideVoiceFolders &&
        VOICE_FOLDERS.any { folder.contains(it, ignoreCase = true) }
    ) {
        return false
    }
    return true
}

private fun countLabel(count: Int): String = if (count == 1) "1 música" else "$count músicas"
