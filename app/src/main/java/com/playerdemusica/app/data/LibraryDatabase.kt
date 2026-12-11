package com.playerdemusica.app.data

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface TrackDao {
    @Query("SELECT * FROM tracks")
    fun observeAll(): Flow<List<Track>>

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

@Database(entities = [Track::class], version = 1, exportSchema = false)
abstract class LibraryDatabase : RoomDatabase() {
    abstract fun trackDao(): TrackDao
}
