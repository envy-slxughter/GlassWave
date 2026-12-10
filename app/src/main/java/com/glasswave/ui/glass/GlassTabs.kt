package com.glasswave.ui.glass

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.glasswave.data.GlassQuality
import com.glasswave.ui.theme.Accent
import com.glasswave.ui.theme.Mist
import com.glasswave.ui.theme.MistDim
import com.kyant.backdrop.Backdrop
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Segmented glass tab bar.
 *
 * The selection pill is itself a glass pane: grab it (or anywhere on the bar) and drag it
 * sideways. It stretches while you drag, then springs to the nearest tab and switches to
 * it on release. A short tap just selects the tab under your finger.
 */
@Composable
fun GlassTabBar(
    tabs: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    backdrop: Backdrop,
    quality: GlassQuality,
    modifier: Modifier = Modifier
) {
    if (tabs.isEmpty()) return
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val interaction = rememberGlassInteraction()

    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .height(56.dp)
            .liquidGlass(
                backdrop,
                quality,
                RoundedCornerShape(percent = 50),
                radius = 18.dp
            )
    ) {
        val tabWidth = with(density) { maxWidth.toPx() / tabs.size }
        val inset = with(density) { 5.dp.toPx() }
        val pillWidth = tabWidth - inset * 2f
        val maxLeft = (tabs.size - 1) * tabWidth

        val safeSelected = selected.coerceIn(0, tabs.lastIndex)
        val pillX = remember(tabWidth) { Animatable(safeSelected * tabWidth) }

        // Selection changed from outside (a tap, or navigation): glide the pill over.
        LaunchedEffect(safeSelected, tabWidth) {
            pillX.animateTo(safeSelected * tabWidth, spring(0.78f, 340f))
        }

        // The whole bar is one gesture surface: drag the pill, or tap a tab.
        Box(
            Modifier
                .fillMaxSize()
                .pointerInput(tabs.size, tabWidth) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        interaction.onDown()

                        // Grab where the finger landed, unless it landed away from the pill,
                        // in which case the pill hops under the finger and follows it.
                        val onPill = down.position.x in pillX.value..(pillX.value + tabWidth)
                        val grabDx = if (onPill) down.position.x - pillX.value else pillWidth / 2f

                        var dragging = false
                        var travelX = 0f
                        var travelY = 0f

                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id }
                            if (change == null) {
                                interaction.onUp()
                                break
                            }

                            if (change.changedToUp()) {
                                change.consume()
                                if (dragging) {
                                    val snapped = ((pillX.value + pillWidth / 2f) / tabWidth)
                                        .roundToInt().coerceIn(0, tabs.lastIndex)
                                    interaction.onUp()
                                    scope.launch {
                                        pillX.animateTo(
                                            snapped * tabWidth,
                                            spring(0.74f, 300f)
                                        )
                                    }
                                    onSelect(snapped)
                                } else {
                                    val tapped = (change.position.x / tabWidth)
                                        .toInt().coerceIn(0, tabs.lastIndex)
                                    interaction.onUp()
                                    onSelect(tapped)
                                }
                                break
                            }

                            val delta = change.positionChange()
                            if (delta == Offset.Zero) continue

                            if (!dragging) {
                                travelX += delta.x
                                travelY += delta.y
                                // Only claim the gesture when it is clearly horizontal, so a
                                // vertical swipe that starts on the bar still scrolls the list.
                                if (abs(travelX) > viewConfiguration.touchSlop &&
                                    abs(travelX) > abs(travelY)
                                ) {
                                    dragging = true
                                } else {
                                    continue
                                }
                            }

                            val dx = delta.x

                            if (dragging) {
                                change.consume()
                                val next = (change.position.x - grabDx).coerceIn(0f, maxLeft)
                                scope.launch { pillX.snapTo(next) }
                                interaction.onMove(Offset(dx, 0f))
                            }
                        }
                    }
                }
        )

        // The draggable glass pill, under the labels. Aligned to the centre of the bar so
        // the labels and the pill share a baseline instead of the pill sitting high.
        Box(
            Modifier
                .align(Alignment.CenterStart)
                .offset { IntOffset((pillX.value + inset).roundToInt(), 0) }
                .width(with(density) { pillWidth.toDp() })
                .height(46.dp)
                .liquidGlass(
                    backdrop,
                    quality,
                    RoundedCornerShape(percent = 50),
                    radius = 15.dp,
                    interaction = interaction
                )
        ) {
            // A dark base plus a light accent wash. Without the base the frosted pill went
            // almost white, which was why the active tab's label disappeared into it.
            Box(
                Modifier
                    .matchParentSize()
                    .clip(RoundedCornerShape(percent = 50))
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color(0xFF10131C).copy(alpha = 0.55f),
                                Color(0xFF0A0C12).copy(alpha = 0.42f)
                            )
                        )
                    )
            )
            Box(
                Modifier
                    .matchParentSize()
                    .clip(RoundedCornerShape(percent = 50))
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Accent.copy(alpha = 0.30f),
                                Accent.copy(alpha = 0.10f)
                            )
                        )
                    )
            )
        }

        Row(Modifier.fillMaxSize()) {
            tabs.forEachIndexed { index, label ->
                val isActive = index == safeSelected
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 13.sp,
                            letterSpacing = 0.2.sp
                        ),
                        fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (isActive) Color.White else MistDim,
                        maxLines = 1,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

/**
 * A draggable glass loupe.
 *
 * Drop it over artwork and whatever sits behind the pane is genuinely refracted and
 * chromatic-split as you move it. It is constrained to [bounds] (pixels) and springs back
 * to [home] when released, so it always returns to its resting spot.
 */
@Composable
fun GlassLoupe(
    backdrop: Backdrop,
    quality: GlassQuality,
    modifier: Modifier = Modifier,
    size: Dp = 120.dp,
    home: Offset = Offset.Zero,
    bounds: Size = Size.Unspecified,
    content: @Composable BoxScope.() -> Unit = {}
) {
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val interaction = rememberGlassInteraction()
    val sizePx = with(density) { size.toPx() }
    val position = remember { Animatable(home, Offset.VectorConverter) }

    Box(
        modifier
            .offset { IntOffset(position.value.x.roundToInt(), position.value.y.roundToInt()) }
            .size(size)
            .pointerInput(bounds, sizePx, home) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    interaction.onDown()

                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id }
                        if (change == null) {
                            interaction.onUp()
                            scope.launch { position.animateTo(home, spring(0.72f, 360f)) }
                            break
                        }

                        if (change.changedToUp()) {
                            change.consume()
                            interaction.onUp()
                            scope.launch { position.animateTo(home, spring(0.72f, 360f)) }
                            break
                        }

                        val delta = change.positionChange()
                        if (delta == Offset.Zero) continue
                        change.consume()
                        interaction.onMove(delta)

                        val next = position.value + delta
                        val clamped = if (bounds.isSpecified) {
                            Offset(
                                next.x.coerceIn(0f, (bounds.width - sizePx).coerceAtLeast(0f)),
                                next.y.coerceIn(0f, (bounds.height - sizePx).coerceAtLeast(0f))
                            )
                        } else {
                            next
                        }
                        scope.launch { position.snapTo(clamped) }
                    }
                }
            }
            .liquidGlass(
                backdrop,
                quality,
                RoundedCornerShape(percent = 50),
                radius = size / 5f,
                interaction = interaction
            ),
        contentAlignment = Alignment.Center,
        content = content
    )
}

/** Stacked glass panel with a title and one line of supporting text. */
@Composable
fun GlassPanelHeader(
    title: String,
    subtitle: String,
    backdrop: Backdrop,
    quality: GlassQuality,
    modifier: Modifier = Modifier
) {
    Column(
        modifier
            .fillMaxWidth()
            .liquidGlass(backdrop, quality, RoundedCornerShape(26.dp), radius = 20.dp)
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = Mist)
        Spacer(Modifier.height(3.dp))
        Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MistDim)
    }
}
