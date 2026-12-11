package com.playerdemusica.app.data.lyrics

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import android.util.Log
import androidx.core.net.toUri
import com.playerdemusica.app.data.AppSettings
import com.playerdemusica.app.data.SavedLyrics
import com.playerdemusica.app.data.Track
import com.playerdemusica.app.data.UserDao
import com.playerdemusica.app.data.meta.MetadataLookup
import com.playerdemusica.app.data.meta.TagFiles
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Procura a letra nesta ordem: salva pelo app, embutida no arquivo e .lrc na pasta
 * escolhida pelo usuário. O Android só deixa o app ler .lrc de uma pasta liberada.
 */
@Singleton
class LyricsRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val user: UserDao,
    private val tags: TagFiles,
    private val lookup: MetadataLookup,
    private val settings: AppSettings,
) {
    private val indexing = Mutex()
    private var index: Map<String, Uri> = emptyMap()
    private var indexedFolder: String? = null

    suspend fun load(track: Track): Lyrics? {
        user.lyrics(track.id)?.let { saved -> Lrc.parse(saved.text, saved.source)?.let { return it } }
        tags.lyrics(track.uri)?.let { Lrc.parse(it, "arquivo") }?.let { return it }
        return lrcFile(track)?.let { readText(it) }?.let { Lrc.parse(it, "arquivo .lrc") }
    }

    suspend fun fetchOnline(track: Track): Lyrics? {
        val text = lookup.lyrics(track) ?: return null
        val lyrics = Lrc.parse(text, "LRCLIB") ?: return null
        user.saveLyrics(SavedLyrics(track.id, text, "LRCLIB"))
        return lyrics
    }

    suspend fun import(track: Track, uri: Uri): Lyrics? {
        val text = readText(uri) ?: return null
        val lyrics = Lrc.parse(text, "importada") ?: return null
        user.saveLyrics(SavedLyrics(track.id, text, "importada"))
        return lyrics
    }

    suspend fun forget(track: Track) = user.deleteLyrics(track.id)

    suspend fun setFolder(uri: Uri) {
        context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        settings.setLyricsFolder(uri.toString())
        indexing.withLock { indexedFolder = null }
    }

    private suspend fun lrcFile(track: Track): Uri? {
        val folder = settings.values.first().lyricsFolder ?: return null
        val name = track.fileName.substringBeforeLast('.').lowercase()
        if (name.isEmpty()) return null
        val files = indexing.withLock {
            if (indexedFolder != folder) {
                index = buildIndex(folder.toUri())
                indexedFolder = folder
            }
            index
        }
        return files[name]
    }

    private suspend fun buildIndex(tree: Uri): Map<String, Uri> = withContext(Dispatchers.IO) {
        val found = HashMap<String, Uri>()
        fun walk(documentId: String, depth: Int) {
            if (found.size >= MAX_FILES) return
            val children = DocumentsContract.buildChildDocumentsUriUsingTree(tree, documentId)
            context.contentResolver.query(
                children,
                arrayOf(
                    DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                    DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                    DocumentsContract.Document.COLUMN_MIME_TYPE,
                ),
                null,
                null,
                null,
            )?.use { cursor ->
                while (cursor.moveToNext()) {
                    val id = cursor.getString(0) ?: continue
                    val name = cursor.getString(1) ?: continue
                    val mime = cursor.getString(2)
                    if (mime == DocumentsContract.Document.MIME_TYPE_DIR) {
                        if (depth < MAX_DEPTH) walk(id, depth + 1)
                    } else if (name.endsWith(".lrc", ignoreCase = true)) {
                        found[name.dropLast(4).lowercase()] =
                            DocumentsContract.buildDocumentUriUsingTree(tree, id)
                    }
                }
            }
        }
        try {
            walk(DocumentsContract.getTreeDocumentId(tree), 0)
        } catch (e: Exception) {
            Log.w("LyricsRepository", "Pasta de letras indisponível", e)
        }
        found
    }

    private suspend fun readText(uri: Uri): String? = withContext(Dispatchers.IO) {
        try {
            context.contentResolver.openInputStream(uri)?.use { it.readBytes().toString(Charsets.UTF_8) }
        } catch (e: Exception) {
            Log.w("LyricsRepository", "Falha ao ler $uri", e)
            null
        }
    }

    private companion object {
        const val MAX_DEPTH = 5
        const val MAX_FILES = 20_000
    }
}
