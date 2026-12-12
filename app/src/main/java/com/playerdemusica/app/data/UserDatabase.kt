package com.playerdemusica.app.data

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

/*
 * Dados do usuário: nunca são apagados por mudança de versão.
 * Ao alterar estas tabelas, escreva uma Migration.
 */

@Entity(tableName = "favorites")
data class Favorite(@PrimaryKey val trackId: Long, val addedAt: Long)

@Entity(tableName = "play_stats")
data class PlayStat(@PrimaryKey val trackId: Long, val count: Int, val lastPlayed: Long)

@Entity(tableName = "playlists")
data class Playlist(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val createdAt: Long,
)

@Entity(
    tableName = "playlist_entries",
    primaryKeys = ["playlistId", "position"],
    indices = [Index("playlistId")],
)
data class PlaylistEntry(val playlistId: Long, val position: Int, val trackId: Long)

/** Correções de informação; campos nulos mantêm o que veio do arquivo. */
@Entity(tableName = "track_edits")
data class TrackEdit(
    @PrimaryKey val trackId: Long,
    val title: String? = null,
    val artist: String? = null,
    val album: String? = null,
    val genre: String? = null,
    val year: Int? = null,
    val artworkPath: String? = null,
    /** "manual", "deezer", "itunes" ou "musicbrainz". */
    val source: String,
    val updatedAt: Long,
)

/** Letra salva pelo app: importada de .lrc ou baixada. */
@Entity(tableName = "lyrics")
data class SavedLyrics(@PrimaryKey val trackId: Long, val text: String, val source: String)

@Dao
interface UserDao {
    @Query("SELECT trackId FROM favorites")
    fun favoriteIds(): Flow<List<Long>>

    @Query("SELECT EXISTS(SELECT 1 FROM favorites WHERE trackId = :id)")
    suspend fun isFavorite(id: Long): Boolean

    @Upsert
    suspend fun addFavorite(favorite: Favorite)

    @Query("DELETE FROM favorites WHERE trackId = :id")
    suspend fun removeFavorite(id: Long)

    @Query("SELECT * FROM play_stats")
    fun playStats(): Flow<List<PlayStat>>

    @Query("SELECT * FROM play_stats WHERE trackId = :id")
    suspend fun playStat(id: Long): PlayStat?

    @Upsert
    suspend fun savePlayStat(stat: PlayStat)

    @Transaction
    suspend fun countPlay(id: Long, now: Long) {
        val count = playStat(id)?.count ?: 0
        savePlayStat(PlayStat(id, count + 1, now))
    }

    @Query("DELETE FROM play_stats")
    suspend fun clearPlayStats()

    @Query("SELECT * FROM playlists")
    fun playlists(): Flow<List<Playlist>>

    @Query("SELECT * FROM playlist_entries ORDER BY playlistId, position")
    fun entries(): Flow<List<PlaylistEntry>>

    @Query("SELECT trackId FROM playlist_entries WHERE playlistId = :id ORDER BY position")
    suspend fun trackIds(id: Long): List<Long>

    @Insert
    suspend fun insertPlaylist(playlist: Playlist): Long

    @Query("UPDATE playlists SET name = :name WHERE id = :id")
    suspend fun renamePlaylist(id: Long, name: String)

    @Query("DELETE FROM playlists WHERE id = :id")
    suspend fun deletePlaylistRow(id: Long)

    @Query("DELETE FROM playlist_entries WHERE playlistId = :id")
    suspend fun clearEntries(id: Long)

    @Insert
    suspend fun insertEntries(entries: List<PlaylistEntry>)

    @Transaction
    suspend fun setTracks(id: Long, trackIds: List<Long>) {
        clearEntries(id)
        insertEntries(trackIds.mapIndexed { position, trackId -> PlaylistEntry(id, position, trackId) })
    }

    @Transaction
    suspend fun appendTracks(id: Long, trackIds: List<Long>) {
        setTracks(id, trackIds(id) + trackIds)
    }

    @Transaction
    suspend fun createPlaylist(name: String, now: Long, trackIds: List<Long>): Long {
        val id = insertPlaylist(Playlist(name = name, createdAt = now))
        setTracks(id, trackIds)
        return id
    }

    @Transaction
    suspend fun deletePlaylist(id: Long) {
        clearEntries(id)
        deletePlaylistRow(id)
    }

    @Query("SELECT * FROM track_edits")
    fun edits(): Flow<List<TrackEdit>>

    @Query("SELECT * FROM track_edits WHERE trackId = :id")
    suspend fun edit(id: Long): TrackEdit?

    @Upsert
    suspend fun saveEdit(edit: TrackEdit)

    @Query("DELETE FROM track_edits WHERE trackId = :id")
    suspend fun deleteEdit(id: Long)

    @Query("SELECT trackId FROM track_edits")
    suspend fun editIds(): List<Long>

    @Query("SELECT * FROM lyrics WHERE trackId = :id")
    suspend fun lyrics(id: Long): SavedLyrics?

    @Upsert
    suspend fun saveLyrics(lyrics: SavedLyrics)

    @Query("DELETE FROM lyrics WHERE trackId = :id")
    suspend fun deleteLyrics(id: Long)
}

@Database(
    entities = [
        Favorite::class,
        PlayStat::class,
        Playlist::class,
        PlaylistEntry::class,
        TrackEdit::class,
        SavedLyrics::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class UserDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
}
