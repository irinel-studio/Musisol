package com.playerdemusica.app.data.meta

import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Cliente HTTP mínimo; as APIs usadas são públicas e não pedem conta. */
object Http {
    private const val USER_AGENT = "PlayerDeMusica/1.0 (Android; app de musica offline)"
    private const val MAX_BYTES = 8 * 1024 * 1024

    fun encode(value: String): String = URLEncoder.encode(value, "UTF-8")

    /** Corpo da resposta, ou null em 404. */
    suspend fun get(url: String, accept: String = "application/json"): ByteArray? =
        withContext(Dispatchers.IO) {
            val connection = URL(url).openConnection() as HttpURLConnection
            try {
                connection.connectTimeout = 10_000
                connection.readTimeout = 15_000
                connection.instanceFollowRedirects = true
                connection.setRequestProperty("User-Agent", USER_AGENT)
                connection.setRequestProperty("Accept", accept)
                when (val code = connection.responseCode) {
                    in 200..299 -> connection.inputStream.use { input ->
                        val bytes = input.readNBytesCompat(MAX_BYTES + 1)
                        if (bytes.size > MAX_BYTES) throw IOException("Resposta grande demais")
                        bytes
                    }
                    404 -> null
                    else -> throw IOException("HTTP $code")
                }
            } finally {
                connection.disconnect()
            }
        }

    suspend fun getText(url: String): String? = get(url)?.toString(Charsets.UTF_8)

    private fun java.io.InputStream.readNBytesCompat(limit: Int): ByteArray {
        val output = java.io.ByteArrayOutputStream()
        val buffer = ByteArray(16 * 1024)
        while (output.size() < limit) {
            val read = read(buffer, 0, minOf(buffer.size, limit - output.size()))
            if (read < 0) break
            output.write(buffer, 0, read)
        }
        return output.toByteArray()
    }
}
