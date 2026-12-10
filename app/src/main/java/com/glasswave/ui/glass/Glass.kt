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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.glasswave.data.GlassQuality
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.highlight.HighlightStyle
import com.kyant.backdrop.shadow.InnerShadow
import com.kyant.backdrop.shadow.Shadow

/**
 * The real optical stack for a Liquid Glass surface.
 *
 * A frosted rectangle is just blur. Glass reads as *glass* because of six things, all
 * applied here in one place:
 *
 *  1. **Refraction** - the lens shader bends the content behind the rim. On FULL quality it
 *     also splits colour (chromatic aberration), fringing the edge like real glass.
 *  2. **Deformation** - while pressed or dragged the sampled backdrop is scaled and offset,
 *     so the image inside visibly smears and springs back instead of sitting still.
 *  3. **Specular rim** - the `Highlight` is a directional sweep that brightens with pressure.
 *  4. **Edge thickness** - an `InnerShadow` darkens just inside the outline, giving depth.
 *  5. **Body tint** - a faint vertical wash so the pane has substance rather than being a
 *     hole punched in the background.
 *  6. **Sheen** - a soft diagonal band of light drawn on the surface, sliding with the drag
 *     vector so the glass catches light as it moves.
 *
 * [interaction] is optional: pass the same state to [glassGesture] and the pane becomes
 * touch-reactive. Without it the glass is still refracting, just static.
 */
@Composable
fun Modifier.liquidGlass(
    backdrop: Backdrop,
    quality: GlassQuality,
    shape: Shape = RoundedCornerShape(24.dp),
    radius: Dp = 24.dp,
    interaction: GlassInteractionState? = null,
    reflective: Boolean = true
): Modifier {
    // Degraded path: no backdrop sampling at all. Still a translucent pane, just cheap.
    if (quality == GlassQuality.OFF) {
        return this
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = 0.13f),
                        Color.White.copy(alpha = 0.05f)
                    )
                )
            )
            .background(Color(0xFF12141C).copy(alpha = 0.82f))
    }

    val press: Float = interaction?.pressProgress ?: 0f
    val drag: Offset = interaction?.dragOffset ?: Offset.Zero
    val dragMag: Float = interaction?.dragMagnitude ?: 0f
    val scale: Float = interaction?.scaleFactor ?: 1f
    val full = quality == GlassQuality.FULL

    // Refraction scales with pressure, like a lens being pushed into the surface.
    val refractionHeight = radius * (1.05f + 0.45f * press + 0.30f * dragMag)
    val refractionAmount = radius * (1.55f + 0.75f * press + 0.55f * dragMag)
    val blurRadius = radius * 0.42f * (1f - 0.20f * press)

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
        // Deforms the sampled backdrop *and* the pane itself, which is what sells the material.
        layerBlock = {
            val stretch = 1f + 0.08f * dragMag + 0.03f * press
            val squash = 1f - 0.05f * dragMag - 0.015f * press
            scaleX = scale * stretch
            scaleY = scale * squash
            translationX = drag.x * 0.22f
            translationY = drag.y * 0.22f
        },
        highlight = {
            if (!reflective) {
                null
            } else {
                Highlight.Default.copy(
                    width = (0.6f + 0.5f * press).dp,
                    alpha = (0.55f + 0.45f * press).coerceIn(0f, 1f),
                    style = HighlightStyle.Default(
                        color = Color.White.copy(alpha = (0.55f + 0.25f * press).coerceIn(0f, 1f)),
                        // Sweep the rim light toward the drag direction.
                        angle = 45f + drag.x / 14f,
                        falloff = 0.9f
                    )
                )
            }
        },
        innerShadow = {
            InnerShadow(
                radius = 7.dp,
                offset = androidx.compose.ui.unit.DpOffset(0f.dp, 2.5.dp),
                color = Color.Black.copy(alpha = 0.40f),
                alpha = 0.9f
            )
        },
        shadow = {
            Shadow(
                radius = 18.dp + 7.dp * dragMag,
                offset = androidx.compose.ui.unit.DpOffset(0f.dp, 7.dp + 5.dp * dragMag),
                color = Color.Black.copy(alpha = 0.42f)
            )
        },
        onDrawSurface = {
            // Body tint: glass has substance, not just a blurred window.
            drawOutline(
                outline = shape.createOutline(size, layoutDirection, this),
                brush = Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = 0.10f + 0.06f * press),
                        Color.White.copy(alpha = 0.015f),
                        Color.Black.copy(alpha = 0.06f)
                    )
                )
            )
            if (reflective) {
                // Sheen: a soft diagonal band of light that slides with the finger.
                val travel = (drag.x + drag.y * 0.5f).coerceIn(-size.width, size.width)
                drawOutline(
                    outline = shape.createOutline(size, layoutDirection, this),
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.20f + 0.12f * press),
                            Color.Transparent,
                            Color.White.copy(alpha = 0.06f)
                        ),
                        start = Offset(travel * 0.5f - size.width * 0.3f, 0f),
                        end = Offset(size.width * 1.3f + travel * 0.5f, size.height)
                    )
                )
            }
        },
        onDrawFront = {
            // Hairline rim so the pane keeps a physical edge even on flat backdrops.
            if (reflective) {
                drawOutline(
                    outline = shape.createOutline(size, layoutDirection, this),
                    color = Color.White.copy(alpha = (0.14f + 0.22f * press).coerceIn(0f, 1f)),
                    style = Stroke(width = 1.5f)
                )
            }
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
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val interaction = rememberGlassInteraction()
    Box(
        modifier
            .glassGesture(interaction, onClick)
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
            .glassGesture(interaction, if (enabled) onClick else null)
            .liquidGlass(backdrop, quality, shape, radius = size / 3.2f, interaction = interaction)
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
