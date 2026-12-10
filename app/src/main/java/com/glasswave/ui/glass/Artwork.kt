package com.glasswave.ui.glass

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.util.LruCache
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Alignment
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Small in-memory album-art cache.
 *
 * Before this existed, every row that scrolled into view decoded the full-resolution cover
 * from MediaStore again. That is a disk read plus a multi-megapixel JPEG decode per row, all
 * on the way into the list, which is exactly what made scrolling stutter. Bitmaps are now
 * decoded once, downscaled to the size actually needed, and reused.
 */
private object ArtworkCache {

    private const val MAX_BYTES = 24 * 1024 * 1024

    private val cache = object : LruCache<String, Bitmap>(MAX_BYTES) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }

    fun get(key: String): Bitmap? = cache.get(key)

    fun put(key: String, bitmap: Bitmap) {
        cache.put(key, bitmap)
    }
}

/** Decodes only as many pixels as [maxPx] needs, so a 3000px cover never lands in memory. */
private fun sampleSizeFor(width: Int, height: Int, maxPx: Int): Int {
    if (width <= 0 || height <= 0) return 1
    var sample = 1
    var longest = maxOf(width, height)
    while (longest / 2 >= maxPx) {
        longest /= 2
        sample *= 2
    }
    return sample
}

/**
 * Loads embedded album art straight from MediaStore's albumart provider, no extra library.
 *
 * [maxPx] is the longest edge in pixels the caller can actually display. Rows ask for ~320,
 * the full-size player asks for more; each distinct size gets its own cached decode.
 */
@Composable
fun artworkBitmap(uri: Uri?, maxPx: Int = 320): Bitmap? {
    val context = LocalContext.current
    val bitmap by produceState<Bitmap?>(initialValue = null, key1 = uri, key2 = maxPx) {
        value = if (uri == null) null else loadArtwork(context, uri, maxPx)
    }
    return bitmap
}

private suspend fun loadArtwork(context: Context, uri: Uri, maxPx: Int): Bitmap? =
    withContext(Dispatchers.IO) {
        val key = "$uri@$maxPx"
        ArtworkCache.get(key)?.let { return@withContext it }

        runCatching {
            val resolver = context.contentResolver

            // Fast path (Android 10+): the media provider decodes and downsamples for us,
            // which is much cheaper than reading the whole file and scaling it here.
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val thumb = resolver.loadThumbnail(uri, android.util.Size(maxPx, maxPx), null)
                ArtworkCache.put(key, thumb)
                return@runCatching thumb
            }

            // Fallback: read the dimensions, then decode at a reduced sample size.
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null

            val options = BitmapFactory.Options().apply {
                inSampleSize = sampleSizeFor(bounds.outWidth, bounds.outHeight, maxPx)
            }
            val bitmap = resolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, options)
            }
            bitmap?.also { ArtworkCache.put(key, it) }
        }.getOrNull()
    }

@Composable
fun Artwork(
    uri: Uri?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    maxPx: Int = 320
) {
    val bitmap = artworkBitmap(uri, maxPx)
    Box(modifier.background(Color(0xFF1B2130))) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = "Album art",
                modifier = Modifier.matchParentSize(),
                contentScale = contentScale
            )
        } else {
            // No embedded cover, still loading, or a dead albumart uri: show a clearly
            // visible note. The old version drew nothing at all, which is why rows looked
            // like they had no icon.
            Box(
                Modifier
                    .matchParentSize()
                    .background(
                        Brush.linearGradient(
                            listOf(Color(0xFF2C3550), Color(0xFF1B2130))
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                MusicNoteGlyph(
                    tint = Color.White.copy(alpha = 0.85f),
                    modifier = Modifier.fillMaxSize(0.46f)
                )
            }
        }
    }
}

/**
 * Simple eighth-note glyph. Drawn with two primitives so it stays crisp at any size and needs
 * no icon dependency.
 */
@Composable
fun MusicNoteGlyph(
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height

        // Stem, running up the right side of the note head.
        val stemX = w * 0.62f
        val stemTop = h * 0.14f
        val stemBottom = h * 0.70f
        drawLine(
            color = tint,
            start = Offset(stemX, stemTop),
            end = Offset(stemX, stemBottom),
            strokeWidth = w * 0.11f,
            cap = StrokeCap.Round
        )

        // Flag sweeping down from the top of the stem.
        val flag = Path().apply {
            moveTo(stemX, stemTop)
            cubicTo(
                w * 0.98f, h * 0.20f,
                w * 0.90f, h * 0.42f,
                w * 0.70f, h * 0.46f
            )
        }
        drawPath(
            path = flag,
            color = tint,
            style = Stroke(width = w * 0.10f, cap = StrokeCap.Round)
        )

        // Note head, filled ellipse anchored to the bottom of the stem.
        drawOval(
            color = tint,
            topLeft = Offset(w * 0.18f, h * 0.62f),
            size = Size(w * 0.46f, h * 0.30f)
        )
    }
}
