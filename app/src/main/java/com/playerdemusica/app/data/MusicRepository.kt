package com.playerdemusica.app.data

import android.net.Uri
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

data class ImportResult(val name: String, val found: Int, val total: Int)

@Singleton
class MusicRepository @Inject constructor(
    private val dao: TrackDao,
    private val user: UserDao,
    private val scanner: MediaStoreScanner,
    private val settings: FilterSettings,
    private val files: PlaylistFiles,
) {
    private val syncing = Mutex()

    private val userData: Flow<UserData> = combine(
        user.favoriteIds(),
        user.playStats(),
        user.playlists(),
        user.entries(),
        user.edits(),
    ) { favorites, stats, playlists, entries, edits ->
        UserData(
            favorites = favorites.toSet(),
            plays = stats.associateBy { it.trackId },
            playlists = playlists,
            entries = entries,
            edits = edits.associateBy { it.trackId },
        )
    }.combine(user.smartLists()) { data, smart -> data.copy(smartLists = smart) }

    val library: Flow<Library> =
        combine(dao.observeAll(), settings.filters, userData) { tracks, filters, data ->
            buildLibrary(tracks, filters, data)
        }.flowOn(Dispatchers.Default)

    val favoriteIds: Flow<Set<Long>> = user.favoriteIds().map { it.toSet() }

    /** Atualiza o cache. Só chamar com a permissão de áudio concedida. */
    suspend fun sync() = syncing.withLock {
        dao.replaceAll(scanner.scan())
    }

    /** Faixa com as correções do usuário aplicadas. */
    suspend fun track(id: Long): Track? {
        val track = dao.get(id) ?: return null
        return user.edit(id)?.let(track::withEdit) ?: track
    }

    suspend fun setMinSeconds(seconds: Int) = settings.setMinSeconds(seconds)

    suspend fun setHideVoiceFolders(hide: Boolean) = settings.setHideVoiceFolders(hide)

    suspend fun setFolderHidden(folder: String, hidden: Boolean) =
        settings.setFolderHidden(folder, hidden)

    suspend fun toggleFavorite(id: Long) {
        if (user.isFavorite(id)) {
            user.removeFavorite(id)
        } else {
            user.addFavorite(Favorite(id, System.currentTimeMillis()))
        }
    }

    suspend fun countPlay(id: Long) = user.countPlay(id, System.currentTimeMillis())

    suspend fun clearPlayStats() = user.clearPlayStats()

    suspend fun backup(uri: Uri) {
        val current = library.first()
        val data = BackupData(
            current.favorites.map(Backup::song),
            current.playlists.map { playlist -> playlist.name to playlist.tracks.map(Backup::song) },
            current.smartLists.map { it.rule }.filter { it.id > 0 },
        )
        files.write(uri, Backup.write(data))
    }

    /** Traz favoritas e listas de volta sem apagar nada; devolve quantas listas foram criadas. */
    suspend fun restore(uri: Uri): Int {
        val data = Backup.read(files.read(uri).second)
        val current = library.first()
        Backup.match(data.favorites, current.songs)
            .filter { it.id !in current.favoriteIds }
            .forEach { user.addFavorite(Favorite(it.id, System.currentTimeMillis())) }
        val existing = current.playlists.map { it.name }.toSet()
        val new = data.playlists.filter { it.first !in existing }
        new.forEach { (name, songs) -> createPlaylist(name, Backup.match(songs, current.songs).map { it.id }) }
        val rules = current.smartLists.map { it.rule.name }.toSet()
        val newRules = data.smartLists.filter { it.name !in rules }
        newRules.forEach { user.saveSmartList(it) }
        return new.size + newRules.size
    }

    suspend fun saveSmartList(list: SmartList) = user.saveSmartList(list)

    suspend fun deleteSmartList(id: Long) = user.deleteSmartList(id)

    suspend fun createPlaylist(name: String, trackIds: List<Long>): Long =
        user.createPlaylist(name, System.currentTimeMillis(), trackIds)

    suspend fun addToPlaylist(id: Long, trackIds: List<Long>) = user.appendTracks(id, trackIds)

    suspend fun removeFromPlaylist(id: Long, trackId: Long) =
        user.setTracks(id, user.trackIds(id).filter { it != trackId })

    suspend fun renamePlaylist(id: Long, name: String) = user.renamePlaylist(id, name)

    suspend fun deletePlaylist(id: Long) = user.deletePlaylist(id)

    suspend fun importPlaylist(uri: Uri): ImportResult {
        val (name, text) = files.read(uri)
        val entries = M3u.parse(text)
        val tracks = M3u.match(entries, dao.getAll())
        createPlaylist(name, tracks.map { it.id })
        return ImportResult(name, tracks.size, entries.size)
    }

    suspend fun exportPlaylist(id: Long, uri: Uri) {
        val all = dao.getAll().associateBy { it.id }
        val tracks = user.trackIds(id).mapNotNull(all::get)
        files.write(uri, M3u.write(tracks))
    }
}
