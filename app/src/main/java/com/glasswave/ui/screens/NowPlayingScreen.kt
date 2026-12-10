package com.glasswave.ui.screens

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
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.media3.common.Player
import com.glasswave.data.GlassQuality
import com.glasswave.playback.NowPlayingState
import com.glasswave.ui.glass.Artwork
import com.glasswave.ui.glass.GlassLoupe
import com.glasswave.ui.glass.GlyphType
import com.glasswave.ui.glass.LiquidButton
import com.glasswave.ui.glass.LiquidSlider
import com.glasswave.ui.glass.TransportGlyph
import com.glasswave.ui.glass.liquidGlass
import com.glasswave.ui.theme.Accent
import com.glasswave.ui.theme.Mist
import com.glasswave.ui.theme.MistDim
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop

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
        val loupeSize = artSize * 0.44f

        // Album art backdrop: blurred, darkened copy of the current cover.
        Artwork(
            uri = state.artworkUri,
            modifier = Modifier
                .fillMaxSize()
                .blur(48.dp),
            contentScale = ContentScale.Crop,
            // Blurred and enlarged, so a small decode is invisible here.
            maxPx = 320
        )
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF07080D).copy(alpha = 0.55f), Color(0xFF07080D).copy(alpha = 0.92f))
                    )
                )
        )

        Column(
            Modifier
                .fillMaxSize()
                // Extra bottom room so the floating tab bar never covers the transport row.
                .padding(start = 24.dp, end = 24.dp, top = 40.dp, bottom = 104.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.08f))
                        .clickable(onClick = onCollapse)
                        .padding(horizontal = 16.dp, vertical = 9.dp)
                ) {
                    Text("Library", color = Mist, style = MaterialTheme.typography.labelSmall)
                }
                Text("NOW PLAYING", style = MaterialTheme.typography.labelSmall, color = MistDim)
                Box(
                    Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.08f))
                        .clickable(onClick = onOpenEq)
                        .padding(horizontal = 16.dp, vertical = 9.dp)
                ) {
                    Text("EQ", color = Accent, style = MaterialTheme.typography.labelSmall)
                }
            }

            Spacer(Modifier.weight(0.6f))

            // The cover is recorded into its own backdrop layer so the loupe can sample the
            // artwork itself rather than the page background.
            val artLayer = rememberLayerBackdrop()
            val density = LocalDensity.current
            val artPx = with(density) { artSize.toPx() }
            Box(
                Modifier
                    .size(artSize)
                    .clip(RoundedCornerShape(32.dp))
            ) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .layerBackdrop(artLayer)
                ) {
                    Artwork(
                        uri = state.artworkUri,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop,
                        maxPx = 900
                    )
                }
                GlassLoupe(
                    backdrop = artLayer,
                    quality = quality,
                    size = loupeSize,
                    home = Offset(artPx * 0.16f, artPx * 0.16f),
                    bounds = Size(artPx, artPx)
                ) {
                    // Small handle dot so the lens reads as something you can grab.
                    Box(
                        Modifier
                            .size(7.dp)
                            .clip(RoundedCornerShape(percent = 50))
                            .background(Color.White.copy(alpha = 0.65f))
                    )
                }
            }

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

            Row(
                Modifier
                    .fillMaxWidth()
                    .liquidGlass(backdrop, quality, RoundedCornerShape(50), radius = 16.dp)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                Text(
                    "Shuffle",
                    color = if (state.shuffle) Accent else MistDim,
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier
                        .clickable(onClick = onToggleShuffle)
                        .padding(8.dp)
                )
                LiquidButton(backdrop, quality, size = 48.dp, onClick = onPrevious) {
                    TransportGlyph(GlyphType.Previous, Mist)
                }
                LiquidButton(backdrop, quality, size = 72.dp, onClick = onTogglePlay) {
                    TransportGlyph(
                        if (state.isPlaying) GlyphType.Pause else GlyphType.Play,
                        Mist,
                        size = 30
                    )
                }
                LiquidButton(backdrop, quality, size = 48.dp, onClick = onNext) {
                    TransportGlyph(GlyphType.Next, Mist)
                }
                Text(
                    when (state.repeatMode) {
                        Player.REPEAT_MODE_ONE -> "Repeat 1"
                        Player.REPEAT_MODE_ALL -> "Repeat all"
                        else -> "Repeat off"
                    },
                    color = if (state.repeatMode != Player.REPEAT_MODE_OFF) Accent else MistDim,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier
                        .clickable(onClick = onCycleRepeat)
                        .padding(8.dp)
                )
            }
        }
    }
}

private fun formatTime(ms: Long): String {
    val total = (ms / 1000L).coerceAtLeast(0L)
    return "%d:%02d".format(total / 60, total % 60)
}
