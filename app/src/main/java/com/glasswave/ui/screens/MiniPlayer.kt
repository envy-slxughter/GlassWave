package com.glasswave.ui.screens

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.glasswave.data.GlassQuality
import com.glasswave.playback.NowPlayingState
import com.glasswave.ui.glass.Artwork
import com.glasswave.ui.glass.GlyphType
import com.glasswave.ui.glass.TransportGlyph
import com.glasswave.ui.glass.liquidGlass
import com.glasswave.ui.theme.Mist
import com.glasswave.ui.theme.MistDim
import com.kyant.backdrop.Backdrop

/** Floating bottom mini-player: art, title, and a compact transport row over glass. */
@Composable
fun MiniPlayer(
    nowPlaying: State<NowPlayingState>,
    backdrop: Backdrop,
    quality: GlassQuality,
    onExpand: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onSeek: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val state by nowPlaying
    if (!state.hasItem) return

    Column(
        modifier
            .fillMaxWidth()
            .liquidGlass(backdrop, quality, RoundedCornerShape(28.dp), radius = 18.dp)
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Artwork(
                trackId = state.trackId,
                uri = state.artworkUri,
                label = state.title,
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(14.dp)),
                maxPx = 160
            )
            Spacer(Modifier.width(12.dp))
            Column(
                Modifier
                    .weight(1f)
                    .clickable(onClick = onExpand)
            ) {
                Text(state.title, style = MaterialTheme.typography.titleMedium, color = Mist, maxLines = 1)
                Text(state.artist, style = MaterialTheme.typography.bodyMedium, color = MistDim, maxLines = 1)
            }
            Spacer(Modifier.width(8.dp))
            Row(
                Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable(onClick = onTogglePlay)
                    .padding(10.dp)
            ) {
                TransportGlyph(if (state.isPlaying) GlyphType.Pause else GlyphType.Play, Mist, size = 26)
            }
            Row(
                Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable(onClick = onNext)
                    .padding(10.dp)
            ) {
                TransportGlyph(GlyphType.Next, MistDim, size = 24)
            }
        }
        Spacer(Modifier.height(8.dp))
        // Thin progress line instead of a full slider: matches the reference player and
        // avoids a second glass shader inside this pane. Drag the line to seek.
        MiniProgress(
            progress = state.progress,
            onSeek = onSeek
        )
    }
}

/** Hairline scrubber: 3dp track, accent fill, no extra glass layers. */
@Composable
private fun MiniProgress(progress: Float, onSeek: (Float) -> Unit) {
    val fraction = progress.coerceIn(0f, 1f)
    BoxWithConstraints(
        Modifier
            .fillMaxWidth()
            .height(14.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        val widthPx = with(LocalDensity.current) { maxWidth.toPx() }

        Box(
            Modifier
                .fillMaxWidth()
                .height(3.dp)
                .clip(RoundedCornerShape(50))
                .background(Color.White.copy(alpha = 0.18f))
        )
        Box(
            Modifier
                .fillMaxWidth(fraction)
                .height(3.dp)
                .clip(RoundedCornerShape(50))
                .background(Color.White.copy(alpha = 0.85f))
        )
        Box(
            Modifier
                .fillMaxSize()
                .pointerInput(widthPx) {
                    detectTapGestures { offset ->
                        if (widthPx > 0f) onSeek((offset.x / widthPx).coerceIn(0f, 1f))
                    }
                }
        )
    }
}
