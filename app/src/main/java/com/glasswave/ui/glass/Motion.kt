package com.glasswave.ui.glass

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import kotlin.math.min

/**
 * iOS-style press feedback: the row dips slightly and springs back on release.
 *
 * This runs entirely on the graphics layer, so pressing never triggers layout or
 * re-composition of the list — it stays smooth even mid-scroll.
 */
fun Modifier.pressScale(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 0.972f
): Modifier = composed {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale = animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = if (pressed) {
            // Quick, tight dip — iOS-ish snappy.
            spring(dampingRatio = 0.9f, stiffness = 1200f)
        } else {
            // Slightly bouncier release.
            spring(dampingRatio = 0.45f, stiffness = 520f)
        },
        label = "pressScale"
    )
    // Read inside the layer block: the dip redraws without re-composing the row.
    graphicsLayer {
        val s = scale.value
        scaleX = s
        scaleY = s
    }
}

/**
 * Staggered entrance for list items: each one fades up a beat after the one before it.
 *
 * [index] is the item position; the delay is capped so a 500-song library does not take
 * seconds to appear. The animation only runs once per item instance, so scrolling does not
 * replay it.
 */
fun Modifier.entrance(
    index: Int,
    enabled: Boolean = true,
    travel: Float = 26f
): Modifier = composed {
    if (!enabled) return@composed this
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = 300,
                delayMillis = min(index, 10) * 26
            )
        )
    }
    graphicsLayer {
        val value = progress.value
        alpha = value
        translationY = (1f - value) * travel
    }
}

