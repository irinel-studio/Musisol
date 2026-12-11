package com.playerdemusica.app.data.meta

import android.app.PendingIntent
import android.content.Context
import android.net.Uri
import android.provider.MediaStore
import android.util.Log
import com.kyant.taglib.Picture
import com.kyant.taglib.PropertyMap
import com.kyant.taglib.TagLib
import com.playerdemusica.app.data.Track
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Lê e grava tags (ID3, Vorbis, FLAC, MP4) direto no arquivo.
 * Cada chamada ao TagLib recebe a sua cópia do descritor, como no exemplo da biblioteca.
 */
@Singleton
class TagFiles @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    /** Pedido de permissão do Android para alterar arquivos que não são do app. */
    fun writeRequest(uris: List<Uri>): PendingIntent =
        MediaStore.createWriteRequest(context.contentResolver, uris)

    suspend fun write(track: Track, cover: ByteArray?): Boolean = withContext(Dispatchers.IO) {
        try {
            context.contentResolver.openFileDescriptor(track.uri, "rw")?.use { descriptor ->
                val properties: PropertyMap =
                    TagLib.getMetadata(descriptor.dup().detachFd(), false)?.propertyMap ?: PropertyMap()
                properties["TITLE"] = arrayOf(track.title)
                track.artist?.let { properties["ARTIST"] = arrayOf(it) }
                track.album?.let { properties["ALBUM"] = arrayOf(it) }
                track.genre?.let { properties["GENRE"] = arrayOf(it) }
                if (track.year > 0) properties["DATE"] = arrayOf(track.year.toString())

                var saved = TagLib.savePropertyMap(descriptor.dup().detachFd(), properties)
                if (saved && cover != null) {
                    saved = TagLib.savePictures(
                        descriptor.dup().detachFd(),
                        arrayOf(Picture(cover, "Capa", "Front Cover", "image/jpeg")),
                    )
                }
                saved
            } ?: false
        } catch (e: Exception) {
            Log.e("TagFiles", "Falha ao gravar tags de ${track.id}", e)
            false
        }
    }

    suspend fun lyrics(uri: Uri): String? = withContext(Dispatchers.IO) {
        try {
            context.contentResolver.openFileDescriptor(uri, "r")?.use { descriptor ->
                listOf("LYRICS", "UNSYNCEDLYRICS", "SYLT").firstNotNullOfOrNull { key ->
                    TagLib.getMetadataPropertyValues(descriptor.dup().detachFd(), key)
                        ?.firstOrNull { it.isNotBlank() }
                }
            }
        } catch (e: Exception) {
            Log.w("TagFiles", "Falha ao ler letra", e)
            null
        }
    }
}
