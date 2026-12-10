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

    val blurRadius = if (full) frost else frost * 0.55f

    // Refraction: tall enough on the edge to look like a bevel, and it swells on press.
    val refractionHeight = radius * (0.85f + 0.35f * press + 0.2f * dragMag)
    val refractionAmount = radius * (1.3f + 0.5f * press + 0.4f * dragMag)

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
            } else {
                lens(refractionHeight.toPx() * 0.7f, refractionAmount.toPx() * 0.7f)
            }
        },
        layerBlock = {
            val stretch = 1f + 0.07f * dragMag + 0.02f * press
            val squash = 1f - 0.05f * dragMag - 0.01f * press
            scaleX = scale * stretch
            scaleY = scale * squash
            translationX = drag.x * 0.2f
            translationY = drag.y * 0.2f
        },
        // No Highlight rim: it stroked the whole outline, which is exactly the "outline
        // thing" that made the glass look drawn-on rather than lit.
        highlight = null,
        innerShadow = {
            InnerShadow(
                radius = 10.dp,
                offset = androidx.compose.ui.unit.DpOffset(0f.dp, 4.dp),
                color = Color.Black.copy(alpha = 0.30f),
                alpha = 0.9f
            )
        },
        shadow = {
            Shadow(
                radius = 20.dp + 8.dp * dragMag,
                offset = androidx.compose.ui.unit.DpOffset(0f.dp, 8.dp + 6.dp * dragMag),
                color = Color.Black.copy(alpha = 0.42f)
            )
        },
        onDrawSurface = {
            if (!reflective) return@drawBackdrop

            val outline = shape.createOutline(size, layoutDirection, this)

            // Body: barely-there neutral wash, cooler toward the bottom.
            drawOutline(
                outline = outline,
                brush = Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = 0.05f + 0.04f * press),
                        Color.White.copy(alpha = 0.012f),
                        Color(0xFF8FB6FF).copy(alpha = 0.045f)
                    )
                )
            )

            // Light landing on the upper lip: strongest at the very top, gone by ~22% of the
            // height, so the sides and bottom stay clean.
            drawOutline(
                outline = outline,
                brush = Brush.verticalGradient(
                    0f to Color.White.copy(alpha = (0.30f + 0.22f * press).coerceIn(0f, 1f)),
                    0.10f to Color.White.copy(alpha = 0.10f),
                    0.22f to Color.Transparent
                )
            )

            // Slow sheen that follows the finger, very light so it never looks like a stripe.
            val travel = (drag.x + drag.y * 0.45f).coerceIn(-size.width, size.width)
            drawOutline(
                outline = outline,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.055f + 0.04f * press),
                        Color.Transparent,
                        Color.White.copy(alpha = 0.02f)
                    ),
                    start = Offset(travel * 0.6f - size.width * 0.35f, 0f),
                    end = Offset(size.width * 1.15f + travel * 0.6f, size.height)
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
