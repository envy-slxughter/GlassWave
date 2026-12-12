package com.glasswave.ui.glass

import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.util.Size
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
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
 * Video frame thumbnail with a play-glyph fallback.
 *
 * Shared by the Videos tab, the audio-mode artwork card and the blurred background, so a
 * video always has a visual even before its first frame is decoded.
 */
@Composable
fun VideoThumbnail(
    uri: Uri,
    modifier: Modifier = Modifier,
    maxPx: Int = 256
) {
    val context = LocalContext.current
    val bitmap by produceState<Bitmap?>(initialValue = null, uri, maxPx) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    context.contentResolver.loadThumbnail(uri, Size(maxPx, maxPx), null)
                } else {
                    null
                }
            }.getOrNull()
        }
    }

    Box(
        modifier.background(
            Brush.linearGradient(listOf(Color(0xFF3A3A3C), Color(0xFF1C1C1E)))
        )
    ) {
        val frame = bitmap
        if (frame != null) {
            Image(
                bitmap = frame.asImageBitmap(),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        } else {
            TransportGlyph(
                GlyphType.Play,
                Color.White,
                size = 18,
                modifier = Modifier.align(Alignment.Center)
            )
        }
    }
}
