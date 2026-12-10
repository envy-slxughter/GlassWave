package com.glasswave.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.media3.common.Player
import com.glasswave.data.GlassQuality
import com.glasswave.playback.NowPlayingState
import com.glasswave.ui.glass.Artwork
import com.glasswave.ui.glass.ChevronGlyph
import com.glasswave.ui.glass.GlyphType
import com.glasswave.ui.glass.LiquidButton
import com.glasswave.ui.glass.LiquidSlider
import com.glasswave.ui.glass.RepeatGlyph
import com.glasswave.ui.glass.ShuffleGlyph
import com.glasswave.ui.glass.TransportGlyph
import com.glasswave.ui.theme.Accent
import com.glasswave.ui.theme.Ink
import com.glasswave.ui.theme.Mist
import com.glasswave.ui.theme.MistDim
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Full-screen player.
 *
 * The cover is recorded into its own backdrop layer, so the glass controls below it refract
 * the album art rather than the page background - that is what makes the controls look like
 * they are floating on the artwork.
 *
 * The whole screen slides down with a vertical drag. Past 140dp it dismisses, otherwise it
 * springs back.
 */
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
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    // Vertical dismissal offset, in pixels.
    val dragOffset = remember { Animatable(0f) }

    // Album art gets its own layer so the controls can sample it.
    val albumBackdrop = rememberLayerBackdrop()

    BoxWithConstraints(modifier.fillMaxSize()) {
        val screenHeightPx = with(density) { maxHeight.toPx() }
        val dismissThresholdPx = with(density) { 140.dp.toPx() }
        // Captured here: the nested Box below no longer sees BoxWithConstraints' scope.
        val availableHeight = maxHeight
        val availableWidth = maxWidth

        Box(
            Modifier
                .fillMaxSize()
                .offset { IntOffset(0, dragOffset.value.roundToInt()) }
                .pointerInput(dismissThresholdPx, screenHeightPx) {
                    detectVerticalDragGestures(
                        onVerticalDrag = { change, dragAmount ->
                            change.consume()
                            scope.launch {
                                dragOffset.snapTo((dragOffset.value + dragAmount).coerceAtLeast(0f))
                            }
                        },
                        onDragEnd = {
                            if (dragOffset.value > dismissThresholdPx) {
                                scope.launch {
                                    dragOffset.animateTo(
                                        targetValue = screenHeightPx,
                                        animationSpec = tween(durationMillis = 200)
                                    )
                                    onCollapse()
                                    // Reset for the next visit.
                                    dragOffset.snapTo(0f)
                                }
                            } else {
                                scope.launch {
                                    dragOffset.animateTo(0f, spring(0.75f, 420f))
                                }
                            }
                        },
                        onDragCancel = {
                            scope.launch { dragOffset.animateTo(0f, spring(0.75f, 420f)) }
                        }
                    )
                }
        ) {
            // ---- backdrop: this album's cover, recorded for the controls to refract ----
            Box(
                Modifier
                    .fillMaxSize()
                    .layerBackdrop(albumBackdrop)
            ) {
                // Same art source as the rows, including the gradient fallback, so a song
                // with no embedded cover still fills the player with colour behind glass.
                Artwork(
                    trackId = state.trackId,
                    uri = state.artworkUri,
                    label = state.title,
                    modifier = Modifier
                        .fillMaxSize()
                        .blur(18.dp),
                    contentScale = ContentScale.Crop,
                    maxPx = 512,
                    showNote = false
                )
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Ink.copy(alpha = 0.58f),
                                    Ink.copy(alpha = 0.86f)
                                )
                            )
                        )
                )
            }

            val artSize = minOf(300.dp, availableHeight * 0.38f, availableWidth * 0.84f)

            Column(
                Modifier
                    .fillMaxSize()
                    .padding(start = 24.dp, end = 24.dp, top = 40.dp, bottom = 30.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                PlayerHeader(onCollapse = onCollapse, onOpenEq = onOpenEq)

                Spacer(Modifier.weight(0.5f))

                Artwork(
                    trackId = state.trackId,
                    uri = state.artworkUri,
                    label = state.title,
                    modifier = Modifier
                        .size(artSize)
                        .clip(RoundedCornerShape(26.dp)),
                    contentScale = ContentScale.Crop,
                    maxPx = 900
                )

                Spacer(Modifier.height(24.dp))

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        state.title,
                        style = MaterialTheme.typography.titleLarge,
                        color = Mist,
                        textAlign = TextAlign.Center,
                        maxLines = 2
                    )
                    Spacer(Modifier.height(5.dp))
                    Text(
                        state.artist,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MistDim,
                        textAlign = TextAlign.Center,
                        maxLines = 1
                    )
                }

                Spacer(Modifier.weight(0.4f))

                LiquidSlider(
                    value = state.progress,
                    onValueChange = onSeek,
                    backdrop = albumBackdrop,
                    quality = quality
                )
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(formatTime(state.positionMs), style = MaterialTheme.typography.labelSmall, color = MistDim)
                    Text(formatTime(state.durationMs), style = MaterialTheme.typography.labelSmall, color = MistDim)
                }

                Spacer(Modifier.height(26.dp))

                TransportControls(
                    state = state,
                    backdrop = albumBackdrop,
                    quality = quality,
                    onToggleShuffle = onToggleShuffle,
                    onCycleRepeat = onCycleRepeat,
                    onPrevious = onPrevious,
                    onTogglePlay = onTogglePlay,
                    onNext = onNext
                )

                Spacer(Modifier.weight(0.2f))
            }

            // Faint grab affordance at the very top edge, outside the content column.
            Box(
                Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 18.dp)
                    .size(width = 40.dp, height = 4.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.22f))
            )
        }
    }
}

/**
 * Top row: a chevron to leave and an EQ chip. No "Library" button, and no circles drawn
 * behind the glyphs - they sit straight on the artwork.
 */
@Composable
private fun PlayerHeader(onCollapse: () -> Unit, onOpenEq: () -> Unit) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(44.dp)
                .clip(CircleShape)
                .clickable(onClick = onCollapse),
            contentAlignment = Alignment.Center
        ) {
            ChevronGlyph(tint = Mist, down = true, size = 20)
        }

        Spacer(Modifier.weight(1f))

        Text(
            "EQ",
            color = Accent,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .clickable(onClick = onOpenEq)
                .padding(horizontal = 14.dp, vertical = 10.dp)
        )
    }
}

/**
 * Shuffle / previous / play / next / repeat.
 *
 * Every button reflects [NowPlayingState]: the centre glyph swaps with `isPlaying`, shuffle
 * and repeat light up in accent when active, and repeat shows a dot for repeat-one. Spacing is
 * generous so the controls never crowd each other, and no glyph sits on an extra circle.
 */
@Composable
private fun TransportControls(
    state: NowPlayingState,
    backdrop: Backdrop,
    quality: GlassQuality,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onPrevious: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit
) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(22.dp, Alignment.CenterHorizontally)
    ) {
        Box(
            Modifier
                .size(46.dp)
                .clip(CircleShape)
                .clickable(onClick = onToggleShuffle),
            contentAlignment = Alignment.Center
        ) {
            ShuffleGlyph(
                tint = if (state.shuffle) Accent else MistDim.copy(alpha = 0.65f),
                size = 21
            )
        }

        LiquidButton(backdrop, quality, size = 56.dp, onClick = onPrevious) {
            TransportGlyph(GlyphType.Previous, Mist, size = 26)
        }

        LiquidButton(backdrop, quality, size = 80.dp, onClick = onTogglePlay) {
            TransportGlyph(
                if (state.isPlaying) GlyphType.Pause else GlyphType.Play,
                Mist,
                size = 34
            )
        }

        LiquidButton(backdrop, quality, size = 56.dp, onClick = onNext) {
            TransportGlyph(GlyphType.Next, Mist, size = 26)
        }

        Box(
            Modifier
                .size(46.dp)
                .clip(CircleShape)
                .clickable(onClick = onCycleRepeat),
            contentAlignment = Alignment.Center
        ) {
            RepeatGlyph(
                tint = if (state.repeatMode != Player.REPEAT_MODE_OFF) {
                    Accent
                } else {
                    MistDim.copy(alpha = 0.65f)
                },
                size = 21,
                one = state.repeatMode == Player.REPEAT_MODE_ONE
            )
        }
    }
}

private fun formatTime(ms: Long): String {
    val total = (ms / 1000L).coerceAtLeast(0L)
    return "%d:%02d".format(total / 60, total % 60)
}
