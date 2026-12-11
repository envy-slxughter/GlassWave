package com.glasswave.ui.glass

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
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
import com.kyant.backdrop.shadow.Shadow

/**
 * The optical stack for a Liquid Glass surface.
 *
 * Six layers, in the order a real pane of glass builds them:
 *
 *  1. **Frost** - a generous blur. A thin blur just looks like a dirty window.
 *  2. **Refraction** - the lens bends the content behind the rim, and on FULL quality
 *     splits colour at the edge (chromatic aberration), which is the detail that reads
 *     as "glass" rather than "translucent rectangle".
 *  3. **Deformation** - pressed or dragged panes scale and smear the sampled content.
 *  4. **Body tint** - a cool, very faint wash so the pane has substance.
 *  5. **Light** - a moving sheen plus a static top-left gleam, offset by the drag vector.
 *  6. **Edge** - an inner shadow for thickness and a rim stroke that is bright at the top
 *     and fades toward the bottom, because light comes from above.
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
    // Kept for call-site compatibility. Outlines/rims are intentionally not drawn any
    // more: the lens and Highlight.Default shape the edge on their own.
    @Suppress("UNUSED_PARAMETER") rim: Boolean = true
): Modifier {
    // Degraded path: no backdrop sampling at all. Still translucent, just cheap.
    if (quality == GlassQuality.OFF) {
        return this
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = 0.15f),
                        Color.White.copy(alpha = 0.06f)
                    )
                )
            )
            .background(Color(0xFF12141C).copy(alpha = 0.86f))
    }

    val press: Float = interaction?.pressProgress ?: 0f
    val drag: Offset = interaction?.dragOffset ?: Offset.Zero
    val dragMag: Float = interaction?.dragMagnitude ?: 0f
    val scale: Float = interaction?.scaleFactor ?: 1f

    // Low frost: the colour behind the pane stays legible instead of dissolving into grey.
    // The depth now comes from the strong lens below, not from a heavy blur.
    val blurRadius: Dp = blurDp ?: 4.dp

    // Strong refraction, fixed for every pane: bend a deep slice of the backdrop at the edge
    // and split it into colour, which is what actually reads as curved liquid glass.
    val refractionHeight = 24.dp
    val refractionAmount = 56.dp

    return this.drawBackdrop(
        backdrop = backdrop,
        shape = { shape },
        effects = {
            vibrancy()
            blur(blurRadius.toPx())
            lens(
                refractionHeight.toPx(),
                refractionAmount.toPx(),
                depthEffect = true,
                chromaticAberration = true
            )
        },
        layerBlock = {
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
            // Bright specular wash: stronger at the top, softer at the bottom. This is the
            // sheen on the face of a real pane - no dark grey/navy body fill, so the album
            // art keeps refracting vividly across the whole surface.
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.14f),
                        Color.White.copy(alpha = 0.04f)
                    )
                )
            )
        }
    )
}

/** Rounded, padded glass container with optional tap handling. */
@Composable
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
