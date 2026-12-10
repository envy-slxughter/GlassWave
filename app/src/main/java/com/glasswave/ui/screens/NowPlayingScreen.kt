package com.glasswave.ui.screens

import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.width
import androidx.compose.ui.input.pointer.pointerInput
import com.glasswave.ui.glass.ChevronGlyph
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.media3.common.Player
import com.glasswave.data.GlassQuality
import com.glasswave.playback.NowPlayingState
import com.glasswave.ui.glass.Artwork
import com.glasswave.ui.glass.GlyphType
import com.glasswave.ui.glass.LiquidButton
import com.glasswave.ui.glass.LiquidSlider
import com.glasswave.ui.glass.TransportGlyph
import com.glasswave.ui.theme.Accent
import com.glasswave.ui.theme.Mist
import com.glasswave.ui.theme.MistDim
import com.kyant.backdrop.Backdrop

@Composable
fun NowPlayingScreen(
    nowPlaying: State<NowPlayingState>,
    backdrop: Backdrop,
    quality: GlassQuality,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeek: (Float) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onOpenEq: () -> Unit,
    onCollapse: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by nowPlaying

    BoxWithConstraints(modifier.fillMaxSize()) {
        // Cover shrinks on short screens so the transport row and tab bar always fit.
        val artSize = minOf(280.dp, maxHeight * 0.36f, maxWidth * 0.82f)

        // No background of its own: the app-level backdrop already shows this cover,
        // blurred and scrimmed. Drawing it again here meant a second full-screen blur
        // every time the player screen opened.

        Column(
            Modifier
                .fillMaxSize()
                .padding(start = 24.dp, end = 24.dp, top = 40.dp, bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Drag this header down to dismiss the player, or tap the chevron. No
            // "Library" button: going back should not need a labelled button.
            Row(
                Modifier
                    .fillMaxWidth()
                    .pointerInput(onCollapse) {
                        var accumulated = 0f
                        detectVerticalDragGestures(
                            onDragEnd = {},
                            onVerticalDrag = { change, dragAmount ->
                                accumulated += dragAmount
                                if (accumulated > 70.dp.toPx()) {
                                    accumulated = 0f
                                    onCollapse()
                                }
                                change.consume()
                            }
                        )
                    },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.08f))
                        .clickable(onClick = onCollapse),
                    contentAlignment = Alignment.Center
                ) {
                    ChevronGlyph(tint = Mist, down = true)
                }

                // Grab handle, centred in the remaining space.
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    Box(
                        Modifier
                            .width(38.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Color.White.copy(alpha = 0.28f))
                    )
                }

                Box(
                    Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.08f))
                        .clickable(onClick = onOpenEq)
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Text("EQ", color = Accent, style = MaterialTheme.typography.labelSmall)
                }
            }

            Spacer(Modifier.height(10.dp))

            Spacer(Modifier.weight(0.6f))

            // Plain cover. The draggable lens that used to sit here read as a random circle
            // stuck on the artwork, so it is gone; dragging glass lives in the library tabs.
            Artwork(
                uri = state.artworkUri,
                modifier = Modifier
                    .size(artSize)
                    .clip(RoundedCornerShape(28.dp)),
                contentScale = ContentScale.Crop,
                maxPx = 900
            )

            Spacer(Modifier.weight(0.4f))

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    state.title,
                    style = MaterialTheme.typography.titleLarge,
                    color = Mist,
                    textAlign = TextAlign.Center,
                    maxLines = 2
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    state.artist,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MistDim,
                    textAlign = TextAlign.Center
                )
            }

            Spacer(Modifier.height(22.dp))

            LiquidSlider(
                value = state.progress,
                onValueChange = onSeek,
                backdrop = backdrop,
                quality = quality
            )
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(formatTime(state.positionMs), style = MaterialTheme.typography.labelSmall, color = MistDim)
                Text(formatTime(state.durationMs), style = MaterialTheme.typography.labelSmall, color = MistDim)
            }

            Spacer(Modifier.height(18.dp))

            // Transport controls: plain, evenly spaced, no glass container. Cramming five
            // controls into one pill made them feel squeezed together.
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                Text(
                    "Shuffle",
                    color = if (state.shuffle) Accent else MistDim,
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable(onClick = onToggleShuffle)
                        .padding(10.dp)
                )
                LiquidButton(backdrop, quality, size = 52.dp, onClick = onPrevious) {
                    TransportGlyph(GlyphType.Previous, Mist)
                }
                LiquidButton(backdrop, quality, size = 78.dp, onClick = onTogglePlay) {
                    TransportGlyph(
                        if (state.isPlaying) GlyphType.Pause else GlyphType.Play,
                        Mist,
                        size = 32
                    )
                }
                LiquidButton(backdrop, quality, size = 52.dp, onClick = onNext) {
                    TransportGlyph(GlyphType.Next, Mist)
                }
                Text(
                    when (state.repeatMode) {
                        Player.REPEAT_MODE_ONE -> "Repeat 1"
                        Player.REPEAT_MODE_ALL -> "Repeat all"
                        else -> "Repeat"
                    },
                    color = if (state.repeatMode != Player.REPEAT_MODE_OFF) Accent else MistDim,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable(onClick = onCycleRepeat)
                        .padding(10.dp)
                )
            }
        }
    }
}

private fun formatTime(ms: Long): String {
    val total = (ms / 1000L).coerceAtLeast(0L)
    return "%d:%02d".format(total / 60, total % 60)
}
