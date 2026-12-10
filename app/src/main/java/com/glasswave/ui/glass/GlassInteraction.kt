package com.glasswave.ui.glass

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * Live interaction state for one glass surface.
 *
 * Real liquid glass is not a static frosted rectangle: it squashes under a finger, smears
 * as it is dragged, and springs back on release. These values feed the refraction
 * transform in [liquidGlass]:
 *
 *  - [press] 0..1 finger-down progress (lens strength + specular highlight)
 *  - [scale] overall squash / stretch factor
 *  - [drag]  pointer travel since touch-down, in pixels
 */
@Stable
class GlassInteractionState internal constructor(
    private val scope: CoroutineScope
) {
    val press = Animatable(0f)
    val scale = Animatable(1f)
    val drag = Animatable(Offset.Zero, Offset.VectorConverter)

    val pressProgress: Float get() = press.value
    val scaleFactor: Float get() = scale.value
    val dragOffset: Offset get() = drag.value

    /** Distance pulled, 0..1, used to stretch the refraction along the drag vector. */
    val dragMagnitude: Float
        get() = (drag.value.getDistance() / 220f).coerceIn(0f, 1f)

    internal fun onDown() {
        scope.launch {
            launch { press.animateTo(1f, spring(0.62f, 900f)) }
            launch { scale.animateTo(1.045f, spring(0.55f, 700f)) }
        }
    }

    internal fun onMove(delta: Offset) {
        scope.launch { drag.snapTo(drag.value + delta) }
    }

    internal fun onUp() {
        scope.launch {
            launch { press.animateTo(0f, spring(Spring.DampingRatioNoBouncy, 700f)) }
            launch { scale.animateTo(1f, spring(0.6f, 500f)) }
            launch { drag.animateTo(Offset.Zero, spring(0.68f, 420f)) }
        }
    }
}

@Composable
fun rememberGlassInteraction(): GlassInteractionState {
    val scope = rememberCoroutineScope()
    return remember(scope) { GlassInteractionState(scope) }
}

/**
 * One gesture detector for a glass surface that understands both taps and drags.
 *
 * Keeping this in a single detector matters: tap and drag detectors registered as two
 * separate pointer inputs fight over the same stream, which made the old glass feel like
 * it "stuck" as soon as you moved a finger. Here a drag only takes over after the touch
 * slop is crossed, so a clean tap still fires [onClick].
 *
 * @param onClick fired for a tap that never turned into a drag
 * @param onDrag fired with each drag delta once the gesture is a drag
 * @param onDragEnd fired when a drag is released
 */
fun Modifier.glassGesture(
    state: GlassInteractionState,
    onClick: (() -> Unit)? = null,
    onDrag: ((Offset) -> Unit)? = null,
    onDragEnd: (() -> Unit)? = null
): Modifier = this.pointerInput(state, onClick, onDrag, onDragEnd) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        state.onDown()

        var dragging = false
        var travelled = Offset.Zero

        while (true) {
            val event = awaitPointerEvent()
            val change = event.changes.firstOrNull { it.id == down.id }

            if (change == null) {
                // Gesture was cancelled under us; let the glass settle.
                state.onUp()
                break
            }

            if (change.changedToUp()) {
                change.consume()
                if (dragging) onDragEnd?.invoke() else onClick?.invoke()
                state.onUp()
                break
            }

            val delta = change.positionChange()
            if (delta == Offset.Zero) continue

            if (!dragging) {
                travelled += delta
                if (travelled.getDistance() > viewConfiguration.touchSlop) dragging = true
            }

            if (dragging) {
                change.consume()
                state.onMove(delta)
                onDrag?.invoke(delta)
            }
        }
    }
}

/**
 * Press-only feedback for glass that should not move: tap, squash, spring back.
 *
 * Used by cards and buttons. Dragging is handled separately by [glassGesture], which is only
 * attached to things that genuinely follow the finger.
 */
fun Modifier.glassPress(
    state: GlassInteractionState,
    onClick: (() -> Unit)? = null
): Modifier = this.pointerInput(state, onClick) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        state.onDown()

        while (true) {
            val event = awaitPointerEvent()
            val change = event.changes.firstOrNull { it.id == down.id }
            if (change == null) {
                state.onUp()
                break
            }
            if (change.changedToUp()) {
                change.consume()
                onClick?.invoke()
                state.onUp()
                break
            }
        }
    }
}
