package com.glasswave.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.media3.common.Player
import com.glasswave.data.GlassQuality
import com.glasswave.playback.NowPlayingState
import com.glasswave.ui.glass.ChevronGlyph
import com.glasswave.ui.glass.GlyphType
import com.glasswave.ui.glass.LiquidButton
import com.glasswave.ui.glass.RepeatGlyph
import com.glasswave.ui.glass.ShuffleGlyph
import com.glasswave.ui.glass.SongArtwork
import com.glasswave.ui.glass.TransportGlyph
import com.glasswave.ui.glass.TransportPill
import com.glasswave.ui.theme.Accent
import com.glasswave.ui.theme.Ink
import com.glasswave.ui.theme.Mist
import com.glasswave.ui.theme.MistDim
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import kotlin.math.abs
import kotlinx.coroutines.launch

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
    // Plain float state for the live drag (updated synchronously, no per-event coroutines),
    // animated back to zero with `animate` when the drag is released.
    var swipeOffset by remember { mutableFloatStateOf(0f) }
    val collapseThreshold = with(LocalDensity.current) { 85.dp.toPx() }

    fun springBack() {
        scope.launch {
            animate(
                initialValue = swipeOffset,
                targetValue = 0f,
                animationSpec = spring(dampingRatio = 0.85f, stiffness = 420f)
            ) { value, _ -> swipeOffset = value }
        }
    }

    // Any vertical scroll a child does not want still becomes a dismiss drag, so no child
    // can swallow the pull-down gesture.
    val dismissNestedScroll = remember {
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (available.y > 0f) {
                    swipeOffset = (swipeOffset + available.y).coerceAtLeast(0f)
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }
        }
    }

    BackHandler { onCollapse() }

    BoxWithConstraints(
        modifier
            .fillMaxSize()
            .nestedScroll(dismissNestedScroll)
            .graphicsLayer {
                translationY = swipeOffset
                alpha = (1f - swipeOffset / size.height.coerceAtLeast(1f))
                    .coerceIn(0.2f, 1f)
            }
            // Swallow taps so nothing behind this screen can ever receive them. The drag
            // detector is the inner pointer node, so it still sees the gesture first.
            .pointerInput(Unit) { detectTapGestures { } }
            .pointerInput(Unit) {
                val velocityTracker = VelocityTracker()
                detectVerticalDragGestures(
                    onDragStart = { velocityTracker.resetTracking() },
                    onVerticalDrag = { change, dragAmount ->
                        change.consume()
                        velocityTracker.addPosition(change.uptimeMillis, change.position)
                        swipeOffset = (swipeOffset + dragAmount).coerceAtLeast(0f)
                    },
                    onDragEnd = {
                        val velocityY = velocityTracker.calculateVelocity().y
                        // A short confident flick should dismiss just as readily as a long
                        // slow pull.
                        if (swipeOffset > collapseThreshold || velocityY > 600f) {
                            onCollapse()
                        } else {
                            springBack()
                        }
                    },
                    onDragCancel = { springBack() }
                )
            }
    ) {
        // Cover shrinks on short screens so the transport row and tab bar always fit.
        val artSize = minOf(280.dp, maxHeight * 0.32f, maxWidth * 0.82f)

        // A dedicated layer holding the full-bleed song artwork (or its colour tile when
        // there is no embedded cover). The glass controls sample *this* backdrop, so their
        // lens always has rich colour to refract. Falls back to the app backdrop when idle.
        val artBackdrop = rememberLayerBackdrop()
        val showArtwork = state.hasItem
        val controlsBackdrop: Backdrop = if (showArtwork) artBackdrop else backdrop

        if (showArtwork) {
            // Only the artwork goes into the recorded layer. The scrim is a sibling below so
            // the controls sample the real cover, not a 90%-black version of it.
            Box(
                Modifier
                    .fillMaxSize()
                    .layerBackdrop(artBackdrop)
            ) {
                SongArtwork(
                    trackId = state.trackId,
                    uri = state.artworkUri,
                    modifier = Modifier
                        .fillMaxSize()
                        .blur(14.dp),
                    contentScale = ContentScale.Crop,
                    maxPx = 720
                )
            }
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Ink.copy(alpha = 0.52f),
                                Ink.copy(alpha = 0.70f),
                                Ink.copy(alpha = 0.86f)
                            )
                        )
                    )
            )
        }

        Column(
            Modifier
                .fillMaxSize()
                .padding(start = 24.dp, end = 24.dp, top = 24.dp, bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(Modifier.fillMaxWidth()) {
                // Circular glass back/collapse control, top-left.
                LiquidButton(
                    backdrop = controlsBackdrop,
                    quality = quality,
                    size = 42.dp,
                    modifier = Modifier.align(Alignment.CenterStart),
                    onClick = onCollapse
                ) {
                    ChevronGlyph(tint = Mist, size = 22, down = true)
                }
                Text(
                    "NOW PLAYING",
                    style = MaterialTheme.typography.labelSmall,
                    color = MistDim,
                    modifier = Modifier.align(Alignment.Center)
                )
                Box(
                    Modifier
                        .align(Alignment.CenterEnd)
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.08f))
                        .clickable(onClick = onOpenEq)
                        .padding(horizontal = 16.dp, vertical = 9.dp)
                ) {
                    Text("EQ", color = Accent, style = MaterialTheme.typography.labelSmall)
                }
            }

            Spacer(Modifier.weight(0.6f))

            // The cover is plain artwork - no floating loupe or outline on top of it.
            Box(
                Modifier
                    .size(artSize)
                    .clip(RoundedCornerShape(32.dp))
            ) {
                SongArtwork(
                    trackId = state.trackId,
                    uri = state.artworkUri,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                    maxPx = 900
                )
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

            SeekBar(
                progress = state.progress,
                durationMs = state.durationMs,
                onSeek = onSeek
            )

            Spacer(Modifier.height(18.dp))

            // One glass pane, three plain glyphs, 22dp apart. No per-button circles or
            // outlines: the glass itself is the only surface.
            TransportPill(
                backdrop = controlsBackdrop,
                quality = quality,
                height = 84.dp,
                contentPadding = PaddingValues(horizontal = 24.dp)
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    TransportControl(GlyphType.Previous, glyphSize = 22) { onPrevious() }
                    Spacer(Modifier.width(22.dp))
                    TransportControl(
                        if (state.isPlaying) GlyphType.Pause else GlyphType.Play,
                        glyphSize = 28
                    ) { onTogglePlay() }
                    Spacer(Modifier.width(22.dp))
                    TransportControl(GlyphType.Next, glyphSize = 22) { onNext() }
                }
            }

            Spacer(Modifier.height(16.dp))

            // Shuffle and repeat read their tint/state straight from NowPlayingState.
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlyphButton(onClick = onToggleShuffle) {
                    ShuffleGlyph(
                        tint = if (state.shuffle) Accent else MistDim,
                        size = 22
                    )
                }
                Spacer(Modifier.width(22.dp))
                GlyphButton(onClick = onCycleRepeat) {
                    RepeatGlyph(
                        tint = if (state.repeatMode != Player.REPEAT_MODE_OFF) {
                            Accent
                        } else {
                            MistDim
                        },
                        one = state.repeatMode == Player.REPEAT_MODE_ONE,
                        size = 22
                    )
                }
            }
        }
    }
}

/**
 * Thick Apple Music-style progress pill.
 *
 * The drag is tracked in a local fraction and only committed on finger-up, so the thumb no
 * longer fights the player's polled position (which is what caused the old snap-back).
 * The value is held optimistically until the player reports the sought position.
 */
@Composable
private fun SeekBar(
    progress: Float,
    durationMs: Long,
    onSeek: (Float) -> Unit
) {
    var dragFraction by remember { mutableStateOf<Float?>(null) }
    var pendingFraction by remember { mutableStateOf<Float?>(null) }

    // Drop the optimistic value once the player catches up, so the bar resumes tracking
    // the real position instead of freezing on the last drag.
    LaunchedEffect(progress) {
        val pending = pendingFraction ?: return@LaunchedEffect
        if (abs(progress - pending) < 0.01f) pendingFraction = null
    }

    val displayed = (dragFraction ?: pendingFraction ?: progress).coerceIn(0f, 1f)
    val trackHeight by animateDpAsState(
        targetValue = if (dragFraction != null) 16.dp else 12.dp,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 650f),
        label = "seekBarHeight"
    )

    Column(Modifier.fillMaxWidth()) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(trackHeight)
                .clip(RoundedCornerShape(50))
                .background(Color.White.copy(alpha = 0.22f))
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val width = size.width.toFloat().coerceAtLeast(1f)
                        fun fractionAt(x: Float): Float = (x / width).coerceIn(0f, 1f)

                        down.consume()
                        dragFraction = fractionAt(down.position.x)
                        try {
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes
                                    .firstOrNull { it.id == down.id } ?: break
                                if (!change.pressed) {
                                    change.consume()
                                    val target = fractionAt(change.position.x)
                                    pendingFraction = target
                                    onSeek(target)
                                    dragFraction = null
                                    break
                                }
                                change.consume()
                                dragFraction = fractionAt(change.position.x)
                            }
                        } finally {
                            dragFraction = null
                        }
                    }
                }
        ) {
            Box(
                Modifier
                    .fillMaxWidth(displayed)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.95f))
            )
        }

        Spacer(Modifier.height(7.dp))

        val elapsedMs = (displayed * durationMs).toLong()
        val remainingMs = (durationMs - elapsedMs).coerceAtLeast(0L)
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                formatTime(elapsedMs),
                style = MaterialTheme.typography.labelSmall,
                color = MistDim
            )
            Text(
                "-${formatTime(remainingMs)}",
                style = MaterialTheme.typography.labelSmall,
                color = MistDim
            )
        }
    }
}

/** Plain, circle-free transport target: only the glyph is visible. */
@Composable
private fun TransportControl(
    glyph: GlyphType,
    glyphSize: Int,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        Modifier
            .size(if (glyphSize >= 28) 68.dp else 54.dp)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        TransportGlyph(glyph, Mist, size = glyphSize)
    }
}

/** Transparent tap target for the secondary shuffle/repeat glyphs. */
@Composable
private fun GlyphButton(
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        Modifier
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(12.dp),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

private fun formatTime(ms: Long): String {
    val total = (ms / 1000L).coerceAtLeast(0L)
    return "%d:%02d".format(total / 60, total % 60)
}
