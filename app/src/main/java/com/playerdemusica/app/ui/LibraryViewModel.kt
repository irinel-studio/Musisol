package com.playerdemusica.app.ui

import android.app.PendingIntent
import android.net.Uri
import android.util.Log
import androidx.datastore.preferences.core.Preferences
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.playerdemusica.app.data.AppPrefs
import com.playerdemusica.app.data.AppSettings
import com.playerdemusica.app.data.EqSettings
import com.playerdemusica.app.data.Effects
import com.playerdemusica.app.data.Library
import com.playerdemusica.app.data.MusicRepository
import com.playerdemusica.app.data.ReduceMotion
import com.playerdemusica.app.data.ReplayGainMode
import com.playerdemusica.app.data.Track
import com.playerdemusica.app.data.lyrics.Lyrics
import com.playerdemusica.app.data.SmartList
import com.playerdemusica.app.data.lyrics.LyricsRepository
import com.playerdemusica.app.data.meta.Candidate
import com.playerdemusica.app.data.meta.LookupProgress
import com.playerdemusica.app.data.meta.MetadataRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class LibraryViewModel @Inject constructor(
    private val repository: MusicRepository,
    private val metadata: MetadataRepository,
    private val lyricsRepository: LyricsRepository,
    private val settings: AppSettings,
) : ViewModel() {

    val library: StateFlow<Library?> = repository.library
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val prefs: StateFlow<AppPrefs> = settings.values
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppPrefs())

    val lookupProgress: StateFlow<LookupProgress> = metadata.progress

    private val _syncing = MutableStateFlow(false)
    val syncing = _syncing.asStateFlow()

    private val _messages = Channel<String>(Channel.BUFFERED)

    /** Avisos curtos para o usuário. */
    val messages: Flow<String> = _messages.receiveAsFlow()

    private val _writeRequests = Channel<PendingIntent>(Channel.BUFFERED)

    /** Pedidos de permissão do Android para gravar nos arquivos. */
    val writeRequests: Flow<PendingIntent> = _writeRequests.receiveAsFlow()
    private var pendingWrite: List<Long> = emptyList()

    fun sync() {
        viewModelScope.launch {
            _syncing.value = true
            try {
                repository.sync()
                metadata.autoLookupIfAllowed()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Mantém o cache anterior se a leitura falhar.
                Log.e("LibraryViewModel", "Falha ao ler as músicas", e)
            } finally {
                _syncing.value = false
            }
        }
    }

    fun rescan() = run("Não foi possível reler a biblioteca", "Biblioteca relida") { repository.sync() }

    /** Roda uma ação e avisa o usuário se ela falhar. */
    private fun run(failure: String, success: String? = null, action: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                action()
                if (success != null) _messages.send(success)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("LibraryViewModel", failure, e)
                _messages.send(failure)
            }
        }
    }

    fun setMinSeconds(seconds: Int) = run("Não foi possível salvar") {
        repository.setMinSeconds(seconds)
    }

    fun setHideVoiceFolders(hide: Boolean) = run("Não foi possível salvar") {
        repository.setHideVoiceFolders(hide)
    }

    fun setFolderHidden(folder: String, hidden: Boolean) = run("Não foi possível salvar") {
        repository.setFolderHidden(folder, hidden)
    }

    fun toggleFavorite(id: Long) = run("Não foi possível favoritar") {
        repository.toggleFavorite(id)
    }

    fun createPlaylist(name: String, trackIds: List<Long>) =
        run("Não foi possível criar a playlist", "Playlist \"$name\" criada") {
            repository.createPlaylist(name, trackIds)
        }

    fun addToPlaylist(id: Long, trackIds: List<Long>) =
        run("Não foi possível adicionar", "Adicionada à playlist") {
            repository.addToPlaylist(id, trackIds)
        }

    fun removeFromPlaylist(id: Long, trackId: Long) = run("Não foi possível remover") {
        repository.removeFromPlaylist(id, trackId)
    }

    fun renamePlaylist(id: Long, name: String) = run("Não foi possível renomear") {
        repository.renamePlaylist(id, name)
    }

    fun deletePlaylist(id: Long) = run("Não foi possível excluir", "Playlist excluída") {
        repository.deletePlaylist(id)
    }

    fun saveSmartList(list: SmartList) = run("Não foi possível guardar a lista", "Lista \"${list.name}\" guardada") {
        repository.saveSmartList(list)
    }

    fun deleteSmartList(id: Long) = run("Não foi possível excluir", "Lista excluída") {
        repository.deleteSmartList(id)
    }

    fun importPlaylist(uri: Uri) {
        viewModelScope.launch {
            try {
                val result = repository.importPlaylist(uri)
                _messages.send("\"${result.name}\": ${result.found} de ${result.total} músicas encontradas")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("LibraryViewModel", "Falha ao importar", e)
                _messages.send("Não foi possível importar a playlist")
            }
        }
    }

    fun exportPlaylist(id: Long, uri: Uri) =
        run("Não foi possível exportar", "Playlist exportada") {
            repository.exportPlaylist(id, uri)
        }

    // Informações e capas

    suspend fun searchOnline(track: Track): List<Candidate> = if (online()) metadata.search(track) else emptyList()

    /** Avisa quando o usuário pede algo da internet com a busca desligada. */
    private suspend fun online(): Boolean {
        if (prefs.value.online) return true
        _messages.send("A busca na internet está desligada nos ajustes")
        return false
    }

    fun applyCandidate(track: Track, candidate: Candidate, writeToFile: Boolean) =
        run("Não foi possível aplicar", "Informações atualizadas") {
            metadata.apply(track, candidate)
            if (writeToFile) requestWrite(listOf(track.id))
        }

    fun saveEdit(
        track: Track,
        title: String,
        artist: String?,
        album: String?,
        genre: String?,
        year: Int?,
        cover: Uri?,
        writeToFile: Boolean,
    ) = run("Não foi possível salvar", "Informações salvas") {
        metadata.saveManual(track.id, title, artist, album, genre, year, cover)
        if (cover != null) clearArtworkCache()
        if (writeToFile) requestWrite(listOf(track.id))
    }

    fun clearEdit(track: Track) = run("Não foi possível desfazer", "Correções removidas") {
        metadata.clear(track.id)
        clearArtworkCache()
    }

    fun writeAllEdits() = run("Não foi possível gravar") {
        val ids = metadata.editedIds()
        if (ids.isEmpty()) _messages.send("Nenhuma correção para gravar") else requestWrite(ids)
    }

    private suspend fun requestWrite(ids: List<Long>) {
        pendingWrite = ids
        _writeRequests.send(metadata.writeRequest(ids))
    }

    /** Resposta do Android ao pedido de gravação. */
    fun onWritePermission(granted: Boolean) {
        val ids = pendingWrite
        pendingWrite = emptyList()
        if (!granted || ids.isEmpty()) return
        run("Não foi possível gravar nos arquivos") {
            val written = metadata.writeToFiles(ids)
            _messages.send("$written de ${ids.size} arquivos atualizados")
        }
    }

    fun startLibraryLookup() {
        viewModelScope.launch { if (online()) metadata.startLibraryLookup() }
    }

    fun cancelLibraryLookup() = metadata.cancelLibraryLookup()

    // Letras

    suspend fun lyrics(track: Track): Lyrics? = lyricsRepository.load(track)

    suspend fun lyricsOnline(track: Track): Lyrics? = if (online()) lyricsRepository.fetchOnline(track) else null

    suspend fun importLyrics(track: Track, uri: Uri): Lyrics? = lyricsRepository.import(track, uri)

    fun forgetLyrics(track: Track) = run("Não foi possível remover a letra") {
        lyricsRepository.forget(track)
    }

    fun setLyricsFolder(uri: Uri) = run("Não foi possível usar a pasta", "Pasta de letras definida") {
        lyricsRepository.setFolder(uri)
    }

    suspend fun track(id: Long): Track? = repository.track(id)

    fun clearPlayStats() = run("Não foi possível apagar", "Contagens apagadas") { repository.clearPlayStats() }

    fun backup(uri: Uri) = run("Não foi possível guardar", "Cópia guardada") { repository.backup(uri) }

    fun restore(uri: Uri) {
        viewModelScope.launch {
            try {
                val lists = repository.restore(uri)
                _messages.send("Cópia restaurada: $lists listas novas")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("LibraryViewModel", "Falha ao restaurar", e)
                _messages.send("Esse arquivo não é uma cópia do Musisol")
            }
        }
    }

    // Preferências

    fun <T> set(key: Preferences.Key<T>, value: T) = run("Não foi possível salvar") { settings.set(key, value) }


    fun setEq(eq: EqSettings) = run("Não foi possível salvar") { settings.setEq(eq) }

    fun setAutoLookup(enabled: Boolean) = run("Não foi possível salvar") { settings.setAutoLookup(enabled) }

    fun setEffects(effects: Effects) = run("Não foi possível salvar") { settings.setEffects(effects) }

    fun setVisualizerDelay(ms: Int) = run("Não foi possível salvar") { settings.setVisualizerDelay(ms) }

    fun setFadeSeconds(seconds: Int) = run("Não foi possível salvar") { settings.setFadeSeconds(seconds) }

    fun setSeekBackSeconds(seconds: Int) = run("Não foi possível salvar") { settings.setSeekBackSeconds(seconds) }

    fun setSeekForwardSeconds(seconds: Int) = run("Não foi possível salvar") { settings.setSeekForwardSeconds(seconds) }

    fun setPreviousRestartSeconds(seconds: Int) =
        run("Não foi possível salvar") { settings.setPreviousRestartSeconds(seconds) }

    fun setPlaybackSpeed(speed: Float) = run("Não foi possível salvar") { settings.setPlaybackSpeed(speed) }

    fun setPitchSemitones(semitones: Int) = run("Não foi possível salvar") { settings.setPitchSemitones(semitones) }

    fun setReplayGain(mode: ReplayGainMode) = run("Não foi possível salvar") { settings.setReplayGain(mode) }

    fun setResumeOnHeadset(enabled: Boolean) = run("Não foi possível salvar") { settings.setResumeOnHeadset(enabled) }

    fun setReduceMotion(mode: ReduceMotion) = run("Não foi possível salvar") { settings.setReduceMotion(mode) }
}
