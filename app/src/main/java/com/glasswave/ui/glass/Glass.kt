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
import androidx.compose.ui.graphics.drawOutline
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
 * Liquid glass.
 *
 * The recipe, and why each part exists:
 *
 *  1. **Frost** - a real blur, 24dp deep, independent of the pane's corner radius. This was
 *     the biggest flaw before: blur was tied to `radius`, so small panes got ~8dp of blur and
 *     just looked like tinted plastic.
 *  2. **Refraction** - the lens bends the backdrop at the edge, with chromatic splitting on
 *     FULL quality. This is what reads as thick glass rather than a translucent rectangle.
 *  3. **Deformation** - press/drag scale and smear the sampled content.
 *  4. **Body** - a neutral wash so the pane has substance.
 *  5. **Light** - a bright band hugging the very top edge, fading before the sides begin.
 *     Deliberately *not* a stroke around the whole shape: no outline, just light landing on
 *     the upper lip, which is how real glass looks indoors.
 *  6. **Depth** - inner shadow at the bottom plus a soft drop shadow underneath.
 */
@Composable
fun Modifier.liquidGlass(
    backdrop: Backdrop,
    quality: GlassQuality,
    shape: Shape = RoundedCornerShape(24.dp),
    radius: Dp = 24.dp,
    interaction: GlassInteractionState? = null,
    reflective: Boolean = true,
    frost: Dp = 24.dp
): Modifier {
    // Degraded path: no backdrop sampling at all. Still translucent, just cheap.
    if (quality == GlassQuality.OFF) {
        return this
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = 0.14f),
                        Color.White.copy(alpha = 0.055f)
                    )
                )
            )
            .background(Color(0xFF12141C).copy(alpha = 0.88f))
    }

    val press: Float = interaction?.pressProgress ?: 0f
    val drag: Offset = interaction?.dragOffset ?: Offset.Zero
    val dragMag: Float = interaction?.dragMagnitude ?: 0f
    val scale: Float = interaction?.scaleFactor ?: 1f
    val full = quality == GlassQuality.FULL

    // Almost no frost. The lens is what makes this read as glass; blur on top of it only
    // smears the structure the lens is bending, which is what made panes look like flat
    // tinted plastic. 2dp keeps the texture without erasing it.
    val blurRadius = if (full) 2.dp else 4.dp

    // High refraction: a tall, strongly displaced edge. The bevel is what sells thickness,
    // so it is fixed rather than derived from the corner radius - small panes get the same
    // bevel as large ones.
    val refractionHeight = 20.dp * (1f + 0.22f * press)
    val refractionAmount = 48.dp * (1f + 0.18f * press + 0.14f * dragMag)

    return this.drawBackdrop(
        backdrop = backdrop,
        shape = { shape },
        effects = {
            vibrancy()
            blur(blurRadius.toPx())
            if (full) {
                lens(
                    refractionHeight.toPx(),
                    refractionAmount.toPx(),
                    depthEffect = true,
                    chromaticAberration = true
                )
            }
        },
        layerBlock = {
            val stretch = 1f + 0.05f * dragMag + 0.02f * press
            val squash = 1f - 0.04f * dragMag - 0.01f * press
            scaleX = scale * stretch
            scaleY = scale * squash
            translationX = drag.x * 0.18f
            translationY = drag.y * 0.18f
        },
        // Subtle rim light only. A wide highlight reads as a drawn border.
        highlight = {
            if (!reflective) {
                null
            } else {
                // Restrained rim light: a hint of a lit edge, not a drawn outline.
                Highlight.Default.copy(
                    width = 0.8.dp,
                    blurRadius = 2.dp,
                    alpha = (0.30f + 0.20f * press).coerceIn(0f, 1f)
                )
            }
        },
        innerShadow = {
            InnerShadow(
                radius = 9.dp,
                offset = androidx.compose.ui.unit.DpOffset(0f.dp, 3.5.dp),
                color = Color.Black.copy(alpha = 0.26f),
                alpha = 0.85f
            )
        },
        shadow = {
            Shadow(
                radius = 18.dp + 6.dp * dragMag,
                offset = androidx.compose.ui.unit.DpOffset(0f.dp, 7.dp + 5.dp * dragMag),
                color = Color.Black.copy(alpha = 0.38f)
            )
        },
        onDrawSurface = {
            if (!reflective) return@drawBackdrop

            val outline = shape.createOutline(size, layoutDirection, this)

            // Light surface tint. One flat 6% white wash - no gradient bands, no stroke.
            // Anything heavier hides the refracted backdrop and the glass reads as plastic.
            drawOutline(
                outline = outline,
                brush = Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = 0.06f + 0.025f * press),
                        Color.White.copy(alpha = 0.06f)
                    )
                )
            )

            // Light landing on the top lip, gone by 18% height. Fill only - no stroke, no
            // outline around the shape.
            drawOutline(
                outline = outline,
                brush = Brush.verticalGradient(
                    0f to Color.White.copy(alpha = (0.16f + 0.12f * press).coerceIn(0f, 1f)),
                    0.10f to Color.White.copy(alpha = 0.05f),
                    0.18f to Color.Transparent
                )
            )
        }
    )
}

/**
 * Padded glass container. Presses squash it, taps fire [onClick].
 *
 * There is deliberately no drag handling here: dragging a settings card around looked like a
 * bug, and glass that follows the finger only makes sense for things that actually move.
 */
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
    val interaction = rememberGlassInteraction()
    Box(
        modifier
            .glassPress(interaction, onClick)
            .liquidGlass(backdrop, quality, shape, radius = 26.dp, interaction = interaction)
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
    onClick: () -> Unit,
    content: @Composable BoxScope.() -> Unit
) {
    val interaction = rememberGlassInteraction()
    Box(
        modifier
            .size(size)
            .glassPress(interaction, if (enabled) onClick else null)
            .liquidGlass(backdrop, quality, shape, radius = size / 3f, interaction = interaction)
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
    content: @Composable BoxScope.() -> Unit
) {
    val interaction = rememberGlassInteraction()
    Box(
        modifier
            .height(64.dp)
            .fillMaxWidth()
            .glassGesture(interaction)
            .liquidGlass(
                backdrop,
                quality,
                RoundedCornerShape(percent = 50),
                radius = 18.dp,
                interaction = interaction
            )
            .padding(contentPadding),
        contentAlignment = Alignment.Center,
        content = content
    )
}
