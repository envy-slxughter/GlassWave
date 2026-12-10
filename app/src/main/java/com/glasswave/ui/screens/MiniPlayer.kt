package com.glasswave.ui.screens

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
import com.glasswave.ui.glass.LiquidSlider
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
                uri = state.artworkUri,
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
        Spacer(Modifier.height(6.dp))
        LiquidSlider(
            value = state.progress,
            onValueChange = onSeek,
            backdrop = backdrop,
            quality = quality
        )
    }
}
