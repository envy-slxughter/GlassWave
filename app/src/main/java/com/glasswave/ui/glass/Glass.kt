package com.glasswave.ui.glass

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.glasswave.data.GlassQuality
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.InnerShadow
import com.kyant.backdrop.shadow.Shadow

/**
 * One place where the rendering budget is applied. FULL uses blur + refraction lens,
 * REDUCED keeps a soft blur without shader refraction, OFF falls back to a translucent
 * gradient (no backdrop sampling at all) for the oldest/lowest-end devices.
 */
@Composable
fun Modifier.liquidGlass(
    backdrop: Backdrop,
    quality: GlassQuality,
    shape: Shape = RoundedCornerShape(24.dp),
    radius: Dp = 24.dp
): Modifier {
    if (quality == GlassQuality.OFF) {
        return this
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = 0.10f), Color.White.copy(alpha = 0.04f))
                )
            )
            .background(Color(0xFF12141C).copy(alpha = 0.72f))
    }

    return drawBackdrop(
        backdrop = backdrop,
        shape = { shape },
        effects = {
            vibrancy()
            blur(radius.toPx())
            if (quality == GlassQuality.FULL) {
                lens(radius.toPx() / 2f, radius.toPx())
            }
        },
        highlight = { Highlight.Default },
        shadow = { Shadow(radius = 18.dp, color = Color.Black.copy(alpha = 0.35f)) },
        innerShadow = { InnerShadow(radius = 6.dp, alpha = 0.25f) }
    )
}

@Composable
fun GlassCard(
    backdrop: Backdrop,
    quality: GlassQuality,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(28.dp),
    contentPadding: Dp = 18.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier
            .then(
                if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
            )
            .liquidGlass(backdrop, quality, shape)
            .padding(contentPadding),
        content = content
    )
}

@Composable
fun LiquidButton(
    backdrop: Backdrop,
    quality: GlassQuality,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    size: Dp = 52.dp,
    shape: Shape = RoundedCornerShape(percent = 50),
    onClick: () -> Unit,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier
            .size(size)
            .liquidGlass(backdrop, quality, shape, radius = 10.dp)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(4.dp),
        contentAlignment = Alignment.Center,
        content = content
    )
}

@Composable
fun TransportPill(
    backdrop: Backdrop,
    quality: GlassQuality,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier
            .height(64.dp)
            .fillMaxWidth()
            .liquidGlass(backdrop, quality, RoundedCornerShape(percent = 50), radius = 14.dp)
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center,
        content = content
    )
}
