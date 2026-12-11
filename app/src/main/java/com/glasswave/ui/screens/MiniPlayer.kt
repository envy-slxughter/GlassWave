package com.glasswave.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.unit.dp
import com.glasswave.data.GlassQuality
import com.glasswave.playback.NowPlayingState
import com.glasswave.ui.glass.GlyphType
import com.glasswave.ui.glass.SongArtwork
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
    modifier: Modifier = Modifier
) {
    val state by nowPlaying
    if (!state.hasItem) {
        // Keep the call site's modifier slot alive even when nothing is playing.
        Box(modifier)
        return
    }

    val expandInteraction = remember { MutableInteractionSource() }

    Column(
        modifier
            .fillMaxWidth()
            .liquidGlass(backdrop, quality, RoundedCornerShape(28.dp), radius = 18.dp)
            // One full-bounds tap target: tapping anywhere on the pill opens the player,
            // including the artwork, title, and the gaps between the controls.
            .clickable(
                interactionSource = expandInteraction,
                indication = null,
                onClick = onExpand
            )
            // Any drag that starts on the pill is consumed here, so the LazyColumn behind
            // can never scroll (or register a row tap) through the player. Transport buttons
            // are deeper pointer nodes and still receive their own taps first.
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        if (event.changes.any { it.positionChange() != Offset.Zero }) {
                            event.changes.forEach { it.consume() }
                        }
                    }
                }
            }
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SongArtwork(
                trackId = state.trackId,
                uri = state.artworkUri,
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(14.dp)),
                maxPx = 160
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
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
        // Purely visual: no pointer input at all, so it can never steal or leak a tap.
        MiniProgress(progress = state.progress)
    }
}

/** Hairline progress indicator: 3dp track, white fill, deliberately non-interactive. */
@Composable
private fun MiniProgress(progress: Float) {
    val fraction = progress.coerceIn(0f, 1f)
    Box(
        Modifier
            .fillMaxWidth()
            .height(3.dp)
            .clip(RoundedCornerShape(50))
            .background(Color.White.copy(alpha = 0.18f))
    ) {
        Box(
            Modifier
                .fillMaxWidth(fraction)
                .fillMaxHeight()
                .clip(RoundedCornerShape(50))
                .background(Color.White.copy(alpha = 0.85f))
        )
    }
}
