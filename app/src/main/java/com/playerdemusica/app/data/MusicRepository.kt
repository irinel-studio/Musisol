package com.playerdemusica.app.data

import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

@Singleton
class MusicRepository @Inject constructor(
    private val dao: TrackDao,
    private val scanner: MediaStoreScanner,
    private val settings: FilterSettings,
) {
    private val syncing = Mutex()

    val library: Flow<Library> =
        combine(dao.observeAll(), settings.filters, ::buildLibrary).flowOn(Dispatchers.Default)

    /** Atualiza o cache. Só chamar com a permissão de áudio concedida. */
    suspend fun sync() = syncing.withLock {
        dao.replaceAll(scanner.scan())
    }

    suspend fun setMinSeconds(seconds: Int) = settings.setMinSeconds(seconds)

    suspend fun setHideVoiceFolders(hide: Boolean) = settings.setHideVoiceFolders(hide)

    suspend fun setFolderHidden(folder: String, hidden: Boolean) =
        settings.setFolderHidden(folder, hidden)
}
