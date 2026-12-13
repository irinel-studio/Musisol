package com.playerdemusica.app.data

import java.text.Collator
import java.text.Normalizer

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

data class PlaylistView(val id: Long, val name: String, val tracks: List<Track>)

/** O que o usuário guardou: favoritas, contagens, playlists e correções. */
data class UserData(
    val favorites: Set<Long> = emptySet(),
    val plays: Map<Long, PlayStat> = emptyMap(),
    val playlists: List<Playlist> = emptyList(),
    val entries: List<PlaylistEntry> = emptyList(),
    val edits: Map<Long, TrackEdit> = emptyMap(),
    val smartLists: List<SmartList> = emptyList(),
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
    val favorites: List<Track> = emptyList(),
    val favoriteIds: Set<Long> = emptySet(),
    val mostPlayed: List<Track> = emptyList(),
    val playlists: List<PlaylistView> = emptyList(),
    /** Todas as faixas, com correções, inclusive as ocultas pelos filtros. */
    val byId: Map<Long, Track> = emptyMap(),
    val plays: Map<Long, PlayStat> = emptyMap(),
    /** As prontas primeiro, depois as do usuário. */
    val smartLists: List<SmartView> = emptyList(),
) {
    internal val searchIndex: List<Pair<Track, String>> by lazy {
        songs.map { it to listOfNotNull(it.title, it.artist, it.album).joinToString(" ").searchKey() }
    }
}

data class SearchResults(
    val songs: List<Track>,
    val albums: List<Group>,
    val artists: List<Group>,
) {
    val isEmpty: Boolean get() = songs.isEmpty() && albums.isEmpty() && artists.isEmpty()
}

private val VOICE_FOLDERS = listOf("WhatsApp", "Recordings", "Gravações", "Telegram")
private const val LIST_LIMIT = 100
private val MARKS = "\\p{Mn}+".toRegex()

/** Texto sem acentos e em minúsculas, para a busca. */
fun String.searchKey(): String =
    Normalizer.normalize(this, Normalizer.Form.NFD).replace(MARKS, "").lowercase()

fun countLabel(count: Int): String = if (count == 1) "1 música" else "$count músicas"

fun buildLibrary(
    all: List<Track>,
    filters: Filters,
    data: UserData = UserData(),
    now: Long = System.currentTimeMillis(),
): Library {
    val collator = Collator.getInstance()
    val byTitle = Comparator<Track> { a, b -> collator.compare(a.title, b.title) }

    val edited = all.map { track -> data.edits[track.id]?.let(track::withEdit) ?: track }
    val byId = edited.associateBy { it.id }
    val visible = edited.filter { it.isVisible(filters) }.sortedWith(byTitle)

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

    val entriesByList = data.entries.groupBy { it.playlistId }

    return Library(
        songs = visible,
        recent = visible.sortedByDescending { it.dateAdded }.take(LIST_LIMIT),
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
        favorites = visible.filter { it.id in data.favorites },
        favoriteIds = data.favorites,
        mostPlayed = data.plays.values
            .filter { it.count > 0 }
            .sortedWith(compareByDescending<PlayStat> { it.count }.thenByDescending { it.lastPlayed })
            .mapNotNull { byId[it.trackId] }
            .take(LIST_LIMIT),
        playlists = data.playlists
            .sortedWith { a, b -> collator.compare(a.name, b.name) }
            .map { playlist ->
                PlaylistView(
                    playlist.id,
                    playlist.name,
                    entriesByList[playlist.id].orEmpty().mapNotNull { byId[it.trackId] },
                )
            },
        byId = byId,
        plays = data.plays,
        smartLists = (BUILT_IN_SMART_LISTS + data.smartLists).map { rule ->
            SmartView(rule, applySmartList(rule, visible, data.plays, data.favorites, now))
        },
    )
}

fun Library.search(query: String, limit: Int = 60): SearchResults {
    val key = query.searchKey().trim()
    if (key.isEmpty()) return SearchResults(emptyList(), emptyList(), emptyList())
    return SearchResults(
        songs = searchIndex.asSequence().filter { it.second.contains(key) }.map { it.first }.take(limit).toList(),
        albums = albums.filter { it.name.searchKey().contains(key) }.take(20),
        artists = artists.filter { it.name.searchKey().contains(key) }.take(20),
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
