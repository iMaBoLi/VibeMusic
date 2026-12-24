package com.imaboli.vibemusic.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Embedded album art, decoded once and cached. */
object ArtworkCache {
    private val cache = object : LruCache<String, Bitmap>((Runtime.getRuntime().maxMemory() / 8).toInt()) {
        override fun sizeOf(key: String, value: Bitmap) = value.byteCount
    }
    private val missing = java.util.Collections.synchronizedSet(HashSet<String>())

    fun peek(uri: Uri, size: Int): Bitmap? = cache.get("$uri@$size")

    suspend fun load(context: Context, uri: Uri, size: Int): Bitmap? = withContext(Dispatchers.IO) {
        val key = "$uri@$size"
        cache.get(key)?.let { return@withContext it }
        if (uri.toString() in missing) return@withContext null
        val bitmap = runCatching {
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(context, uri)
                retriever.embeddedPicture?.let { bytes ->
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
                    val options = BitmapFactory.Options().apply {
                        inSampleSize = 1
                        while (bounds.outWidth / (inSampleSize * 2) >= size) inSampleSize *= 2
                    }
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
                }
            } finally {
                retriever.release()
            }
        }.getOrNull()
        if (bitmap != null) cache.put(key, bitmap) else missing.add(uri.toString())
        bitmap
    }

    /** Average colour of the cover, favouring saturated pixels. */
    fun accent(bitmap: Bitmap): Color {
        val small = Bitmap.createScaledBitmap(bitmap, 16, 16, true)
        val hsv = FloatArray(3)
        var r = 0f
        var g = 0f
        var b = 0f
        var total = 0f
        for (x in 0 until 16) for (y in 0 until 16) {
            val p = small.getPixel(x, y)
            android.graphics.Color.colorToHSV(p, hsv)
            val weight = 0.05f + hsv[1] * hsv[2]
            r += android.graphics.Color.red(p) * weight
            g += android.graphics.Color.green(p) * weight
            b += android.graphics.Color.blue(p) * weight
            total += weight
        }
        return Color(r / total / 255f, g / total / 255f, b / total / 255f)
    }
}

/** Cover of a track, with a gradient fallback. The caller sets size and clipping. */
@Composable
fun Artwork(uri: Uri?, modifier: Modifier = Modifier, size: Int = 160) {
    val context = LocalContext.current
    key(uri, size) {
        val bitmap by produceState(uri?.let { ArtworkCache.peek(it, size) }) {
            if (value == null && uri != null) value = ArtworkCache.load(context, uri, size)
        }
        val c = MaterialTheme.colorScheme
        Box(
            modifier.background(Brush.linearGradient(listOf(c.primary, c.tertiary))),
            contentAlignment = Alignment.Center,
        ) {
            val image = bitmap
            if (image != null) {
                Image(image.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            } else {
                Icon(Icons.Rounded.MusicNote, null, Modifier.fillMaxSize(0.5f), tint = c.onPrimary)
            }
        }
    }
}
