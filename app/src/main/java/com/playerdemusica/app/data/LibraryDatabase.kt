package com.playerdemusica.app.data

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

/** Cache do MediaStore. Pode ser apagado e refeito a qualquer momento. */
@Dao
interface TrackDao {
    @Query("SELECT * FROM tracks")
    fun observeAll(): Flow<List<Track>>

    @Query("SELECT * FROM tracks")
    suspend fun getAll(): List<Track>

    @Query("SELECT * FROM tracks WHERE id = :id")
    suspend fun get(id: Long): Track?

    @Query("DELETE FROM tracks")
    suspend fun clear()

    @Insert
    suspend fun insert(tracks: List<Track>)

    @Transaction
    suspend fun replaceAll(tracks: List<Track>) {
        clear()
        insert(tracks)
    }
}

@Database(entities = [Track::class], version = 2, exportSchema = false)
abstract class LibraryDatabase : RoomDatabase() {
    abstract fun trackDao(): TrackDao
}
