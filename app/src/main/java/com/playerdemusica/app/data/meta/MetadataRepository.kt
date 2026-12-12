package com.playerdemusica.app.data.meta

import android.app.PendingIntent
import android.content.ContentUris
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.provider.MediaStore
import android.util.Log
import android.util.Size
import com.playerdemusica.app.data.AppSettings
import com.playerdemusica.app.data.MusicRepository
import com.playerdemusica.app.data.Track
import com.playerdemusica.app.data.TrackEdit
import com.playerdemusica.app.data.UserDao
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class LookupProgress(
    val running: Boolean = false,
    val done: Int = 0,
    val total: Int = 0,
    val updated: Int = 0,
)

/** Correções de informação: busca online, editor manual e gravação nas tags. */
@Singleton
class MetadataRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val music: MusicRepository,
    private val user: UserDao,
    private val lookup: MetadataLookup,
    private val artwork: ArtworkStore,
    private val tags: TagFiles,
    private val settings: AppSettings,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var job: Job? = null
    private var autoStarted = false

    private val _progress = MutableStateFlow(LookupProgress())
    val progress: StateFlow<LookupProgress> = _progress.asStateFlow()

    suspend fun search(track: Track): List<Candidate> = lookup.search(track)

    suspend fun apply(track: Track, candidate: Candidate) {
        val cover = candidate.coverUrl?.let { lookup.download(it) }?.let { artwork.save(track.id, it) }
        val current = user.edit(track.id)
        user.saveEdit(
            TrackEdit(
                trackId = track.id,
                title = candidate.title,
                artist = candidate.artist,
                album = candidate.album ?: current?.album,
                genre = candidate.genre ?: current?.genre,
                year = candidate.year ?: current?.year,
                artworkPath = cover?.first ?: current?.artworkPath,
                source = candidate.source,
                updatedAt = System.currentTimeMillis(),
            ),
        )
    }

    suspend fun saveManual(
        trackId: Long,
        title: String,
        artist: String?,
        album: String?,
        genre: String?,
        year: Int?,
        cover: Uri?,
    ) {
        val current = user.edit(trackId)
        val path = cover?.let { artwork.saveFromUri(trackId, it)?.first } ?: current?.artworkPath
        user.saveEdit(
            TrackEdit(
                trackId = trackId,
                title = title,
                artist = artist,
                album = album,
                genre = genre,
                year = year,
                artworkPath = path,
                source = "manual",
                updatedAt = System.currentTimeMillis(),
            ),
        )
    }

    suspend fun clear(trackId: Long) {
        user.deleteEdit(trackId)
        artwork.delete(trackId)
    }

    suspend fun editedIds(): List<Long> = user.editIds()

    fun writeRequest(ids: List<Long>): PendingIntent = tags.writeRequest(
        ids.map { ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, it) },
    )

    /** Grava as correções nos arquivos. Só chamar após o usuário autorizar. */
    suspend fun writeToFiles(ids: List<Long>): Int {
        var written = 0
        ids.forEach { id ->
            val track = music.track(id) ?: return@forEach
            if (tags.write(track, artwork.read(track.artworkPath))) written++
        }
        return written
    }

    fun startLibraryLookup() {
        if (job?.isActive == true) return
        job = scope.launch {
            val library = music.library.first()
            val edited = user.editIds().toSet()
            val targets = library.songs.filter { it.id !in edited && needsInfo(it) }
            var updated = 0
            _progress.value = LookupProgress(true, 0, targets.size, 0)
            targets.forEachIndexed { index, track ->
                try {
                    val best = lookup.search(track).firstOrNull()
                    if (best != null && best.confident) {
                        apply(track, best)
                        updated++
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.w("MetadataRepository", "Falha em ${track.id}", e)
                }
                _progress.value = LookupProgress(true, index + 1, targets.size, updated)
                delay(700)
            }
            _progress.update { it.copy(running = false) }
        }
    }

    fun cancelLibraryLookup() {
        job?.cancel()
        _progress.update { it.copy(running = false) }
    }

    /** Roda a busca da biblioteca uma vez por sessão, se o usuário ativou e há Wi-Fi. */
    suspend fun autoLookupIfAllowed() {
        if (autoStarted) return
        val prefs = settings.values.first()
        if (!prefs.online || !prefs.autoLookupOnWifi || !onUnmeteredNetwork()) return
        autoStarted = true
        startLibraryLookup()
    }

    private fun onUnmeteredNetwork(): Boolean {
        val manager = context.getSystemService(ConnectivityManager::class.java) ?: return false
        val capabilities = manager.getNetworkCapabilities(manager.activeNetwork) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED) &&
            capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    private suspend fun needsInfo(track: Track): Boolean {
        if (track.artist == null || NameCleaner.looksLikeFileName(track.title)) return true
        return !hasArtwork(track)
    }

    private suspend fun hasArtwork(track: Track): Boolean = withContext(Dispatchers.IO) {
        try {
            context.contentResolver.loadThumbnail(track.uri, Size(64, 64), null)
            true
        } catch (e: Exception) {
            false
        }
    }
}
