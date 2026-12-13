package com.playerdemusica.app.data

import kotlin.math.abs
import org.json.JSONArray
import org.json.JSONObject

/** Uma música na cópia: o caminho e, para quando o arquivo mudou de lugar, nome, artista e duração. */
data class BackupSong(val path: String, val title: String, val artist: String, val durationMs: Long)

data class BackupData(
    val favorites: List<BackupSong>,
    val playlists: List<Pair<String, List<BackupSong>>>,
    val smartLists: List<SmartList> = emptyList(),
)

/** Cópia das favoritas e das listas em um arquivo JSON. */
object Backup {
    fun song(track: Track) = BackupSong(track.relativePath, track.title, track.artist.orEmpty(), track.durationMs)

    fun write(data: BackupData): String {
        fun songs(list: List<BackupSong>) = JSONArray().apply {
            list.forEach {
                put(JSONObject().put("path", it.path).put("title", it.title).put("artist", it.artist).put("ms", it.durationMs))
            }
        }
        val playlists = JSONArray()
        data.playlists.forEach { (name, list) -> playlists.put(JSONObject().put("name", name).put("songs", songs(list))) }
        val smart = JSONArray()
        data.smartLists.forEach {
            smart.put(
                JSONObject().put("name", it.name).put("idleDays", it.idleDays).put("plays", it.plays)
                    .put("addedDays", it.addedDays).put("genre", it.genre).put("onlyFavorites", it.onlyFavorites)
                    .put("sort", it.sort).put("maxSize", it.maxSize),
            )
        }
        return JSONObject().put("musisol", 1).put("favorites", songs(data.favorites)).put("playlists", playlists)
            .put("smart", smart).toString()
    }

    /** Lança uma exceção se o arquivo não for uma cópia do Musisol. */
    fun read(text: String): BackupData {
        val root = JSONObject(text)
        require(root.has("musisol")) { "Não é uma cópia do Musisol" }
        fun songs(array: JSONArray) = List(array.length()) {
            val o = array.getJSONObject(it)
            BackupSong(o.optString("path"), o.optString("title"), o.optString("artist"), o.optLong("ms"))
        }
        val playlists = root.getJSONArray("playlists")
        // Cópias antigas não têm listas inteligentes.
        val smart = root.optJSONArray("smart") ?: JSONArray()
        return BackupData(
            songs(root.getJSONArray("favorites")),
            List(playlists.length()) {
                val o = playlists.getJSONObject(it)
                o.getString("name") to songs(o.getJSONArray("songs"))
            },
            List(smart.length()) {
                val o = smart.getJSONObject(it)
                SmartList(
                    name = o.getString("name"),
                    idleDays = o.optInt("idleDays"),
                    plays = o.optInt("plays"),
                    addedDays = o.optInt("addedDays"),
                    genre = if (o.isNull("genre")) null else o.getString("genre"),
                    onlyFavorites = o.optBoolean("onlyFavorites"),
                    sort = o.optInt("sort"),
                    maxSize = o.optInt("maxSize", 50),
                )
            },
        )
    }

    /** Acha as músicas no aparelho: primeiro pelo caminho, depois por nome, artista e duração. */
    fun match(songs: List<BackupSong>, tracks: List<Track>): List<Track> {
        val byPath = tracks.associateBy { it.relativePath }
        val byTitle = tracks.groupBy { it.title.searchKey() }
        return songs.mapNotNull { song ->
            byPath[song.path] ?: byTitle[song.title.searchKey()]?.firstOrNull {
                it.artist.orEmpty().searchKey() == song.artist.searchKey() && abs(it.durationMs - song.durationMs) < 3_000
            }
        }
    }
}
