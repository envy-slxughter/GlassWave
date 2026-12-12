package com.glasswave.ui.glass

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.glasswave.data.GlassQuality
import com.glasswave.ui.theme.Accent
import com.kyant.backdrop.Backdrop

/**
 * Liquid-glass seek/EQ slider: a translucent track with an accent fill and a draggable
 * glass thumb that samples the backdrop underneath it.
 */
@Composable
fun LiquidSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    backdrop: Backdrop,
    quality: GlassQuality,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    blurDp: androidx.compose.ui.unit.Dp? = null,
    rim: Boolean = true
) {
    val fraction = value.coerceIn(0f, 1f)
    val currentOnChange by rememberUpdatedState(onValueChange)
    val thumb = 18.dp
    val density = LocalDensity.current

    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .height(40.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        val trackWidthPx = with(density) { maxWidth.toPx() }
        val thumbPx = with(density) { thumb.toPx() }

        fun update(x: Float) {
            if (!enabled) return
            val f = (x / trackWidthPx).coerceIn(0f, 1f)
            currentOnChange(f)
        }

        Box(
            Modifier
                .height(6.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(percent = 50))
                .background(Color.White.copy(alpha = 0.16f))
        ) {
            Box(
                Modifier
                    .fillMaxWidth(if (enabled) fraction else fraction * 0.6f)
                    .height(6.dp)
                    .clip(RoundedCornerShape(percent = 50))
                    .background(Brush.horizontalGradient(listOf(Accent.copy(alpha = 0.6f), Accent)))
            )
        }

        Box(
            Modifier
                .offset { androidx.compose.ui.unit.IntOffset(
                    x = ((trackWidthPx - thumbPx) * fraction).toInt().coerceAtLeast(0),
                    y = 0
                ) }
                .size(thumb)
                .liquidGlass(
                    backdrop,
                    quality,
                    RoundedCornerShape(percent = 50),
                    radius = 8.dp,
                    blurDp = blurDp,
                    rim = rim
                )
        )

        Box(
            Modifier
                .fillMaxWidth()
                .height(40.dp)
                .pointerInput(enabled, trackWidthPx) {
                    detectTapGestures { offset -> update(offset.x) }
                }
                .pointerInput(enabled, trackWidthPx) {
                    detectHorizontalDragGestures(
                        onDragStart = { offset -> update(offset.x) },
                        onHorizontalDrag = { change, _ -> update(change.position.x) }
                    )
                }
        )
    }
}
