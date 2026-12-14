package com.glasswave.ui.glass

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.glasswave.data.AnimationSpeed
import com.glasswave.data.GlassQuality
import com.glasswave.ui.theme.GlassTheme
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
import com.kyant.backdrop.shadow.Shadow
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

/**
 * The active rendering preset for the whole composition.
 *
 * Surfaces that do not receive an explicit [GlassQuality] parameter read this, so toggling
 * the preset in Settings or the welcome screen updates every pane at once.
 */
val LocalGlassQuality = staticCompositionLocalOf { GlassQuality.HIGH }

/** Live glass physics, provided by MainActivity from the Experimental Lab tuner. */
data class GlassPhysics(
    val refractionHeight: Float = 12f,
    val chromaticAberration: Float = 1f,
    val springDampingRatio: Float = 0.72f,
    val dragResistance: Float = 0.45f,
    val pressScale: Float = 0.94f
)

val LocalGlassPhysics = staticCompositionLocalOf { GlassPhysics() }

/**
 * Global motion feel. RELAXED swaps the snappy springs for a silkier, longer settle
 * (ColorOS-style deceleration) without touching any layout.
 */
val LocalAnimationSpeed = compositionLocalOf { AnimationSpeed.FAST }

/**
 * The optical stack for a Liquid Glass surface, in three tiers:
 *
 *  - **LOW** - no backdrop sampling at all. A clean 10% white frost with a specular top
 *    edge: cheap enough for old GPUs, still unmistakably glass.
 *  - **MID** - vibrancy, a 2dp blur and a shallow, non-chromatic lens. Balanced.
 *  - **HIGH** - the full iOS 26 lens: vibrancy, 3dp blur, deep refraction with depth and
 *    chromatic split, plus the jelly press-stretch transform driven by [GlassInteractionState].
 */
@Composable
fun Modifier.liquidGlass(
    backdrop: Backdrop,
    quality: GlassQuality,
    shape: Shape = RoundedCornerShape(24.dp),
    radius: Dp = 24.dp,
    interaction: GlassInteractionState? = null,
    reflective: Boolean = true,
    // Override the frost amount. Controls over album art use a very low blur so the
    // artwork stays legible instead of dissolving into a grey smear.
    blurDp: Dp? = null,
    // Per-surface lens overrides (the mini-player uses a slightly shallower lens than the
    // transport pill) and an optional flat surface tint.
    lensHeight: Dp? = null,
    lensAmount: Dp? = null,
    surfaceTint: Color? = null,
    // Kept for call-site compatibility. Outlines/rims are intentionally not drawn any
    // more: the lens and Highlight.Default shape the edge on their own.
    @Suppress("UNUSED_PARAMETER") rim: Boolean = true
): Modifier {
    // AGSL (and therefore lens()) needs Android 13. On older releases the glass falls back
    // to frost + blur only: HIGH becomes LOW and MID drops the lens but keeps its blur.
    val supportsLiquidLens = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
    val effectiveQuality = if (!supportsLiquidLens && quality == GlassQuality.HIGH) {
        GlassQuality.LOW
    } else {
        quality
    }

    // LOW: skip the shader entirely. On this tier the frosted surface must be opaque
    // enough that foreground text never bleeds through (mini-player over a song list,
    // EQ sheet over the player), so it gets a solid-ish fill and one specular border.
    if (effectiveQuality == GlassQuality.LOW) {
        val dark = GlassTheme.isDark
        return this
            .clip(shape)
            .background(
                if (dark) {
                    Color(0xFF1C1C1E).copy(alpha = 0.88f)
                } else {
                    Color(0xFFFFFFFF).copy(alpha = 0.90f)
                }
            )
            .border(
                width = 1.dp,
                color = if (dark) {
                    Color.White.copy(alpha = 0.14f)
                } else {
                    Color.Black.copy(alpha = 0.10f)
                },
                shape = shape
            )
    }

    val press: Float = interaction?.pressProgress ?: 0f
    val drag: Offset = interaction?.dragOffset ?: Offset.Zero
    val dragMag: Float = interaction?.dragMagnitude ?: 0f
    val scale: Float = interaction?.scaleFactor ?: 1f

    val physics = LocalGlassPhysics.current
    val high = effectiveQuality == GlassQuality.HIGH

    // HIGH gets the full-depth lens; MID a shallower one without depth or chromatic split.
    val blurRadius: Dp = blurDp ?: if (high) 3.dp else 2.dp
    // On light backgrounds a strong lens smears a dark rim around the pill, so refraction
    // is deliberately softer there and the chromatic split is dropped.
    val refractionHeight: Dp = lensHeight ?: if (GlassTheme.isDark) {
        physics.refractionHeight.dp
    } else {
        10.dp
    }
    val refractionAmount: Dp = lensAmount ?: if (GlassTheme.isDark) {
        if (high) 56.dp else 32.dp
    } else {
        22.dp
    }

    return this.drawBackdrop(
        backdrop = backdrop,
        shape = { shape },
        effects = {
            vibrancy()
            blur(blurRadius.toPx())
            // Never call the AGSL lens below Android 13.
            if (supportsLiquidLens) {
                lens(
                    refractionHeight.toPx(),
                    refractionAmount.toPx(),
                    depthEffect = high,
                    chromaticAberration = high &&
                        GlassTheme.isDark &&
                        physics.chromaticAberration > 0.05f
                )
            }
        },
        layerBlock = {
            // Jelly physics: the pane stretches along the drag and squashes while pressed,
            // then springs back when the finger lifts.
            val stretch = 1f + 0.07f * dragMag + 0.025f * press
            val squash = 1f - 0.05f * dragMag - 0.012f * press
            scaleX = scale * stretch
            scaleY = scale * squash
            translationX = drag.x * 0.2f
            translationY = drag.y * 0.2f
        },
        highlight = {
            Highlight.Default
        },
        shadow = {
            // Sits under the pane and grows while it is lifted by a finger.
            Shadow(
                radius = 22.dp + 8.dp * dragMag,
                offset = androidx.compose.ui.unit.DpOffset(0f.dp, 9.dp + 6.dp * dragMag),
                color = Color.Black.copy(alpha = 0.45f)
            )
        },
        onDrawSurface = {
            if (surfaceTint != null) {
                drawRect(surfaceTint)
            } else {
                // Bright specular wash: stronger at the top, softer at the bottom. In light
                // mode it is a milky white sheen instead.
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(GlassTheme.washTop, GlassTheme.washBottom)
                    )
                )
            }
            if (!GlassTheme.isDark) {
                // Crisp white edge instead of a dark rim on light backgrounds.
                drawOutline(
                    outline = shape.createOutline(size, layoutDirection, this),
                    color = Color.White.copy(alpha = 0.75f),
                    style = Stroke(width = 1.dp.toPx())
                )
            }
        }
    )
}

/**
 * Tactile press + free rubber-band drag physics for glass buttons.
 *
 * One gesture detector handles tap and drag (no stacked clickable), capturing and consuming
 * pointers in the Initial pass so a parent sheet's swipe-to-dismiss can never hijack a
 * button drag. The button follows the finger anywhere on screen while held, then springs
 * back to rest. Layout bounds never move: the transform lives in a draw-phase graphicsLayer
 * that is applied *before* liquidGlass, so the whole lens, rim and icon travel together.
 */
@Composable
fun Modifier.liquidGlassInteractive(
    onClick: () -> Unit,
    enabled: Boolean = true
): Modifier {
    val scope = rememberCoroutineScope()
    val currentOnClick by rememberUpdatedState(onClick)
    val currentEnabled by rememberUpdatedState(enabled)
    // Live tuner values from the Experimental Lab.
    val physics = LocalGlassPhysics.current
    val springDamping = physics.springDampingRatio
    val dragResistance = physics.dragResistance
    // RELAXED: lower stiffness with high damping so controls glide and cushion softly.
    val relaxed = LocalAnimationSpeed.current == AnimationSpeed.RELAXED
    val pressSpring = if (relaxed) spring<Float>(0.90f, 210f) else spring<Float>(0.55f, 360f)
    val popSpring = if (relaxed) spring<Float>(0.92f, 200f) else spring<Float>(0.52f, 340f)
    val settleSpring = if (relaxed) {
        spring<Offset>(0.88f, 230f)
    } else {
        spring<Offset>(dampingRatio = springDamping, stiffness = 380f)
    }
    val scale = remember { Animatable(1f) }
    val dragOffset = remember { Animatable(Offset.Zero, Offset.VectorConverter) }
    var isDragging by remember { mutableStateOf(false) }

    return this
        .zIndex(if (isDragging) 30f else 0f)
        .graphicsLayer {
            translationX = dragOffset.value.x
            translationY = dragOffset.value.y
            scaleX = scale.value
            scaleY = scale.value
        }
        .pointerInput(Unit) {
            awaitEachGesture {
                val down = awaitFirstDown(
                    requireUnconsumed = false,
                    pass = PointerEventPass.Initial
                )
                if (!currentEnabled) return@awaitEachGesture
                scope.launch { scale.animateTo(physics.pressScale, pressSpring) }

                var total = Offset.Zero
                var dragging = false
                var canceled = false
                var change = down
                while (change.pressed) {
                    val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                    val next = event.changes.firstOrNull { it.id == down.id }
                    if (next == null) {
                        canceled = true
                        break
                    }
                    val delta = next.positionChange()
                    if (delta != Offset.Zero) {
                        total += delta
                        // Drag mode only after the touch slop: wide pills still tap cleanly.
                        if (!dragging && total.getDistance() > viewConfiguration.touchSlop) {
                            dragging = true
                            isDragging = true
                        }
                        if (dragging) {
                            // Claim the touch so the sheet behind cannot scroll or dismiss.
                            next.consume()
                            scope.launch { dragOffset.snapTo(total * dragResistance) }
                        }
                    }
                    change = next
                }

                isDragging = false
                val tapped = !canceled && !dragging
                scope.launch {
                    launch {
                        scale.animateTo(1.06f, popSpring)
                        scale.animateTo(1f, popSpring)
                    }
                    launch {
                        dragOffset.animateTo(Offset.Zero, settleSpring)
                    }
                }
                if (tapped) currentOnClick()
            }
        }
}

/**
 * Circular glass icon button using the exact Home Screen physics: one shared
 * [GlassInteractionState] drives both the gesture and the glass shader, so the whole
 * button squashes, stretches and springs back together.
 */
@Composable
fun GlassCircleButton(
    onClick: () -> Unit,
    backdrop: Backdrop,
    quality: GlassQuality,
    modifier: Modifier = Modifier,
    size: Dp = 46.dp,
    enabled: Boolean = true,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier
            .size(size)
            .liquidGlassInteractive(onClick = onClick, enabled = enabled)
            .liquidGlass(
                backdrop = backdrop,
                quality = quality,
                shape = RoundedCornerShape(percent = 50),
                radius = size / 3.2f
            ),
        contentAlignment = Alignment.Center,
        content = content
    )
}

/**
 * Capsule glass pill using the same shared-interaction physics as [GlassCircleButton].
 * Width is content-driven so labels never slide or clip inside a stationary pill.
 */
@Composable
fun GlassPillButton(
    onClick: () -> Unit,
    backdrop: Backdrop,
    quality: GlassQuality,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    selected: Boolean = false,
    shape: Shape = RoundedCornerShape(percent = 50),
    radius: Dp = 12.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
    content: @Composable BoxScope.() -> Unit
) {
    val dark = GlassTheme.isDark
    Box(
        modifier
            .defaultMinSize(minHeight = 40.dp)
            .liquidGlassInteractive(onClick = onClick, enabled = enabled)
            .liquidGlass(
                backdrop = backdrop,
                quality = quality,
                shape = shape,
                radius = radius
            )
            // Selected tint covers the whole capsule uniformly - no inner blotch.
            .then(
                if (selected) {
                    Modifier.background(
                        if (dark) {
                            Color.White.copy(alpha = 0.22f)
                        } else {
                            Color.Black.copy(alpha = 0.14f)
                        },
                        shape
                    )
                } else {
                    Modifier
                }
            )
            .padding(contentPadding),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

/** Rounded, padded glass container with optional tap handling. */@Composable
fun GlassCard(
    backdrop: Backdrop,
    quality: GlassQuality,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(28.dp),
    contentPadding: Dp = 18.dp,
    interactive: Boolean = true,
    blurDp: Dp? = null,
    rim: Boolean = true,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val interaction = rememberGlassInteraction()
    val gesture = if (interactive) Modifier.glassGesture(interaction, onClick) else Modifier
    Box(
        modifier
            .then(gesture)
            .liquidGlass(
                backdrop,
                quality,
                shape,
                radius = 26.dp,
                interaction = if (interactive) interaction else null,
                blurDp = blurDp,
                rim = rim
            )
            .padding(contentPadding),
        content = content
    )
}

/** Circular glass button that visibly squashes when held. */
@Composable
fun LiquidButton(
    backdrop: Backdrop,
    quality: GlassQuality,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    size: Dp = 52.dp,
    shape: Shape = RoundedCornerShape(percent = 50),
    blurDp: Dp? = null,
    rim: Boolean = true,
    onClick: () -> Unit,
    content: @Composable BoxScope.() -> Unit
) {
    val interaction = rememberGlassInteraction()
    Box(
        modifier
            .size(size)
            .glassGesture(interaction, if (enabled) onClick else null)
            .liquidGlass(
                backdrop,
                quality,
                shape,
                radius = size / 3.2f,
                interaction = interaction,
                blurDp = blurDp,
                rim = rim
            )
            .padding(4.dp),
        contentAlignment = Alignment.Center,
        content = content
    )
}

/** Wide transport bar. Dragging it stretches the glass and what shows through it. */
@Composable
fun TransportPill(
    backdrop: Backdrop,
    quality: GlassQuality,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(horizontal = 8.dp),
    height: Dp = 64.dp,
    blurDp: Dp? = null,
    rim: Boolean = true,
    content: @Composable BoxScope.() -> Unit
) {
    val interaction = rememberGlassInteraction()
    Box(
        modifier
            .height(height)
            .fillMaxWidth()
            .glassGesture(interaction)
            .liquidGlass(
                backdrop,
                quality,
                RoundedCornerShape(percent = 50),
                radius = 18.dp,
                interaction = interaction,
                blurDp = blurDp,
                rim = rim
            )
            .padding(contentPadding),
        contentAlignment = Alignment.Center,
        content = content
    )
}

/**
 * Dual-layer sliding magnifier tab bar.
 *
 * The outer pill is frosted glass over the content layer. The labels are recorded into
 * their own [LayerBackdrop]; the sliding droplet samples both layers combined with **no
 * blur**, so the text under it stays sharp and is magnified by the lens instead of being
 * smeared. The droplet is wider than one slot and protrudes above/below the track like a
 * water bead. Drag it or tap a tab: it tracks the finger, puffs while touched, and springs
 * to the nearest tab on release.
 */
@Composable
fun LiquidGlassTabBar(
    tabs: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    backdrop: Backdrop,
    quality: GlassQuality,
    compact: Boolean = false,
    modifier: Modifier = Modifier,
    height: Dp = 48.dp,
    dropletRestHeight: Dp = 42.dp,
    dropletActiveHeight: Dp = 56.dp
) {
    if (tabs.isEmpty()) return
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val tabsBackdrop = rememberLayerBackdrop()
    // Labels + the content behind them, sampled together by the droplet.
    val magnifiedBackdrop = rememberCombinedBackdrop(backdrop, tabsBackdrop)
    val safeSelected = selected.coerceIn(0, tabs.lastIndex)
    val supportsLiquidLens = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .height(height)
            // The droplet is taller than the track, so nothing here may clip it.
            .graphicsLayer { clip = false }
    ) {
        val barWidthPx = with(density) { maxWidth.toPx() }
        val tabWidthPx = barWidthPx / tabs.size
        val maxLeftPx = tabWidthPx * tabs.lastIndex

        val lensX = remember { Animatable(safeSelected * tabWidthPx) }
        var pressed by remember { mutableStateOf(false) }
        var dragging by remember { mutableStateOf(false) }
        val dropletActive = pressed || dragging

        // Rest width is one slot minus a small gutter so labels never bleed into their
        // neighbours; it only grows slightly while touched.
        val dropletWidthPx by animateFloatAsState(
            targetValue = if (dropletActive) {
                tabWidthPx * 1.06f
            } else {
                tabWidthPx - with(density) { 6.dp.toPx() }
            },
            animationSpec = spring(dampingRatio = 0.62f, stiffness = 340f),
            label = "dropletWidth"
        )
        val dropletWidth = with(density) { dropletWidthPx.toDp() }
        // 42dp inside the 48dp track, bulging to 56dp (4dp above and below) while touched.
        val dropletHeight by animateDpAsState(
            targetValue = if (dropletActive) dropletActiveHeight else dropletRestHeight,
            animationSpec = spring(dampingRatio = 0.62f, stiffness = 340f),
            label = "dropletHeight"
        )

        LaunchedEffect(safeSelected, tabWidthPx) {
            if (!dragging) {
                lensX.animateTo(safeSelected * tabWidthPx, spring(0.65f, 350f))
            }
        }

        // Outer frosted pill.
        Box(
            Modifier
                .matchParentSize()
                .drawBackdrop(
                    backdrop = backdrop,
                    shape = { CircleShape },
                    effects = {
                        vibrancy()
                        blur(16.dp.toPx())
                        if (supportsLiquidLens) lens(10.dp.toPx(), 20.dp.toPx())
                    },
                    highlight = { Highlight.Default },
                    onDrawSurface = {
                        drawRect(
                            if (GlassTheme.isDark) {
                                Color.White.copy(alpha = 0.08f)
                            } else {
                                Color.White.copy(alpha = 0.55f)
                            }
                        )
                    }
                )
        )

        // Tab labels live ONLY here, inside their own recorded layer: the droplet below
        // samples this layer with no duplicate Row drawn on top, so the lens magnifies a
        // single set of labels instead of ghosting two copies.
        Box(
            Modifier
                .matchParentSize()
                .layerBackdrop(tabsBackdrop)
        ) {
            Row(Modifier.fillMaxSize()) {
                tabs.forEachIndexed { index, label ->
                    // Highlight follows the pill smoothly: proximity is 1 when the lens is
                    // centred on this tab and 0 a full tab away.
                    val proximity = (
                        1f - abs(lensX.value - index * tabWidthPx) / tabWidthPx
                    ).coerceIn(0f, 1f)
                    Box(
                        Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            label,
                            style = if (compact) {
                                MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.sp)
                            } else {
                                MaterialTheme.typography.labelSmall
                            },
                            color = if (!GlassTheme.isDark && proximity > 0.9f) {
                                Color(0xFF111115)
                            } else {
                                lerp(MistDim, Mist, proximity)
                            },
                            fontWeight = if (proximity > 0.5f) {
                                FontWeight.SemiBold
                            } else {
                                FontWeight.Medium
                            },
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // Sliding magnifying droplet: no blur, strong lens, wider and taller than the track.
        Box(
            Modifier
                .align(Alignment.CenterStart)
                .offset {
                    IntOffset(
                        (lensX.value + tabWidthPx / 2f - dropletWidthPx / 2f)
                            .coerceIn(0f, barWidthPx - dropletWidthPx)
                            .roundToInt(),
                        0
                    )
                }
                .width(dropletWidth)
                .height(dropletHeight)
                .graphicsLayer {
                    clip = false
                }
                .drawBackdrop(
                    backdrop = magnifiedBackdrop,
                    shape = { CircleShape },
                    effects = {
                        if (supportsLiquidLens) {
                            when (quality) {
                                GlassQuality.HIGH -> lens(
                                    refractionHeight = 12.dp.toPx(),
                                    refractionAmount = 26.dp.toPx(),
                                    depthEffect = true,
                                    chromaticAberration = true
                                )
                                GlassQuality.MID -> lens(
                                    refractionHeight = 8.dp.toPx(),
                                    refractionAmount = 16.dp.toPx(),
                                    depthEffect = false,
                                    chromaticAberration = false
                                )
                                GlassQuality.LOW -> Unit
                            }
                        }
                    },
                    highlight = { Highlight.Default },
                    onDrawSurface = {
                        drawRect(
                            if (GlassTheme.isDark) {
                                Color.White.copy(alpha = 0.14f)
                            } else {
                                Color.White.copy(alpha = 0.65f)
                            }
                        )
                    }
                )
        )

        // One gesture surface: tap a tab, or drag the droplet across the labels.
        Box(
            Modifier
                .matchParentSize()
                .pointerInput(tabs.size, tabWidthPx) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        pressed = true
                        var dragStarted = false
                        var travelX = 0f
                        var travelY = 0f
                        val grabDx = down.position.x - lensX.value

                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id }
                            if (change == null) {
                                pressed = false
                                dragging = false
                                break
                            }
                            if (change.changedToUp()) {
                                change.consume()
                                pressed = false
                                dragging = false
                                val target = if (dragStarted) {
                                    (lensX.value / tabWidthPx).roundToInt()
                                        .coerceIn(0, tabs.lastIndex)
                                } else {
                                    (change.position.x / tabWidthPx).toInt()
                                        .coerceIn(0, tabs.lastIndex)
                                }
                                onSelect(target)
                                scope.launch {
                                    lensX.animateTo(
                                        target * tabWidthPx,
                                        spring(dampingRatio = 0.65f, stiffness = 350f)
                                    )
                                }
                                break
                            }

                            val delta = change.positionChange()
                            if (delta == Offset.Zero) continue

                            if (!dragStarted) {
                                travelX += delta.x
                                travelY += delta.y
                                // Claim only a clearly horizontal gesture so a vertical
                                // scroll that starts on the bar still reaches the list.
                                if (abs(travelX) > viewConfiguration.touchSlop &&
                                    abs(travelX) > abs(travelY)
                                ) {
                                    dragStarted = true
                                    dragging = true
                                } else {
                                    continue
                                }
                            }

                            change.consume()
                            val next = (change.position.x - grabDx).coerceIn(0f, maxLeftPx)
                            scope.launch { lensX.snapTo(next) }
                        }
                    }
                }
        )
    }
}

/**
 * Liquid-glass switch.
 *
 * The track is recorded into its own [LayerBackdrop]; the oversized thumb samples that
 * layer with a lens, so the green track edge genuinely bends through the clear droplet
 * when ON, and it reads as a crisp white glass pill when OFF. LOW (or pre-API 33) falls
 * back to a plain white capsule with a soft shadow.
 */
@Composable
fun LiquidGlassSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val quality = LocalGlassQuality.current
    val scope = rememberCoroutineScope()
    val trackBackdrop = rememberLayerBackdrop()
    val trackWidth = 54.dp
    val trackHeight = 30.dp
    val thumbWidth = 36.dp
    val thumbHeight = 24.dp
    val inset = 3.dp

    val thumbOffset = remember { Animatable(if (checked) 1f else 0f) }
    var pressed by remember { mutableStateOf(false) }
    val thumbScale by animateFloatAsState(
        targetValue = if (pressed) 1.1f else 1f,
        animationSpec = spring(dampingRatio = 0.5f, stiffness = 700f),
        label = "switchThumbScale"
    )
    val trackColor by animateColorAsState(
        targetValue = if (checked) {
            Color(0xFF34C759)
        } else if (GlassTheme.isDark) {
            Color.White.copy(alpha = 0.18f)
        } else {
            Color.Black.copy(alpha = 0.12f)
        },
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 500f),
        label = "switchTrackColor"
    )
    val supportsLiquidLens = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

    LaunchedEffect(checked) {
        thumbOffset.animateTo(
            if (checked) 1f else 0f,
            spring(dampingRatio = 0.65f, stiffness = 350f)
        )
    }

    Box(
        modifier
            .size(trackWidth, trackHeight)
            .pointerInput(checked, trackWidth, thumbWidth) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    pressed = true
                    var dragged = false
                    var travel = 0f
                    val trackPx = trackWidth.toPx()
                    val thumbPx = thumbWidth.toPx()

                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id }
                        if (change == null) {
                            pressed = false
                            break
                        }
                        if (change.changedToUp()) {
                            change.consume()
                            pressed = false
                            val target = if (dragged) thumbOffset.value > 0.5f else !checked
                            onCheckedChange(target)
                            scope.launch {
                                thumbOffset.animateTo(
                                    if (target) 1f else 0f,
                                    spring(dampingRatio = 0.65f, stiffness = 350f)
                                )
                            }
                            break
                        }
                        val delta = change.positionChange()
                        if (!dragged) {
                            travel += delta.x
                            if (abs(travel) > viewConfiguration.touchSlop) {
                                dragged = true
                            } else {
                                continue
                            }
                        }
                        change.consume()
                        val fraction = (
                            (change.position.x - thumbPx / 2f) / (trackPx - thumbPx)
                        ).coerceIn(0f, 1f)
                        scope.launch { thumbOffset.snapTo(fraction) }
                    }
                }
            }
    ) {
        // The track is the only thing recorded in this layer, so the thumb's lens sees
        // the coloured capsule (and its edge) and nothing else.
        Box(
            Modifier
                .matchParentSize()
                .layerBackdrop(trackBackdrop)
                .clip(CircleShape)
                .background(trackColor)
        )

        val thumb = Modifier
            .align(Alignment.CenterStart)
            .offset {
                IntOffset(
                    (inset + (trackWidth - thumbWidth - inset * 2) * thumbOffset.value)
                        .roundToPx(),
                    0
                )
            }
            .size(thumbWidth, thumbHeight)
            .graphicsLayer {
                scaleX = thumbScale
                scaleY = thumbScale
            }

        if (!supportsLiquidLens || quality == GlassQuality.LOW) {
            // Crisp white capsule with a soft shadow.
            Box(
                thumb
                    .shadow(4.dp, CircleShape)
                    .background(Color.White, CircleShape)
            )
        } else {
            Box(
                thumb.drawBackdrop(
                    backdrop = trackBackdrop,
                    shape = { CircleShape },
                    effects = {
                        lens(
                            refractionHeight = 8.dp.toPx(),
                            refractionAmount = 20.dp.toPx(),
                            depthEffect = true,
                            chromaticAberration = quality == GlassQuality.HIGH
                        )
                    },
                    highlight = { Highlight.Default },
                    shadow = {
                        Shadow(radius = 4.dp, color = Color.Black.copy(alpha = 0.22f))
                    },
                    onDrawSurface = {
                        drawRect(Color.White.copy(alpha = if (checked) 0.16f else 0.78f))
                    }
                )
            )
        }
    }
}
