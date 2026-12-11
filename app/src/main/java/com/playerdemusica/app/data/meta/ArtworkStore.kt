package com.playerdemusica.app.data.meta

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.ByteArrayOutputStream
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Capas escolhidas ou baixadas, guardadas na pasta privada do app. */
@Singleton
class ArtworkStore @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val folder: File get() = File(context.filesDir, "artwork").apply { mkdirs() }

    /** Normaliza para JPEG de até 1200 px e salva. Devolve o caminho e os bytes salvos. */
    suspend fun save(trackId: Long, data: ByteArray): Pair<String, ByteArray>? =
        withContext(Dispatchers.IO) {
            val jpeg = normalize(data) ?: return@withContext null
            folder.listFiles { file -> file.name.startsWith("${trackId}_") }?.forEach { it.delete() }
            // Nome novo a cada troca, para nenhum cache mostrar a capa antiga.
            val file = File(folder, "${trackId}_${System.currentTimeMillis()}.jpg")
            file.writeBytes(jpeg)
            file.absolutePath to jpeg
        }

    suspend fun saveFromUri(trackId: Long, uri: Uri): Pair<String, ByteArray>? {
        val data = withContext(Dispatchers.IO) {
            context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
        } ?: return null
        return save(trackId, data)
    }

    suspend fun read(path: String?): ByteArray? = withContext(Dispatchers.IO) {
        path?.let(::File)?.takeIf { it.isFile }?.readBytes()
    }

    fun delete(trackId: Long) {
        folder.listFiles { file -> file.name.startsWith("${trackId}_") }?.forEach { it.delete() }
    }

    private fun normalize(data: ByteArray): ByteArray? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(data, 0, data.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= MAX_PX) sample *= 2
        val decoded = BitmapFactory.decodeByteArray(
            data,
            0,
            data.size,
            BitmapFactory.Options().apply { inSampleSize = sample },
        ) ?: return null
        val scale = MAX_PX.toFloat() / maxOf(decoded.width, decoded.height)
        val bitmap = if (scale < 1f) {
            Bitmap.createScaledBitmap(
                decoded,
                (decoded.width * scale).toInt(),
                (decoded.height * scale).toInt(),
                true,
            )
        } else {
            decoded
        }
        return ByteArrayOutputStream().use { output ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 90, output)
            output.toByteArray()
        }
    }

    private companion object {
        const val MAX_PX = 1200
    }
}
