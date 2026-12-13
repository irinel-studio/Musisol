package com.playerdemusica.app.data

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DataModule {
    /** Só cache: pode ser recriado do zero quando o formato muda. */
    @Provides
    @Singleton
    fun libraryDatabase(@ApplicationContext context: Context): LibraryDatabase =
        Room.databaseBuilder(context, LibraryDatabase::class.java, "library.db")
            .fallbackToDestructiveMigration(true)
            .build()

    @Provides
    @Singleton
    fun userDatabase(@ApplicationContext context: Context): UserDatabase =
        Room.databaseBuilder(context, UserDatabase::class.java, "user.db")
            .addMigrations(USER_MIGRATION_1_2)
            .build()

    @Provides
    fun trackDao(database: LibraryDatabase): TrackDao = database.trackDao()

    @Provides
    fun userDao(database: UserDatabase): UserDao = database.userDao()
}
