package com.glasswave.ui.screens

import android.Manifest
import android.app.Activity
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.BitmapFactory
import android.media.audiofx.Visualizer
import android.net.Uri
import android.os.Build
import android.view.Surface
import android.view.SurfaceView
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.gestures.verticalDrag
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.List
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.zIndex
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.core.content.ContextCompat
import androidx.media3.common.Player
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.glasswave.data.BackgroundMode
import com.glasswave.data.AnimationSpeed
import com.glasswave.data.BeatRimMode
import com.glasswave.data.GlassQuality
import com.glasswave.data.SleepTimerPreset
import com.glasswave.data.Track
import com.glasswave.playback.BeatAudioSession
import com.glasswave.playback.NowPlayingState
import com.glasswave.playback.QueueEntry
import com.glasswave.playback.QueueState
import com.glasswave.ui.glass.ChevronGlyph
import com.glasswave.ui.glass.FullscreenGlyph
import com.glasswave.ui.glass.GlassCircleButton
import com.glasswave.ui.glass.ScreenRotationGlyph
import com.glasswave.ui.glass.GlyphType
import com.glasswave.ui.glass.GlassPillButton
import com.glasswave.ui.glass.LiquidButton
import com.glasswave.ui.glass.LiquidGlassSwitch
import com.glasswave.ui.glass.LiquidGlassTabBar
import com.glasswave.ui.glass.LocalAnimationSpeed
import com.glasswave.ui.glass.LocalGlassQuality
import com.glasswave.ui.glass.MusicNoteGlyph
import com.glasswave.ui.glass.RepeatGlyph
import com.glasswave.ui.glass.ShuffleGlyph
import com.glasswave.ui.glass.SongArtwork
import com.glasswave.ui.glass.TransportGlyph
import com.glasswave.ui.glass.TransportPill
import com.glasswave.ui.glass.VideoGlyph
import com.glasswave.ui.glass.VideoThumbnail
import com.glasswave.ui.glass.glassGesture
import com.glasswave.ui.glass.liquidGlass
import com.glasswave.ui.glass.liquidGlassInteractive
import com.glasswave.ui.glass.rememberGlassInteraction
import com.glasswave.ui.theme.Accent
import com.glasswave.ui.theme.GlassTheme
import com.glasswave.ui.theme.Ink
import com.glasswave.ui.theme.Mist
import com.glasswave.ui.theme.MistDim
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberCombinedBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun NowPlayingScreen(
    nowPlaying: State<NowPlayingState>,
    backdrop: Backdrop,
    quality: GlassQuality,
    positionMs: State<Long>,
    backgroundMode: BackgroundMode,
    videoPlayAsAudio: Boolean,
    onVideoPlayAsAudioChange: (Boolean) -> Unit,
    doubleTapSeekEnabled: Boolean,
    onSeekTo: (Long) -> Unit,
    likedSongIds: Set<Long>,
    onToggleLike: (Long) -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeek: (Float) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleRepeatOne: () -> Unit,
    queueOpen: Boolean,
    onOpenQueue: () -> Unit,
    player: Player?,
    forceMaxRefreshRate: Boolean,
    maxRefreshRate: Float,
    playbackSpeed: Float,
    showSongSpeedControl: Boolean,
    onSpeedChange: (Float) -> Unit,
    experimentalPitchControl: Boolean,
    playbackPitch: Float,
    onPitchChange: (Float) -> Unit,
    linkSpeedPitch: Boolean,
    onLinkSpeedPitchChange: (Boolean) -> Unit,
    sleepPreset: SleepTimerPreset,
    sleepDeadline: Long,
    beatPulseEnabled: Boolean,
    onCollapse: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by nowPlaying
    // Instant icon: optimistic on tap, reconciled by the playWhenReady listener.
    var optimisticPlaying by remember { mutableStateOf<Boolean?>(null) }
    LaunchedEffect(state.playWhenReady) { optimisticPlaying = null }
    val playing = optimisticPlaying ?: state.playWhenReady

    // Bass energy for the experimental rim pulse (visualizer, or a gentle fallback).
    val beatEnergy: State<Float> = if (beatPulseEnabled) {
        rememberBeatEnergy()
    } else {
        remember { mutableStateOf(0f) }
    }
    // Dominant album colour for the Album Aura rim (warm-white fallback).
    val albumAuraColor = rememberAlbumAuraColor(state.artworkUri)

    // Speed selector. Audio/Video mode is hoisted so external files can pick it.
    var showSpeedSelector by remember { mutableStateOf(false) }

    // Slide the sheet in with a graphicsLayer translation (no layout offset changes).
    var appeared by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { appeared = true }
    val relaxedAnimations = LocalAnimationSpeed.current == AnimationSpeed.RELAXED
    val enterOffset by animateDpAsState(
        targetValue = if (appeared) 0.dp else 26.dp,
        animationSpec = if (relaxedAnimations) {
            spring(dampingRatio = 0.9f, stiffness = 210f)
        } else {
            spring(dampingRatio = 0.85f, stiffness = 380f)
        },
        label = "sheetEnter"
    )
    val scope = rememberCoroutineScope()
    // Plain float state for the live drag (updated synchronously, no per-event coroutines),
    // animated back to zero with `animate` when the drag is released.
    var swipeOffset by remember { mutableFloatStateOf(0f) }
    val collapseThreshold = with(LocalDensity.current) { 85.dp.toPx() }

    // Video-only chrome: fullscreen mode and manual orientation.
    val activity = LocalContext.current as? Activity
    var isVideoFullscreen by remember { mutableStateOf(false) }
    var landscape by remember {
        mutableStateOf(
            activity?.resources?.configuration?.orientation == Configuration.ORIENTATION_LANDSCAPE
        )
    }

    if (isVideoFullscreen && state.isVideo) {
        VideoFullscreen(
            title = state.title,
            player = player,
            positionMs = positionMs,
            durationMs = state.durationMs,
            isPlaying = playing,
            repeatMode = state.repeatMode,
            onSeek = onSeek,
            onSeekTo = onSeekTo,
            onTogglePlay = {
                optimisticPlaying = !playing
                onTogglePlay()
            },
            onNext = onNext,
            onPrevious = onPrevious,
            onToggleRepeatOne = onToggleRepeatOne,
            onExit = { isVideoFullscreen = false },
            playbackSpeed = playbackSpeed,
            onSpeedChange = onSpeedChange,
            forceMaxRefreshRate = forceMaxRefreshRate,
            maxRefreshRate = maxRefreshRate,
            backdrop = backdrop,
            quality = quality
        )
        return
    }

    fun springBack() {
        scope.launch {
            animate(
                initialValue = swipeOffset,
                targetValue = 0f,
                animationSpec = spring(dampingRatio = 0.85f, stiffness = 420f)
            ) { value, _ -> swipeOffset = value }
        }
    }

    // Closing animates the sheet down in the draw phase before leaving the screen.
    var closing by remember { mutableStateOf(false) }
    fun collapseAnimated() {
        if (closing) return
        closing = true
        scope.launch {
            animate(
                initialValue = swipeOffset,
                targetValue = 2200f,
                animationSpec = if (relaxedAnimations) {
                    tween(
                        durationMillis = 429,
                        easing = CubicBezierEasing(0.22f, 1.0f, 0.36f, 1.0f)
                    )
                } else {
                    tween(durationMillis = 260)
                }
            ) { value, _ -> swipeOffset = value }
            onCollapse()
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

    BackHandler { collapseAnimated() }

    BoxWithConstraints(
        modifier
            .fillMaxSize()
            .nestedScroll(dismissNestedScroll)
            .graphicsLayer {
                // Both the open slide and swipe-to-dismiss move the sheet in the draw
                // phase only: no layout passes while dragging.
                translationY = swipeOffset + enterOffset.toPx()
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
        // Artwork-backed glass is optional: with the setting off, the controls sample the
        // plain root backdrop and this screen keeps the clean background.
        val showArtwork = state.hasItem && backgroundMode == BackgroundMode.BLURRED_SONG
        val controlsBackdrop: Backdrop = if (showArtwork) artBackdrop else backdrop

        if (showArtwork) {
            // Only the artwork goes into the recorded layer. The scrim is a sibling below so
            // the controls sample the real cover, not a 55%-black version of it.
            Box(
                Modifier
                    .fillMaxSize()
                    .layerBackdrop(artBackdrop)
            ) {
                val videoUri = state.videoUri
                if (state.isVideo && videoPlayAsAudio && videoUri != null) {
                    // VLC-style "play as audio": show the video's frame instead of the
                    // surface, while the MP4 keeps playing.
                    VideoThumbnail(
                        uri = videoUri,
                        modifier = Modifier
                            .fillMaxSize()
                            .blur(55.dp),
                        maxPx = 720
                    )
                } else {
                    SongArtwork(
                        trackId = state.trackId,
                        uri = state.artworkUri,
                        modifier = Modifier
                            .fillMaxSize()
                            .blur(55.dp),
                        contentScale = ContentScale.Crop,
                        maxPx = 720
                    )
                }
            }
            // Theme-matching scrim, shared with the library background.
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        if (GlassTheme.isDark) {
                            Color.Black.copy(alpha = 0.55f)
                        } else {
                            Color.White.copy(alpha = 0.65f)
                        }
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
                GlassCircleAction(
                    onClick = { collapseAnimated() },
                    backdrop = controlsBackdrop,
                    quality = quality,
                    size = 42.dp,
                    modifier = Modifier.align(Alignment.CenterStart)
                ) {
                    ChevronGlyph(tint = Mist, size = 22, down = true)
                }
                Text(
                    "NOW PLAYING",
                    style = MaterialTheme.typography.labelSmall,
                    color = MistDim,
                    modifier = Modifier.align(Alignment.Center)
                )
                Row(
                    Modifier
                        .align(Alignment.CenterEnd)
                        .graphicsLayer { clip = false },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Heart / like toggle for the current track, with a spring bounce.
                    val liked = state.trackId?.let { it in likedSongIds } == true
                    val heartScale = remember { Animatable(1f) }
                    LaunchedEffect(liked) {
                        if (liked) {
                            heartScale.snapTo(0.7f)
                            heartScale.animateTo(
                                1f,
                                spring(dampingRatio = 0.4f, stiffness = 500f)
                            )
                        }
                    }
                    GlassCircleAction(
                        onClick = { state.trackId?.let(onToggleLike) },
                        backdrop = controlsBackdrop,
                        quality = quality,
                        size = 42.dp
                    ) {
                        Icon(
                            imageVector = if (liked) {
                                Icons.Rounded.Favorite
                            } else {
                                Icons.Rounded.FavoriteBorder
                            },
                            contentDescription = if (liked) "Unlike" else "Like",
                            tint = if (liked) Accent else Mist,
                            modifier = Modifier
                                .size(23.dp)
                                .graphicsLayer {
                                    scaleX = heartScale.value
                                    scaleY = heartScale.value
                                }
                        )
                    }
                }
            }

            Spacer(Modifier.weight(0.6f))

            // The cover is plain artwork with an optional double-tap seek gesture.
            var seekFeedback by remember { mutableStateOf<Boolean?>(null) }
            LaunchedEffect(seekFeedback) {
                if (seekFeedback != null) {
                    delay(700)
                    seekFeedback = null
                }
            }
            Box(
                Modifier
                    .size(artSize)
                    // Beat rim is drawn strictly OUTSIDE the cover, before the clip.
                    .then(
                        if (beatPulseEnabled) {
                            Modifier.beatRim(
                                energy = beatEnergy,
                                mode = BeatRimMode.PURE_GLASS,
                                intensity = 1f,
                                cornerRadius = if (state.isVideo) 24.dp else 32.dp,
                                auraColor = albumAuraColor
                            )
                        } else {
                            Modifier
                        }
                    )
                    .clip(RoundedCornerShape(if (state.isVideo) 24.dp else 32.dp))
                    .pointerInput(doubleTapSeekEnabled, state.durationMs) {
                        if (!doubleTapSeekEnabled) return@pointerInput
                        detectTapGestures(
                            onDoubleTap = { offset ->
                                val backward = offset.x < size.width / 2f
                                val current = positionMs.value
                                val target = if (backward) {
                                    (current - 5000L).coerceAtLeast(0L)
                                } else {
                                    (current + 5000L)
                                        .coerceAtMost(state.durationMs.coerceAtLeast(0L))
                                }
                                onSeekTo(target)
                                seekFeedback = backward
                            }
                        )
                    }
            ) {
                if (state.isVideo) {
                    val videoUri = state.videoUri
                    if (videoPlayAsAudio && videoUri != null) {
                        VideoThumbnail(
                            uri = videoUri,
                            modifier = Modifier.fillMaxSize(),
                            maxPx = 900
                        )
                    } else {
                        // MP4 from the Videos tab: play it inline instead of showing a cover.
                        AndroidView(
                            factory = { ctx ->
                                PlayerView(ctx).apply {
                                    useController = false
                                    resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                                }
                            },
                            update = { view ->
                                view.player = player
                                if (forceMaxRefreshRate) {
                                    view.post {
                                        applyVideoSurfaceRefreshRate(view, maxRefreshRate)
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                } else {
                    SongArtwork(
                        trackId = state.trackId,
                        uri = state.artworkUri,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop,
                        maxPx = 900
                    )
                }

                // Rewind / forward feedback pills, fading out after 700ms.
                SeekFeedbackPill(
                    backward = true,
                    visible = seekFeedback == true,
                    backdrop = controlsBackdrop,
                    quality = quality
                )
                SeekFeedbackPill(
                    backward = false,
                    visible = seekFeedback == false,
                    backdrop = controlsBackdrop,
                    quality = quality
                )
            }

            if (state.isVideo) {
                Spacer(Modifier.height(12.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LiquidGlassTabBar(
                        tabs = listOf("Audio", "Video"),
                        selected = if (videoPlayAsAudio) 0 else 1,
                        onSelect = { onVideoPlayAsAudioChange(it == 0) },
                        backdrop = backdrop,
                        quality = quality,
                        compact = true,
                        modifier = Modifier.width(176.dp),
                        height = 44.dp,
                        dropletRestHeight = 40.dp,
                        dropletActiveHeight = 48.dp
                    )
                    GlassCircleAction(
                        onClick = {
                            landscape = !landscape
                            activity?.requestedOrientation = if (landscape) {
                                ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                            } else {
                                ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                            }
                        },
                        backdrop = controlsBackdrop,
                        quality = quality,
                        size = 40.dp
                    ) {
                        ScreenRotationGlyph(tint = Mist, size = 16)
                    }
                    GlassCircleAction(
                        onClick = { isVideoFullscreen = true },
                        backdrop = controlsBackdrop,
                        quality = quality,
                        size = 40.dp
                    ) {
                        FullscreenGlyph(tint = Mist, size = 16)
                    }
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

            SeekBar(
                positionMs = positionMs,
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
                        if (playing) GlyphType.Pause else GlyphType.Play,
                        glyphSize = 28
                    ) {
                        optimisticPlaying = !playing
                        onTogglePlay()
                    }
                    Spacer(Modifier.width(22.dp))
                    TransportControl(GlyphType.Next, glyphSize = 22) { onNext() }
                }
            }

            Spacer(Modifier.height(16.dp))

            // Shuffle, repeat, queue and speed as tactile circular glass buttons.
            Row(
                Modifier
                    .fillMaxWidth()
                    .graphicsLayer { clip = false },
                horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val shuffleActive = state.shuffle
                GlassCircleAction(
                    onClick = onToggleShuffle,
                    backdrop = controlsBackdrop,
                    quality = quality,
                    active = shuffleActive
                ) {
                    ShuffleGlyph(tint = if (shuffleActive) Accent else MistDim, size = 20)
                }

                val repeatActive = state.repeatMode != Player.REPEAT_MODE_OFF
                GlassCircleAction(
                    onClick = onCycleRepeat,
                    backdrop = controlsBackdrop,
                    quality = quality,
                    active = repeatActive
                ) {
                    RepeatGlyph(
                        tint = if (repeatActive) Accent else MistDim,
                        one = state.repeatMode == Player.REPEAT_MODE_ONE,
                        size = 20
                    )
                }

                GlassCircleAction(
                    onClick = onOpenQueue,
                    backdrop = controlsBackdrop,
                    quality = quality,
                    active = queueOpen
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.List,
                        contentDescription = "Queue",
                        tint = if (queueOpen) Accent else MistDim,
                        modifier = Modifier.size(20.dp)
                    )
                }

                if (state.isVideo || showSongSpeedControl) {
                    val speedActive = showSpeedSelector || playbackSpeed != 1.0f
                    GlassCircleAction(
                        onClick = { showSpeedSelector = !showSpeedSelector },
                        backdrop = controlsBackdrop,
                        quality = quality,
                        active = speedActive
                    ) {
                        Text(
                            formatSpeed(playbackSpeed),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (speedActive) Accent else MistDim
                        )
                    }
                }
            }
        }

        // Floating speed card: drawn above the content so it never squishes the artwork.
        if (showSpeedSelector && (state.isVideo || showSongSpeedControl)) {
            SpeedPopoverCard(
                speed = playbackSpeed,
                onSpeedChange = onSpeedChange,
                backdrop = controlsBackdrop,
                quality = quality,
                pitchEnabled = experimentalPitchControl,
                pitch = playbackPitch,
                onPitchChange = onPitchChange,
                linkSpeedPitch = linkSpeedPitch,
                onLinkSpeedPitchChange = onLinkSpeedPitchChange,
                sleepPreset = sleepPreset,
                sleepDeadline = sleepDeadline,
                positionMs = positionMs,
                durationMs = state.durationMs,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(start = 24.dp, end = 24.dp, bottom = 182.dp)
                    .zIndex(5f)
            )
        }
    }
}

/** Animated Â±5s glass pill anchored to one side of the artwork. */
@Composable
private fun BoxScope.SeekFeedbackPill(
    backward: Boolean,
    visible: Boolean,
    backdrop: Backdrop,
    quality: GlassQuality
) {
    AnimatedVisibility(
        visible = visible,
        modifier = Modifier
            .align(if (backward) Alignment.CenterStart else Alignment.CenterEnd)
            .padding(
                start = if (backward) 12.dp else 0.dp,
                end = if (backward) 0.dp else 12.dp
            ),
        enter = fadeIn(tween(120)) + scaleIn(initialScale = 0.85f),
        exit = fadeOut(tween(220))
    ) {
        Box(
            Modifier
                .clip(RoundedCornerShape(50))
                .liquidGlass(backdrop, quality, RoundedCornerShape(50), radius = 14.dp)
                .padding(horizontal = 14.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                if (backward) "-5s" else "+5s",
                style = MaterialTheme.typography.labelSmall,
                color = Mist
            )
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
    positionMs: State<Long>,
    durationMs: Long,
    onSeek: (Float) -> Unit
) {
    // Fast position polling is read here only: this composable has no glass, so 100ms
    // ticks can never re-record the backdrop lenses.
    val position = positionMs.value
    val progress = if (durationMs > 0L) {
        (position.toFloat() / durationMs).coerceIn(0f, 1f)
    } else {
        0f
    }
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

/**
 * Modal Up Next sheet: the playing track pinned on top, a reorderable/removable upcoming
 * list, and a searchable library picker for appending songs.
 */
@Composable
fun QueueOverlay(
    queue: QueueState,
    libraryTracks: List<Track>,
    onDismiss: () -> Unit,
    onJump: (Int) -> Unit,
    onMove: (Int, Int) -> Unit,
    onRemove: (Int) -> Unit,
    onClearUpNext: () -> Unit,
    onAddSong: (Track) -> Unit,
    backdrop: Backdrop,
    quality: GlassQuality
) {
    var showPicker by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var addedIds by remember { mutableStateOf(emptySet<Long>()) }
    val density = LocalDensity.current
    val lazyListState = rememberLazyListState()
    var rowHeightPx by remember { mutableStateOf(with(density) { 64.dp.toPx() }) }

    // Snapshot of the upcoming items, kept in sync with ExoPlayer's timeline.
    val upcomingQueue = remember { mutableStateListOf<QueueEntry>() }
    var isDraggingQueueItem by remember { mutableStateOf(false) }
    var draggedUid by remember { mutableStateOf<String?>(null) }
    var dragOffsetY by remember { mutableStateOf(0f) }

    LaunchedEffect(queue, isDraggingQueueItem) {
        // While dragging, the local list is authoritative: a player timeline refresh
        // must never overwrite or freeze it mid-gesture.
        if (isDraggingQueueItem) return@LaunchedEffect
        val incoming = queue.entries.filter { it.index > queue.currentIndex }
        // Only re-sync when the queue really changed (added / removed / cleared) or the
        // current index moved. Pure moveMediaItem timeline events match our local order
        // and must not reset uids or drag state.
        if (upcomingQueue.map { it.mediaId } == incoming.map { it.mediaId }) {
            return@LaunchedEffect
        }
        upcomingQueue.clear()
        upcomingQueue.addAll(incoming)
    }

    /** Swaps adjacent rows and commits each swap to ExoPlayer in the same update. */
    fun handleDrag(uid: String, deltaY: Float) {
        dragOffsetY += deltaY
        var currentIndex = upcomingQueue.indexOfFirst { it.uid == uid }
        if (currentIndex < 0) return
        val baseOffset = queue.currentIndex + 1

        while (dragOffsetY > rowHeightPx * 0.5f && currentIndex < upcomingQueue.lastIndex) {
            val below = upcomingQueue[currentIndex + 1]
            upcomingQueue[currentIndex + 1] = upcomingQueue[currentIndex]
            upcomingQueue[currentIndex] = below
            onMove(baseOffset + currentIndex, baseOffset + currentIndex + 1)
            dragOffsetY -= rowHeightPx
            currentIndex += 1
        }
        while (dragOffsetY < -rowHeightPx * 0.5f && currentIndex > 0) {
            val above = upcomingQueue[currentIndex - 1]
            upcomingQueue[currentIndex - 1] = upcomingQueue[currentIndex]
            upcomingQueue[currentIndex] = above
            onMove(baseOffset + currentIndex, baseOffset + currentIndex - 1)
            dragOffsetY += rowHeightPx
            currentIndex -= 1
        }
    }

    // Edge auto-scroll while dragging near the top or bottom of the viewport.
    LaunchedEffect(draggedUid, dragOffsetY) {
        val uid = draggedUid ?: return@LaunchedEffect
        val index = upcomingQueue.indexOfFirst { it.uid == uid }
        if (index < 0) return@LaunchedEffect
        val info = lazyListState.layoutInfo
        val item = info.visibleItemsInfo.firstOrNull { it.index == index }
            ?: return@LaunchedEffect
        val center = item.offset + item.size / 2f + dragOffsetY
        val edge = with(density) { 48.dp.toPx() }
        when {
            center < info.viewportStartOffset + edge ->
                lazyListState.scrollBy(-rowHeightPx / 3f)
            center > info.viewportEndOffset - edge ->
                lazyListState.scrollBy(rowHeightPx / 3f)
        }
    }

    BackHandler {
        if (showPicker) showPicker = false else onDismiss()
    }

    GlassOverlayScrim(onDismiss = onDismiss, contentAlignment = Alignment.BottomCenter) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .liquidGlass(backdrop, quality, RoundedCornerShape(28.dp), radius = 24.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {}
                .padding(18.dp)
        ) {
            Row(
                Modifier.graphicsLayer { clip = false },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Up Next", style = MaterialTheme.typography.titleLarge, color = Mist)
                    Text(
                        "${(queue.entries.size - queue.currentIndex - 1).coerceAtLeast(0)} tracks",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MistDim
                    )
                }
                QueuePill(
                    text = "Clear",
                    onClick = onClearUpNext,
                    backdrop = backdrop,
                    quality = quality
                )
                Spacer(Modifier.width(8.dp))
                QueuePill(
                    text = if (showPicker) "Done" else "+ Add Songs",
                    onClick = {
                        showPicker = !showPicker
                        query = ""
                    },
                    backdrop = backdrop,
                    quality = quality
                )
            }

            Spacer(Modifier.height(12.dp))

            queue.entries.getOrNull(queue.currentIndex)?.let { current ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Accent.copy(alpha = 0.10f))
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SongArtwork(
                        trackId = current.trackId,
                        uri = current.artworkUri,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(11.dp)),
                        maxPx = 160
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            current.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = Mist,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            current.artist,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MistDim,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    TransportGlyph(GlyphType.Play, Accent, size = 16)
                }
            }

            Spacer(Modifier.height(10.dp))

            if (showPicker) {
                AddSongsPicker(
                    tracks = libraryTracks,
                    query = query,
                    onQueryChange = { query = it },
                    addedIds = addedIds,
                    onAdd = { track ->
                        onAddSong(track)
                        addedIds = addedIds + track.id
                    }
                )
            } else {
                if (upcomingQueue.isEmpty()) {
                    Text(
                        "Nothing up next",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MistDim,
                        modifier = Modifier.padding(12.dp)
                    )
                } else {
                    LazyColumn(
                        state = lazyListState,
                        modifier = Modifier
                            .heightIn(max = 340.dp)
                            // Dragged rows stay inside the list and never float over the
                            // Up Next header or the pinned now-playing card.
                            .clipToBounds(),
                        contentPadding = PaddingValues(top = 8.dp, bottom = 24.dp),
                        // The handle owns vertical drags: the list must not scroll too.
                        userScrollEnabled = !isDraggingQueueItem
                    ) {
                        items(upcomingQueue, key = { it.uid }, contentType = { "queue" }) { entry ->
                            val dragging = draggedUid == entry.uid
                            QueueRow(
                                entry = entry,
                                dragging = dragging,
                                // Read in the draw phase: drag deltas never recompose rows.
                                dragOffsetY = { if (draggedUid == entry.uid) dragOffsetY else 0f },
                                modifier = if (dragging) {
                                    Modifier.zIndex(10f)
                                } else {
                                    // Neighbours glide out of the way instead of overlapping.
                                    Modifier.animateItem()
                                },
                                onMeasured = { rowHeightPx = it },
                                onJump = { onJump(entry.index) },
                                onRemove = { onRemove(entry.index) },
                                onDragStart = {
                                    isDraggingQueueItem = true
                                    draggedUid = entry.uid
                                    dragOffsetY = 0f
                                },
                                onDrag = { handleDrag(entry.uid, it) },
                                onDragEnd = {
                                    // Swaps are already committed to the player: just clear.
                                    isDraggingQueueItem = false
                                    draggedUid = null
                                    dragOffsetY = 0f
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QueueRow(
    entry: QueueEntry,
    dragging: Boolean,
    dragOffsetY: () -> Float,
    onMeasured: (Float) -> Unit,
    onJump: () -> Unit,
    onRemove: () -> Unit,
    onDragStart: () -> Unit,
    onDrag: (Float) -> Unit,
    onDragEnd: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier
            .fillMaxWidth()
            // Real measured height feeds the swap threshold.
            .onGloballyPositioned { onMeasured(it.size.height.toFloat()) }
            .graphicsLayer {
                translationY = dragOffsetY()
                if (dragging) {
                    scaleX = 1.03f
                    scaleY = 1.03f
                    shadowElevation = 12f
                }
            }
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onJump)
            .padding(horizontal = 6.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SongArtwork(
            trackId = entry.trackId,
            uri = entry.artworkUri,
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(10.dp)),
            maxPx = 128
        )
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f)) {
            Text(
                entry.title,
                style = MaterialTheme.typography.titleMedium,
                color = Mist,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                entry.artist,
                style = MaterialTheme.typography.bodyMedium,
                color = MistDim,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Box(
            Modifier
                .size(32.dp)
                .clickable(onClick = onRemove),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Remove from queue",
                tint = MistDim,
                modifier = Modifier.size(16.dp)
            )
        }
        Box(
            Modifier
                .size(48.dp)
                // Keyed ONLY on the stable uid: swapping rows mid-drag must never cancel
                // the active gesture.
                .pointerInput(entry.uid) {
                    awaitEachGesture {
                        try {
                            // Claim the touch in the Initial pass, before LazyColumn or the
                            // swipe-to-dismiss detector can turn it into something else.
                            val down = awaitFirstDown(
                                requireUnconsumed = false,
                                pass = PointerEventPass.Initial
                            )
                            down.consume()
                            onDragStart()
                            var pressed = true
                            while (pressed) {
                                val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                                val change = event.changes.firstOrNull { it.id == down.id }
                                if (change == null || !change.pressed) {
                                    pressed = false
                                } else {
                                    change.consume()
                                    onDrag(change.positionChange().y)
                                }
                            }
                        } finally {
                            // Release or cancel: never leave drag state stuck.
                            onDragEnd()
                        }
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Menu,
                contentDescription = "Reorder",
                tint = MistDim,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun AddSongsPicker(
    tracks: List<Track>,
    query: String,
    onQueryChange: (String) -> Unit,
    addedIds: Set<Long>,
    onAdd: (Track) -> Unit
) {
    val filtered = remember(tracks, query) {
        val q = query.trim()
        if (q.isEmpty()) {
            tracks
        } else {
            tracks.filter {
                it.title.contains(q, true) ||
                    it.artist.contains(q, true) ||
                    it.album.contains(q, true)
            }
        }
    }

    Column {
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(GlassTheme.overlay(0.08f))
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.weight(1f)) {
                if (query.isEmpty()) {
                    Text(
                        "Search library",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MistDim
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = Mist),
                    cursorBrush = SolidColor(Accent),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        LazyColumn(Modifier.heightIn(max = 300.dp)) {
            items(filtered, key = { it.id }, contentType = { "song" }) { track ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onAdd(track) }
                        .padding(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SongArtwork(
                        trackId = track.id,
                        uri = track.artworkUri,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(9.dp)),
                        maxPx = 128
                    )
                    Spacer(Modifier.width(8.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            track.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = Mist,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            track.artist,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MistDim,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (track.id in addedIds) {
                        Text("Added", style = MaterialTheme.typography.labelSmall, color = Accent)
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            tint = MistDim,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

/** Glass capsule used in the Up Next header, with reliable taps and a press scale. */
@Composable
private fun QueuePill(
    text: String,
    onClick: () -> Unit,
    backdrop: Backdrop,
    quality: GlassQuality
) {
    GlassPillButton(
        onClick = onClick,
        backdrop = backdrop,
        quality = quality,
        radius = 12.dp
    ) {
        Text(text, style = MaterialTheme.typography.labelSmall, color = Mist)
    }
}

/**
 * Edge-to-edge video mode.
 *
 * Hides system bars while visible, restores them (and the orientation) on exit. A single
 * tap toggles the glass HUD, a double tap seeks Â±5s, and the HUD auto-hides after 3.5s
 * while playing.
 */
@Composable
private fun VideoFullscreen(
    title: String,
    player: Player?,
    positionMs: State<Long>,
    durationMs: Long,
    isPlaying: Boolean,
    repeatMode: Int,
    onSeek: (Float) -> Unit,
    onSeekTo: (Long) -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onToggleRepeatOne: () -> Unit,
    onExit: () -> Unit,
    playbackSpeed: Float,
    onSpeedChange: (Float) -> Unit,
    forceMaxRefreshRate: Boolean,
    maxRefreshRate: Float,
    backdrop: Backdrop,
    quality: GlassQuality
) {
    val activity = LocalContext.current as? Activity
    var showControls by remember { mutableStateOf(true) }
    var showSpeedSelector by remember { mutableStateOf(false) }
    var landscape by remember {
        mutableStateOf(
            activity?.resources?.configuration?.orientation == Configuration.ORIENTATION_LANDSCAPE
        )
    }
    var seekFeedback by remember { mutableStateOf<Boolean?>(null) }

    BackHandler { onExit() }

    DisposableEffect(activity) {
        val window = activity?.window
        val controller = if (window != null) {
            WindowCompat.getInsetsController(window, window.decorView)
        } else {
            null
        }
        controller?.hide(WindowInsetsCompat.Type.systemBars())
        controller?.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        onDispose {
            controller?.show(WindowInsetsCompat.Type.systemBars())
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    // Auto-hide the HUD while playing.
    LaunchedEffect(showControls, isPlaying) {
        if (showControls && isPlaying) {
            delay(3500)
            showControls = false
        }
    }
    LaunchedEffect(seekFeedback) {
        if (seekFeedback != null) {
            delay(700)
            seekFeedback = null
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black)
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = { showControls = !showControls },
                    onDoubleTap = { offset ->
                        val backward = offset.x < size.width / 2f
                        val current = positionMs.value
                        val target = if (backward) {
                            (current - 5000L).coerceAtLeast(0L)
                        } else {
                            (current + 5000L).coerceAtMost(durationMs.coerceAtLeast(0L))
                        }
                        onSeekTo(target)
                        seekFeedback = backward
                    }
                )
            }
    ) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    useController = false
                    resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                }
            },
            update = { view ->
                view.player = player
                if (forceMaxRefreshRate) {
                    view.post { applyVideoSurfaceRefreshRate(view, maxRefreshRate) }
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        AnimatedVisibility(
            visible = seekFeedback != null,
            modifier = Modifier.align(
                if (seekFeedback == true) Alignment.CenterStart else Alignment.CenterEnd
            ),
            enter = fadeIn(tween(120)) + scaleIn(initialScale = 0.85f),
            exit = fadeOut(tween(220))
        ) {
            Box(
                Modifier
                    .padding(horizontal = 20.dp)
                    .clip(RoundedCornerShape(50))
                    .liquidGlass(backdrop, quality, RoundedCornerShape(50), radius = 14.dp)
                    .padding(horizontal = 16.dp, vertical = 9.dp)
            ) {
                Text(
                    if (seekFeedback == true) "-5s" else "+5s",
                    style = MaterialTheme.typography.labelSmall,
                    color = Mist
                )
            }
        }

        AnimatedVisibility(
            visible = showControls,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(180))
        ) {
            Box(Modifier.fillMaxSize()) {
                // Subtle dark scrim behind the HUD.
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.35f))
                )

                Row(
                    Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LiquidButton(
                        backdrop = backdrop,
                        quality = quality,
                        size = 40.dp,
                        onClick = onExit
                    ) {
                        FullscreenGlyph(tint = Mist, size = 18, exit = true)
                    }
                    Spacer(Modifier.width(10.dp))
                    Text(
                        title,
                        style = MaterialTheme.typography.titleMedium,
                        color = Mist,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(10.dp))
                    SpeedPill(
                        speed = playbackSpeed,
                        onClick = { showSpeedSelector = !showSpeedSelector },
                        backdrop = backdrop,
                        quality = quality
                    )
                    Spacer(Modifier.width(8.dp))
                    FullscreenPill(
                        onClick = onToggleRepeatOne,
                        backdrop = backdrop,
                        quality = quality
                    ) {
                        RepeatGlyph(
                            tint = if (repeatMode != Player.REPEAT_MODE_OFF) Accent else Mist,
                            one = repeatMode == Player.REPEAT_MODE_ONE,
                            size = 16
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    FullscreenPill(
                        onClick = {
                            landscape = !landscape
                            activity?.requestedOrientation = if (landscape) {
                                ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                            } else {
                                ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                            }
                        },
                        backdrop = backdrop,
                        quality = quality
                    ) {
                        ScreenRotationGlyph(tint = Mist, size = 14)
                        Spacer(Modifier.width(5.dp))
                        Text(
                            if (landscape) "Portrait" else "Landscape",
                            style = MaterialTheme.typography.labelSmall,
                            color = Mist
                        )
                    }
                }

                if (showSpeedSelector) {
                    SpeedPopoverCard(
                        speed = playbackSpeed,
                        onSpeedChange = onSpeedChange,
                        backdrop = backdrop,
                        quality = quality,
                        positionMs = positionMs,
                        durationMs = durationMs,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 76.dp, start = 12.dp, end = 12.dp)
                    )
                }

                Column(
                    Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 18.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    SeekBar(
                        positionMs = positionMs,
                        durationMs = durationMs,
                        onSeek = onSeek
                    )
                    Spacer(Modifier.height(12.dp))
                    TransportPill(
                        backdrop = backdrop,
                        quality = quality,
                        height = 72.dp,
                        contentPadding = PaddingValues(horizontal = 24.dp)
                    ) {
                        Row(
                            Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            TransportControl(GlyphType.Previous, glyphSize = 20) { onPrevious() }
                            Spacer(Modifier.width(22.dp))
                            TransportControl(
                                if (isPlaying) GlyphType.Pause else GlyphType.Play,
                                glyphSize = 26
                            ) { onTogglePlay() }
                            Spacer(Modifier.width(22.dp))
                            TransportControl(GlyphType.Next, glyphSize = 20) { onNext() }
                        }
                    }
                }
            }
        }
    }
}

/** Compact glass pill for the fullscreen HUD. */
@Composable
private fun FullscreenPill(
    onClick: () -> Unit,
    backdrop: Backdrop,
    quality: GlassQuality,
    content: @Composable RowScope.() -> Unit
) {
    Row(
        Modifier
            .clip(CircleShape)
            .liquidGlass(backdrop, quality, CircleShape, radius = 12.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content
    )
}

private val SPEED_OPTIONS = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f)
private val PITCH_PRESETS = listOf("Slowed" to 0.85f, "Normal" to 1.0f, "Nightcore" to 1.20f)

/** "1x", "1.25x", "0.75x", ... */
private fun formatSpeed(speed: Float): String {
    val rounded = (speed * 100).roundToInt() / 100f
    val text = if (rounded % 1f == 0f) {
        rounded.toInt().toString()
    } else {
        "%.2f".format(rounded).trimEnd('0').trimEnd('.')
    }
    return text + "x"
}

/** 46dp glass circle with the tactile rubber-band press/drag physics. */
@Composable
private fun GlassCircleAction(
    onClick: () -> Unit,
    backdrop: Backdrop,
    quality: GlassQuality,
    active: Boolean = false,
    size: Dp = 46.dp,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    // Exactly the Home Screen button: LiquidButton = glassGesture + liquidGlass sharing one
    // GlassInteractionState, so press squash, drag stretch and spring-back are identical.
    GlassCircleButton(
        onClick = onClick,
        backdrop = backdrop,
        quality = quality,
        modifier = modifier,
        size = size
    ) {
        if (active) {
            Box(
                Modifier
                    .matchParentSize()
                    .clip(CircleShape)
                    .background(
                        if (GlassTheme.isDark) {
                            Color.White.copy(alpha = 0.22f)
                        } else {
                            Color.Black.copy(alpha = 0.14f)
                        }
                    )
            )
        }
        content()
    }
}

@Composable
private fun SpeedPill(
    speed: Float,
    onClick: () -> Unit,
    backdrop: Backdrop,
    quality: GlassQuality
) {
    Box(
        Modifier
            .clip(CircleShape)
            .liquidGlass(backdrop, quality, CircleShape, radius = 12.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Text(formatSpeed(speed), style = MaterialTheme.typography.labelSmall, color = Mist)
    }
}

/**
 * Floating speed card: live readout, reset, slim scrubbers, presets, optional pitch
 * controls and the sleep-timer countdown.
 */
@Composable
private fun SpeedPopoverCard(
    speed: Float,
    onSpeedChange: (Float) -> Unit,
    backdrop: Backdrop,
    quality: GlassQuality,
    positionMs: State<Long>,
    durationMs: Long,
    modifier: Modifier = Modifier,
    pitchEnabled: Boolean = false,
    pitch: Float = 1f,
    onPitchChange: (Float) -> Unit = {},
    linkSpeedPitch: Boolean = true,
    onLinkSpeedPitchChange: (Boolean) -> Unit = {},
    sleepPreset: SleepTimerPreset = SleepTimerPreset.OFF,
    sleepDeadline: Long = 0L
) {
    Column(
        modifier
            .fillMaxWidth()
            .graphicsLayer { clip = false }
            .liquidGlass(backdrop, quality, RoundedCornerShape(26.dp), radius = 22.dp)
            // Balanced translucent backing, drawn to the rounded shape without
            // clipping children (dragged pills may leave the card).
            .background(
                color = if (GlassTheme.isDark) {
                    Color(0xFF121216).copy(alpha = 0.62f)
                } else {
                    Color(0xFFFFFFFF).copy(alpha = 0.72f)
                },
                shape = RoundedCornerShape(26.dp)
            )
            .padding(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Playback Speed",
                style = MaterialTheme.typography.titleMedium,
                color = Mist,
                modifier = Modifier.weight(1f)
            )
            Text(formatSpeed(speed), style = MaterialTheme.typography.titleMedium, color = Accent)
            Spacer(Modifier.width(10.dp))
            GlassPillButton(
                onClick = {
                    // Reset BOTH speed and pitch back to Normal (1x).
                    onSpeedChange(1.0f)
                    onPitchChange(1.0f)
                },
                backdrop = backdrop,
                quality = quality,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text("Reset", style = MaterialTheme.typography.labelSmall, color = MistDim)
            }
        }

        if (sleepPreset != SleepTimerPreset.OFF) {
            Spacer(Modifier.height(6.dp))
            Text(
                "Sleep ${sleepRemainingLabel(sleepPreset, sleepDeadline, positionMs, durationMs)}",
                style = MaterialTheme.typography.labelSmall,
                color = Accent
            )
        }

        Spacer(Modifier.height(8.dp))
        SlimSlider(
            value = speed,
            range = 0.5f..2.0f,
            step = 0.05f,
            onValueChange = onSpeedChange
        )
        Spacer(Modifier.height(8.dp))
        // Two spacious rows of three so no speed pill is cramped.
        SPEED_OPTIONS.chunked(3).forEach { row ->
            Row(
                Modifier.graphicsLayer { clip = false },
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                row.forEach { option ->
                    SpeedPresetChip(
                        label = formatSpeed(option),
                        selected = abs(speed - option) < 0.01f,
                        onClick = { onSpeedChange(option) },
                        backdrop = backdrop,
                        quality = quality,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
        }

        if (pitchEnabled) {
            Spacer(Modifier.height(12.dp))
            // Linked mode mirrors the speed, so the pitch controls are inert and dimmed.
            Column(
                Modifier
                    .alpha(if (linkSpeedPitch) 0.32f else 1f)
                    .graphicsLayer { clip = false }
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Pitch",
                        style = MaterialTheme.typography.titleMedium,
                        color = Mist,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        formatSpeed(pitch),
                        style = MaterialTheme.typography.titleMedium,
                        color = Accent
                    )
                }
                Spacer(Modifier.height(6.dp))
                SlimSlider(
                    value = pitch,
                    range = 0.5f..1.5f,
                    step = 0.05f,
                    enabled = !linkSpeedPitch,
                    onValueChange = onPitchChange
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    Modifier.graphicsLayer { clip = false },
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    PITCH_PRESETS.forEach { (label, preset) ->
                        SpeedPresetChip(
                            label = label,
                            selected = abs(pitch - preset) < 0.01f,
                            onClick = { onPitchChange(preset) },
                            backdrop = backdrop,
                            quality = quality,
                            modifier = Modifier.weight(1f),
                            enabled = !linkSpeedPitch
                        )
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Link Speed & Pitch",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Mist,
                    modifier = Modifier.weight(1f)
                )
                LiquidGlassSwitch(
                    checked = linkSpeedPitch,
                    onCheckedChange = onLinkSpeedPitchChange
                )
            }
        }
    }
}

/** Speed/pitch preset chip with calm drag physics. */
@Composable
private fun SpeedPresetChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    backdrop: Backdrop,
    quality: GlassQuality,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    GlassPillButton(
        onClick = onClick,
        backdrop = backdrop,
        quality = quality,
        modifier = modifier,
        enabled = enabled,
        selected = selected,
        radius = 9.dp,
        contentPadding = PaddingValues(vertical = 6.dp)
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 13.5.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
            ),
            color = when {
                !enabled -> MistDim
                selected -> if (GlassTheme.isDark) Color(0xFF60A5FA) else Color(0xFF2563EB)
                else -> MistDim
            },
            maxLines = 1
        )
    }
}

/** Countdown label for the sleep timer, one-second resolution. */
@Composable
private fun sleepRemainingLabel(
    preset: SleepTimerPreset,
    deadline: Long,
    positionMs: State<Long>,
    durationMs: Long
): String {
    var now by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(preset, deadline) {
        while (true) {
            now = System.currentTimeMillis()
            delay(1000)
        }
    }
    val remaining = when (preset) {
        SleepTimerPreset.OFF -> 0L
        SleepTimerPreset.END_OF_TRACK -> (durationMs - positionMs.value).coerceAtLeast(0L)
        else -> (deadline - now).coerceAtLeast(0L)
    }
    val totalSeconds = remaining / 1000L
    return "%d:%02d".format(totalSeconds / 60, totalSeconds % 60)
}

/** Slim expanding scrubber shared by speed and pitch, snapping to [step]. */
@Composable
private fun SlimSlider(
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    step: Float,
    enabled: Boolean = true,
    onValueChange: (Float) -> Unit
) {
    val fraction = ((value - range.start) / (range.endInclusive - range.start)).coerceIn(0f, 1f)
    var dragging by remember { mutableStateOf(false) }
    val barHeight by animateDpAsState(
        targetValue = if (dragging) 13.dp else 6.dp,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 400f),
        label = "slimBarHeight"
    )
    val activeFill = if (GlassTheme.isDark) Color.White else Color.Black
    val trackColor = if (GlassTheme.isDark) {
        Color.White.copy(alpha = 0.22f)
    } else {
        Color.Black.copy(alpha = 0.14f)
    }

    Box(
        Modifier
            .fillMaxWidth()
            .height(34.dp)
            .pointerInput(range, step, enabled) {
                if (!enabled) return@pointerInput
                awaitEachGesture {
                    val down = awaitFirstDown(
                        requireUnconsumed = false,
                        pass = PointerEventPass.Initial
                    )
                    dragging = true
                    val width = size.width.toFloat().coerceAtLeast(1f)
                    fun update(x: Float) {
                        val f = (x / width).coerceIn(0f, 1f)
                        val raw = range.start + f * (range.endInclusive - range.start)
                        onValueChange(
                            ((raw / step).roundToInt() * step)
                                .coerceIn(range.start, range.endInclusive)
                        )
                    }
                    update(down.position.x)
                    var change = down
                    while (change.pressed) {
                        val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                        val next = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (next.pressed) {
                            next.consume()
                            update(next.position.x)
                        }
                        change = next
                    }
                    dragging = false
                }
            },
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(barHeight)
                .clip(CircleShape)
                .background(trackColor)
        )
        Box(
            Modifier
                .fillMaxWidth(fraction)
                .height(barHeight)
                .clip(CircleShape)
                .background(activeFill)
        )
    }
}

/**
 * Bass energy (0..1) from the live ExoPlayer audio session, or a gentle synthetic pulse
 * when the Visualizer is unavailable.
 */
@Composable
private fun rememberBeatEnergy(): State<Float> {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val energy = remember { mutableStateOf(0f) }

    DisposableEffect(Unit) {
        var visualizer: Visualizer? = null
        val sessionId = BeatAudioSession.audioSessionId
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED

        if (granted && sessionId > 0) {
            runCatching {
                val v = Visualizer(sessionId)
                v.captureSize = Visualizer.getCaptureSizeRange()[0]
                v.setDataCaptureListener(
                    object : Visualizer.OnDataCaptureListener {
                        override fun onWaveFormDataCapture(
                            visualizer: Visualizer?,
                            waveform: ByteArray?,
                            samplingRate: Int
                        ) = Unit

                        override fun onFftDataCapture(
                            visualizer: Visualizer?,
                            fft: ByteArray?,
                            samplingRate: Int
                        ) {
                            if (fft == null) return
                            // Lowest bins = bass. FFT magnitudes are signed bytes.
                            var sum = 0f
                            val bins = minOf(16, fft.size - 2)
                            var i = 2
                            while (i < bins) {
                                sum += hypot(fft[i].toFloat(), fft[i + 1].toFloat())
                                i += 2
                            }
                            energy.value = (sum / (bins / 4f) / 128f).coerceIn(0f, 1f)
                        }
                    },
                    Visualizer.getMaxCaptureRate() / 2,
                    false,
                    true
                )
                v.enabled = true
                visualizer = v
            }
        }

        // Fallback so the rim still breathes when the visualizer is unavailable.
        val fallback = scope.launch {
            var t = 0f
            while (true) {
                delay(50)
                if (visualizer == null) {
                    t += 0.06f
                    energy.value = 0.22f + 0.22f * kotlin.math.sin(t)
                }
            }
        }

        onDispose {
            fallback.cancel()
            runCatching { visualizer?.enabled = false }
            runCatching { visualizer?.release() }
            energy.value = 0f
        }
    }
    return energy
}

/**
 * Clean, subtle beat rim drawn strictly outside the cover: a crisp white specular edge
 * (1dp -> 2dp) plus a soft ambient halo, either pure glass or tinted by the album colour.
 */
private fun Modifier.beatRim(
    energy: State<Float>,
    mode: BeatRimMode,
    intensity: Float,
    cornerRadius: Dp,
    auraColor: Color
): Modifier = drawBehind {
    val e = (energy.value.coerceIn(0f, 1f) * intensity).coerceIn(0f, 2f)
    val radius = cornerRadius.toPx()
    val expand = (1f + 1.5f * e).dp.toPx()
    val base = if (mode == BeatRimMode.ALBUM_GLOW) auraColor else Color.White

    // Soft ambient halo just outside the card.
    drawRoundRect(
        color = base,
        topLeft = Offset(-expand * 2f, -expand * 2f),
        size = Size(size.width + expand * 4f, size.height + expand * 4f),
        cornerRadius = CornerRadius(radius + expand * 2f),
        alpha = (0.03f + 0.05f * e).coerceIn(0f, 0.12f),
        style = Stroke(width = expand)
    )
    // Crisp specular rim hugging the outer perimeter.
    drawRoundRect(
        color = base,
        topLeft = Offset(-expand, -expand),
        size = Size(size.width + expand * 2f, size.height + expand * 2f),
        cornerRadius = CornerRadius(radius + expand),
        alpha = (0.25f + 0.35f * e).coerceIn(0f, 0.6f),
        style = Stroke(width = (1f + 0.5f * e).dp.toPx())
    )
}


/**
 * Pins the video surface to the requested refresh rate so Media3 cannot step it down to
 * the 90Hz media cap. API 31+ supports the explicit "always change" strategy.
 */
private fun applyVideoSurfaceRefreshRate(view: PlayerView, refreshRate: Float) {
    if (refreshRate <= 0f || Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return
    val surfaceView = view.videoSurfaceView as? SurfaceView ?: return
    val surface = surfaceView.holder.surface ?: return
    runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            surface.setFrameRate(
                refreshRate,
                Surface.FRAME_RATE_COMPATIBILITY_DEFAULT,
                Surface.CHANGE_FRAME_RATE_ALWAYS
            )
        } else {
            surface.setFrameRate(refreshRate, Surface.FRAME_RATE_COMPATIBILITY_DEFAULT)
        }
    }
}

/** Dominant colour of the cover, used by the Album Aura rim (warm-white fallback). */
@Composable
private fun rememberAlbumAuraColor(artworkUri: Uri?): Color {
    val context = LocalContext.current
    val fallback = Color(0xFFFFE0B2)
    val color by produceState(fallback, artworkUri) {
        if (artworkUri == null) {
            value = fallback
            return@produceState
        }
        value = withContext(Dispatchers.IO) {
            runCatching {
                context.contentResolver.openInputStream(artworkUri)?.use { stream ->
                    val bitmap = BitmapFactory.decodeStream(stream)
                        ?: return@runCatching fallback
                    var r = 0L
                    var g = 0L
                    var b = 0L
                    var n = 0L
                    var x = 0
                    while (x < bitmap.width) {
                        var y = 0
                        while (y < bitmap.height) {
                            val px = bitmap.getPixel(x, y)
                            r += (px shr 16) and 0xFF
                            g += (px shr 8) and 0xFF
                            b += px and 0xFF
                            n++
                            y += 4
                        }
                        x += 4
                    }
                    if (n == 0L) {
                        fallback
                    } else {
                        Color((r / n).toInt(), (g / n).toInt(), (b / n).toInt())
                    }
                } ?: fallback
            }.getOrDefault(fallback)
        }
    }
    return color
}

