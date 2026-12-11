package com.playerdemusica.app.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.LruCache
import android.util.Size
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.palette.graphics.Palette
import com.playerdemusica.app.R
import com.playerdemusica.app.data.Track
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * De onde vem a capa, em ordem de prioridade: arquivo salvo pelo app,
 * miniatura do MediaStore (capa embutida ou cover.jpg/folder.jpg da pasta)
 * e, por fim, a imagem embutida lida pelo player.
 */
data class ArtSource(
    val uri: Uri?,
    val customPath: String? = null,
    val embedded: ByteArray? = null,
    /** O [uri] aponta para uma imagem (galeria), não para um áudio. */
    val isImage: Boolean = false,
)

val Track.art: ArtSource get() = ArtSource(uri, artworkPath)

private const val CACHE_BYTES = 32 * 1024 * 1024

private object ArtworkCache {
    val bitmaps = object : LruCache<String, Bitmap>(CACHE_BYTES) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }

    /** Arquivos sem capa, para não tentar de novo a cada rolagem. */
    val missing: MutableSet<String> = ConcurrentHashMap.newKeySet()
}

fun clearArtworkCache() {
    ArtworkCache.bitmaps.evictAll()
    ArtworkCache.missing.clear()
}

private fun loadArtwork(context: Context, source: ArtSource, sizePx: Int): Bitmap? {
    val key = "${source.customPath ?: source.uri}@$sizePx"
    ArtworkCache.bitmaps.get(key)?.let { return it }
    if (source.embedded == null && key in ArtworkCache.missing) return null

    val bitmap = source.customPath?.let { path ->
        runCatching { decode(File(path).readBytes(), sizePx) }.getOrNull()
    } ?: source.uri?.takeIf { source.isImage }?.let { uri ->
        runCatching {
            context.contentResolver.openInputStream(uri)?.use { decode(it.readBytes(), sizePx) }
        }.getOrNull()
    } ?: source.uri?.takeIf { it.scheme == "content" && !source.isImage }?.let { uri ->
        runCatching { context.contentResolver.loadThumbnail(uri, Size(sizePx, sizePx), null) }
            .getOrNull()
    } ?: source.embedded?.let { decode(it, sizePx) }

    if (bitmap == null) ArtworkCache.missing.add(key) else ArtworkCache.bitmaps.put(key, bitmap)
    return bitmap
}

fun decode(data: ByteArray, sizePx: Int): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(data, 0, data.size, bounds)
    var sample = 1
    while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= sizePx) sample *= 2
    val options = BitmapFactory.Options().apply { inSampleSize = sample }
    return BitmapFactory.decodeByteArray(data, 0, data.size, options)
}

@Composable
fun rememberArtwork(source: ArtSource?, sizePx: Int): State<Bitmap?> {
    val context = LocalContext.current.applicationContext
    return produceState<Bitmap?>(null, source, sizePx) {
        value = source?.let { withContext(Dispatchers.IO) { loadArtwork(context, it, sizePx) } }
    }
}

/** Cores da capa, com transição suave entre faixas. */
data class ArtColors(val accent: Color, val second: Color, val third: Color)

/** Sem música tocando: as cores do pôr do sol. */
private val DefaultColors = ArtColors(Amber, Rose, Violet)

@Composable
fun rememberArtColors(artwork: Bitmap?): ArtColors {
    val target by produceState(DefaultColors, artwork) {
        value = if (artwork == null) {
            DefaultColors
        } else {
            withContext(Dispatchers.Default) {
                val palette = Palette.from(artwork).generate()
                fun pick(vararg swatches: Palette.Swatch?, fallback: Color) =
                    swatches.firstOrNull { it != null }?.let { Color(it.rgb) } ?: fallback
                ArtColors(
                    accent = pick(palette.vibrantSwatch, palette.lightVibrantSwatch, palette.dominantSwatch, fallback = Amber),
                    second = pick(palette.darkVibrantSwatch, palette.mutedSwatch, palette.dominantSwatch, fallback = DefaultColors.second),
                    third = pick(palette.lightMutedSwatch, palette.lightVibrantSwatch, palette.vibrantSwatch, fallback = Violet),
                )
            }
        }
    }
    val spec = tween<Color>(durationMillis = 900)
    val accent by animateColorAsState(target.accent, spec, label = "accent")
    val second by animateColorAsState(target.second, spec, label = "second")
    val third by animateColorAsState(target.third, spec, label = "third")
    return ArtColors(accent, second, third)
}

@Composable
fun Artwork(bitmap: Bitmap?, shape: Shape, modifier: Modifier = Modifier) {
    Box(
        modifier
            .clip(shape)
            .background(Brush.linearGradient(listOf(Color(0xFF3A3170), Color(0xFF141832))))
            // Contorno quase invisível: dá acabamento a capas claras sobre fundo claro.
            .border(0.75.dp, Color.White.copy(alpha = 0.1f), shape),
        contentAlignment = Alignment.Center,
    ) {
        if (bitmap == null) {
            Icon(
                painterResource(R.drawable.ic_note),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(0.45f),
                tint = Color.White.copy(alpha = 0.55f),
            )
        } else {
            Image(
                bitmap.asImageBitmap(),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
        }
    }
}
