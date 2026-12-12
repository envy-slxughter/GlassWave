package com.glasswave.ui.glass

import android.content.ContentResolver
import android.content.ContentUris
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.util.LruCache
import android.util.Size
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
 * Loads a song thumbnail through MediaStore first (fast, provider-side decode) and falls
 * back to the embedded picture inside the audio file via [MediaMetadataRetriever].
 *
 * The old code only asked the legacy album-art provider URI, which is empty for tracks with
 * no tagged album art. Asking MediaStore for the *song* thumbnail fixes the blank tiles.
 */
private suspend fun loadSongArtwork(
    context: Context,
    trackId: Long?,
    uri: Uri?,
    maxPx: Int
): Bitmap? = withContext(Dispatchers.IO) {
    val key = "song:${trackId ?: -1L}:${uri ?: "none"}@$maxPx"
    ArtworkCache.get(key)?.let { return@withContext it }

    val bitmap = runCatching {
        val resolver = context.contentResolver
        val thumbSize = Size(512, 512)

        if (trackId != null) {
            val songUri = ContentUris.withAppendedId(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                trackId
            )

            // Fast path (Android 10+): MediaStore decodes the song's thumbnail for us.
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                runCatching { resolver.loadThumbnail(songUri, thumbSize, null) }
                    .getOrNull()
                    ?.let { return@runCatching it }
            }

            // Fallback: pull the embedded picture straight out of the audio stream. This is
            // also the primary pre-Android-10 path, where loadThumbnail does not exist.
            embeddedArtwork(context, songUri, maxPx)?.let { return@runCatching it }
        }

        // Last resort: the legacy album-art provider URI. Guarded because loadThumbnail is
        // Android 10+; older devices decode the stream directly.
        if (uri != null) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                runCatching { resolver.loadThumbnail(uri, thumbSize, null) }.getOrNull()
            } else {
                decodeStreamArtwork(resolver, uri, maxPx)
            }
        } else {
            null
        }
    }.getOrNull()

    bitmap?.also { ArtworkCache.put(key, it) }
}

/** Reads the picture embedded in the audio file, if the file has one. */
private fun embeddedArtwork(context: Context, uri: Uri, maxPx: Int): Bitmap? {
    val retriever = MediaMetadataRetriever()
    return try {
        retriever.setDataSource(context, uri)
        val bytes = retriever.embeddedPicture ?: return null

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)

        val options = BitmapFactory.Options().apply {
            inSampleSize = sampleSizeFor(bounds.outWidth, bounds.outHeight, maxPx)
        }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
    } catch (_: Exception) {
        null
    } finally {
        runCatching { retriever.release() }
    }
}

/** Pre-Android-10 path: decode a provider URI with a sampled bitmap. */
private fun decodeStreamArtwork(resolver: ContentResolver, uri: Uri, maxPx: Int): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

    val options = BitmapFactory.Options().apply {
        inSampleSize = sampleSizeFor(bounds.outWidth, bounds.outHeight, maxPx)
    }
    return resolver.openInputStream(uri)?.use {
        BitmapFactory.decodeStream(it, null, options)
    }
}

/**
 * A vibrant, deterministic gradient built from the track id, used when a song has no
 * embedded cover art. Two different songs never get the same flat grey tile, and the rich
 * colour is exactly what the glass controls need to refract.
 */
private fun fallbackGradient(seed: Long): List<Color> {
    val hue = (((seed * 2654435761L) % 360L) + 360L) % 360L
    return listOf(
        Color.hsl(hue.toFloat(), 0.72f, 0.56f),
        Color.hsl(((hue + 38L) % 360L).toFloat(), 0.78f, 0.44f),
        Color.hsl(((hue + 112L) % 360L).toFloat(), 0.66f, 0.34f),
        Color.hsl(((hue + 208L) % 360L).toFloat(), 0.60f, 0.26f)
    )
}

/**
 * Song artwork with a graceful fallback.
 *
 * [trackId] is the MediaStore audio id and is the preferred source: it lets the provider
 * return the song's own thumbnail and lets us read its embedded picture. [uri] remains the
 * legacy album-art URI for callers that only have that.
 */
@Composable
fun SongArtwork(
    trackId: Long?,
    uri: Uri?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    maxPx: Int = 320
) {
    val context = LocalContext.current
    val loaded by produceState<Bitmap?>(
        initialValue = null,
        key1 = trackId,
        key2 = uri,
        key3 = maxPx
    ) {
        value = loadSongArtwork(context, trackId, uri, maxPx)
    }

    Box(modifier) {
        val bitmap = loaded
        if (bitmap != null) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = "Album art",
                modifier = Modifier.matchParentSize(),
                contentScale = contentScale
            )
        } else {
            val seed = trackId ?: uri?.hashCode()?.toLong() ?: 0L
            Box(
                Modifier
                    .matchParentSize()
                    .background(Brush.linearGradient(fallbackGradient(seed)))
            )
            // A soft top-light keeps the flat gradient from looking like a solid swatch.
            Box(
                Modifier
                    .matchParentSize()
                    .background(
                        Brush.radialGradient(
                            listOf(Color.White.copy(alpha = 0.16f), Color.Transparent)
                        )
                    )
            )
            Box(Modifier.matchParentSize(), contentAlignment = Alignment.Center) {
                MusicNoteGlyph(Color.White, size = (maxPx / 8).coerceIn(18, 96))
            }
        }
    }
}

/** Backwards-compatible overload for callers that only have an artwork URI. */
@Composable
fun Artwork(
    uri: Uri?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    maxPx: Int = 320
) {
    SongArtwork(
        trackId = null,
        uri = uri,
        modifier = modifier,
        contentScale = contentScale,
        maxPx = maxPx
    )
}
