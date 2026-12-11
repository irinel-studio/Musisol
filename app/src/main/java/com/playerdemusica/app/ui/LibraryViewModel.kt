package com.playerdemusica.app.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.playerdemusica.app.data.Library
import com.playerdemusica.app.data.MusicRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class LibraryViewModel @Inject constructor(
    private val repository: MusicRepository,
) : ViewModel() {

    val library: StateFlow<Library?> = repository.library
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _syncing = MutableStateFlow(false)
    val syncing = _syncing.asStateFlow()

    fun sync() {
        viewModelScope.launch {
            _syncing.value = true
            try {
                repository.sync()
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

    fun setMinSeconds(seconds: Int) {
        viewModelScope.launch { repository.setMinSeconds(seconds) }
    }

    fun setHideVoiceFolders(hide: Boolean) {
        viewModelScope.launch { repository.setHideVoiceFolders(hide) }
    }

    fun setFolderHidden(folder: String, hidden: Boolean) {
        viewModelScope.launch { repository.setFolderHidden(folder, hidden) }
    }
}
