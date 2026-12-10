package com.glasswave.ui.glass

import android.content.ContentUris
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.util.LruCache
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs

/**
 * Album-art cache.
 *
 * Every row that scrolls into view used to re-decode its cover from MediaStore. That is a
 * disk read plus a multi-megapixel decode per row, all on the way into the list, which is
 * what made scrolling stutter. Thumbnails are now decoded once per track and reused.
 */
private object ArtworkCache {

    // 512px thumbs are ~1MB each, so a 48MB budget keeps a few dozen tracks resident and
    // stops a fling from re-decoding rows that were just on screen.
    private const val MAX_BYTES = 48 * 1024 * 1024

    private val cache = object : LruCache<String, Bitmap>(MAX_BYTES) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }

    fun get(key: String): Bitmap? = cache.get(key)

    fun put(key: String, bitmap: Bitmap) {
        cache.put(key, bitmap)
    }
}

/** Decodes only as many pixels as [maxPx] needs, so a 3000px photo never lands in memory. */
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
 * Deterministic, vibrant gradient for a track that has no embedded cover.
 *
 * Seeded from the track id so the same song always gets the same tile, but two songs next to
 * each other in the list rarely match. Three stops: lit top, saturated middle, deep base -
 * enough colour range that the glass lens has something to bend.
 */
fun artworkGradient(seed: Long, label: String = ""): List<Color> {
    val mixed = (seed * 2_654_435_761L + label.hashCode().toLong())
    val hue = (abs(mixed) % 360L).toFloat()
    return listOf(
        Color.hsv((hue + 18f) % 360f, 0.62f, 0.82f),
        Color.hsv(hue, 0.78f, 0.58f),
        Color.hsv((hue + 310f) % 360f, 0.82f, 0.34f)
    )
}

/**
 * Loads a track's art, with three sources in order of cost:
 *
 *  1. `ContentResolver.loadThumbnail` on the audio row id. This is the important one: it is
 *     the media provider's own downsampler, and it also covers covers stored outside the
 *     file's tags. The old code asked for `albumart/<albumId>`, which returns nothing at all
 *     for plenty of local files.
 *  2. [MediaMetadataRetriever] on the file itself, for embedded pictures on API < 29 or when
 *     the provider has no thumbnail for this row.
 *  3. The artwork uri, if one was supplied.
 */
private suspend fun loadArtwork(
    context: Context,
    trackId: Long?,
    uri: Uri?,
    maxPx: Int
): Bitmap? = withContext(Dispatchers.IO) {
    val key = when {
        trackId != null && trackId > 0L -> "track:$trackId"
        uri != null -> "uri:$uri"
        else -> return@withContext null
    }
    ArtworkCache.get(key)?.let { return@withContext it }

    val resolver = context.contentResolver
    val rowUri = trackId
        ?.takeIf { it > 0L }
        ?.let { ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, it) }

    // 1. Provider thumbnail for the track row.
    if (rowUri != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        runCatching {
            resolver.loadThumbnail(
                rowUri,
                android.util.Size(512, 512),
                null
            )
        }.getOrNull()?.let {
            ArtworkCache.put(key, it)
            return@withContext it
        }
    }

    // 2. Embedded picture, straight out of the audio file.
    val fileUri = uri ?: rowUri
    if (fileUri != null) {
        runCatching {
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(context, fileUri)
                retriever.embeddedPicture
            } finally {
                runCatching { retriever.release() }
            }
        }.getOrNull()?.let { bytes ->
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            val options = BitmapFactory.Options().apply {
                inSampleSize = sampleSizeFor(bounds.outWidth, bounds.outHeight, maxPx)
            }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)?.also {
                ArtworkCache.put(key, it)
                return@withContext it
            }
        }
    }

    // 3. Whatever artwork uri the caller had (albumart provider, playlists, etc).
    if (uri != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        runCatching {
            resolver.loadThumbnail(uri, android.util.Size(512, 512), null)
        }.getOrNull()?.also {
            ArtworkCache.put(key, it)
            return@withContext it
        }
    }

    null
}

/**
 * Backwards-compatible entry point for callers that only have a uri (album art provider
 * links on album/artist tiles, for example).
 */
@Composable
fun artworkBitmap(uri: Uri?, maxPx: Int = 512): Bitmap? =
    artworkBitmap(trackId = null, uri = uri, maxPx = maxPx)

/** State holder for a track's artwork, keyed by id so scrolling back to a row is instant. */
@Composable
fun artworkBitmap(trackId: Long?, uri: Uri?, maxPx: Int = 512): Bitmap? {
    val context = LocalContext.current
    val bitmap by produceState<Bitmap?>(
        initialValue = null,
        key1 = trackId,
        key2 = uri,
        key3 = maxPx
    ) {
        value = loadArtwork(context, trackId, uri, maxPx)
    }
    return bitmap
}

/**
 * Square album art with a guaranteed colourful fallback.
 *
 * Pass [trackId] whenever you have it: that is the only path that works for files whose
 * cover lives in MediaStore rather than in their own tags. When nothing can be loaded, the
 * tile renders a vivid gradient plus a bright white note instead of the near-black box the
 * rows used to show.
 */
@Composable
fun Artwork(
    trackId: Long?,
    modifier: Modifier = Modifier,
    uri: Uri? = null,
    label: String = "",
    contentScale: ContentScale = ContentScale.Crop,
    maxPx: Int = 512,
    showNote: Boolean = true
) {
    val bitmap = artworkBitmap(trackId, uri, maxPx)
    val gradient = remember(trackId, label) {
        artworkGradient(trackId ?: 0L, label)
    }

    Box(modifier) {
        // Paint the gradient underneath everything: while the bitmap is still decoding the
        // tile is already colourful rather than flashing an empty grey square.
        Box(
            Modifier
                .matchParentSize()
                .background(Brush.linearGradient(gradient))
        )

        if (bitmap != null) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = "Album art",
                modifier = Modifier.matchParentSize(),
                contentScale = contentScale
            )
        } else if (showNote) {
            Box(
                Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.White.copy(alpha = 0.06f), Color.Black.copy(alpha = 0.22f))
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                MusicNoteGlyph(
                    tint = Color.White.copy(alpha = 0.9f),
                    modifier = Modifier.fillMaxSize(0.44f)
                )
            }
        }
    }
}

/**
 * Track-aware artwork. Preferred over [Artwork] at call sites that know the track id, because
 * the id is the only reliable way to ask MediaStore for a cover. Reads better in UI code too.
 */
@Composable
fun SongArtwork(
    trackId: Long?,
    uri: Uri? = null,
    label: String = "",
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    maxPx: Int = 512,
    showNote: Boolean = true
) {
    Artwork(
        trackId = trackId,
        modifier = modifier,
        uri = uri,
        label = label,
        contentScale = contentScale,
        maxPx = maxPx,
        showNote = showNote
    )
}

/**
 * Filled eighth-note glyph. Drawn by hand so it needs no icon dependency and stays crisp at
 * any size; deliberately chunky, because the old hairline version disappeared on small rows.
 */
@Composable
fun MusicNoteGlyph(
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height

        val stemX = w * 0.60f
        val stemTop = h * 0.16f
        val stemBottom = h * 0.68f
        val stroke = w * 0.12f

        // Stem.
        drawLine(
            color = tint,
            start = Offset(stemX, stemTop),
            end = Offset(stemX, stemBottom),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )

        // Flag, sweeping down-right from the top of the stem.
        val flag = Path().apply {
            moveTo(stemX, stemTop)
            cubicTo(
                w * 0.96f, h * 0.20f,
                w * 0.90f, h * 0.44f,
                w * 0.68f, h * 0.48f
            )
        }
        drawPath(
            path = flag,
            color = tint,
            style = Stroke(width = stroke, cap = StrokeCap.Round)
        )

        // Filled note head, slightly tilted by drawing it as a rotated oval.
        rotate(degrees = -18f, pivot = Offset(w * 0.38f, h * 0.74f)) {
            drawOval(
                color = tint,
                topLeft = Offset(w * 0.14f, h * 0.60f),
                size = Size(w * 0.50f, h * 0.30f)
            )
        }
    }
}
