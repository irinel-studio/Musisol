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
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val CACHE_BYTES = 24 * 1024 * 1024

private object ArtworkCache {
    val bitmaps = object : LruCache<String, Bitmap>(CACHE_BYTES) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }

    /** Arquivos sem capa, para não tentar de novo a cada rolagem. */
    val missing: MutableSet<String> = ConcurrentHashMap.newKeySet()
}

private fun loadArtwork(
    context: Context,
    uri: Uri?,
    embedded: ByteArray?,
    sizePx: Int,
): Bitmap? {
    val key = "$uri@$sizePx"
    ArtworkCache.bitmaps.get(key)?.let { return it }
    if (embedded == null && key in ArtworkCache.missing) return null

    val fromFile = if (uri?.scheme == "content") {
        runCatching {
            context.contentResolver.loadThumbnail(uri, Size(sizePx, sizePx), null)
        }.getOrNull()
    } else {
        null
    }
    val bitmap = fromFile ?: embedded?.let { decode(it, sizePx) }

    if (bitmap == null) ArtworkCache.missing.add(key) else ArtworkCache.bitmaps.put(key, bitmap)
    return bitmap
}

private fun decode(data: ByteArray, sizePx: Int): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(data, 0, data.size, bounds)
    var sample = 1
    while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= sizePx) sample *= 2
    val options = BitmapFactory.Options().apply { inSampleSize = sample }
    return BitmapFactory.decodeByteArray(data, 0, data.size, options)
}

@Composable
fun rememberArtwork(uri: Uri?, sizePx: Int, embedded: ByteArray? = null): State<Bitmap?> {
    val context = LocalContext.current.applicationContext
    return produceState<Bitmap?>(null, uri, embedded, sizePx) {
        value = withContext(Dispatchers.IO) { loadArtwork(context, uri, embedded, sizePx) }
    }
}

/** Cor viva da capa, com transição suave entre faixas. */
@Composable
fun rememberAccent(artwork: Bitmap?): State<Color> {
    val target by produceState(Violet, artwork) {
        value = if (artwork == null) {
            Violet
        } else {
            withContext(Dispatchers.Default) {
                val palette = Palette.from(artwork).generate()
                val swatch = palette.vibrantSwatch
                    ?: palette.lightVibrantSwatch
                    ?: palette.dominantSwatch
                swatch?.let { Color(it.rgb) } ?: Violet
            }
        }
    }
    return animateColorAsState(target, tween(durationMillis = 900), label = "accent")
}

@Composable
fun Artwork(bitmap: Bitmap?, shape: Shape, modifier: Modifier = Modifier) {
    Box(
        modifier
            .clip(shape)
            .background(Brush.linearGradient(listOf(Color(0xFF332D63), Color(0xFF151933)))),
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
