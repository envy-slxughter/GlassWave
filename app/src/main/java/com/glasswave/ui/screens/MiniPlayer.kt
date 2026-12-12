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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.unit.dp
import com.glasswave.data.GlassQuality
import com.glasswave.playback.NowPlayingState
import com.glasswave.ui.glass.GlyphType
import com.glasswave.ui.glass.SongArtwork
import com.glasswave.ui.glass.TransportGlyph
import com.glasswave.ui.glass.liquidGlass
import com.glasswave.ui.theme.GlassTheme
import com.glasswave.ui.theme.Mist
import com.glasswave.ui.theme.MistDim
import com.kyant.backdrop.Backdrop

/**
 * Floating bottom mini-player: art, title, and a compact transport row over real liquid
 * glass. It samples the library content layer, so album covers scroll and refract live
 * through the capsule.
 */
@Composable
fun MiniPlayer(
    nowPlaying: State<NowPlayingState>,
    positionMs: State<Long>,
    backdrop: Backdrop,
    quality: GlassQuality,
    onExpand: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by nowPlaying
    if (!state.hasItem) {
        // Keep the call site's modifier slot alive even when nothing is playing.
        Box(modifier)
        return
    }

    // Instant icon: optimistic on tap, reconciled by the playWhenReady listener.
    var optimisticPlaying by remember { mutableStateOf<Boolean?>(null) }
    LaunchedEffect(state.playWhenReady) { optimisticPlaying = null }
    val playing = optimisticPlaying ?: state.playWhenReady

    val expandInteraction = remember { MutableInteractionSource() }

    Column(
        modifier
            .fillMaxWidth()
            .liquidGlass(
                backdrop = backdrop,
                quality = quality,
                shape = RoundedCornerShape(28.dp),
                radius = 18.dp,
                // The mini-player is a compact control: same optics as the transport
                // pill, one notch shallower, with a very clear tint.
                blurDp = 20.dp,
                lensHeight = when (quality) {
                    GlassQuality.HIGH -> 20.dp
                    GlassQuality.MID -> 12.dp
                    GlassQuality.LOW -> null
                },
                lensAmount = when (quality) {
                    GlassQuality.HIGH -> 48.dp
                    GlassQuality.MID -> 26.dp
                    GlassQuality.LOW -> null
                },
                surfaceTint = if (GlassTheme.isDark) {
                    Color(0xFF141416).copy(alpha = 0.54f)
                } else {
                    Color(0xFFFFFFFF).copy(alpha = 0.70f)
                }
            )
            // One full-bounds tap target: tapping anywhere on the pill opens the player,
            // including the artwork, title, and the gaps between the controls.
            .clickable(
                interactionSource = expandInteraction,
                indication = null,
                onClick = onExpand
            )
            // Any drag that starts on the pill is consumed here, so the list behind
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
                Text(
                    state.title,
                    style = if (GlassTheme.isDark) {
                        MaterialTheme.typography.titleMedium.copy(
                            shadow = Shadow(
                                color = Color.Black.copy(alpha = 0.45f),
                                blurRadius = 6f
                            )
                        )
                    } else {
                        MaterialTheme.typography.titleMedium
                    },
                    color = Mist,
                    maxLines = 1
                )
                Text(state.artist, style = MaterialTheme.typography.bodyMedium, color = MistDim, maxLines = 1)
            }
            MiniTransportButton(GlyphType.Previous, MistDim, 20, onPrevious)
            MiniTransportButton(
                if (playing) GlyphType.Pause else GlyphType.Play,
                Mist,
                24
            ) {
                optimisticPlaying = !playing
                onTogglePlay()
            }
            MiniTransportButton(GlyphType.Next, MistDim, 20, onNext)
        }
        Spacer(Modifier.height(8.dp))
        // Purely visual: no pointer input at all, so it can never steal or leak a tap.
        MiniProgress(positionMs = positionMs, durationMs = state.durationMs)
    }
}

/** Compact 38dp glass-friendly transport target: the glyph is the only visible part. */
@Composable
private fun MiniTransportButton(
    glyph: GlyphType,
    tint: Color,
    size: Int,
    onClick: () -> Unit
) {
    Box(
        Modifier
            .size(38.dp)
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        TransportGlyph(glyph, tint, size = size)
    }
}

/** Hairline progress indicator: 3dp track, theme-aware fill, deliberately non-interactive. */
@Composable
private fun MiniProgress(positionMs: State<Long>, durationMs: Long) {
    // Reading the fast position state HERE keeps 100ms ticks out of the mini-player glass.
    val position = positionMs.value
    val fraction = if (durationMs > 0L) {
        (position.toFloat() / durationMs).coerceIn(0f, 1f)
    } else {
        0f
    }
    Box(
        Modifier
            .fillMaxWidth()
            .height(3.dp)
            .clip(RoundedCornerShape(50))
            .background(Mist.copy(alpha = 0.18f))
    ) {
        Box(
            Modifier
                .fillMaxWidth(fraction)
                .fillMaxHeight()
                .clip(RoundedCornerShape(50))
                .background(Mist.copy(alpha = 0.85f))
        )
    }
}
