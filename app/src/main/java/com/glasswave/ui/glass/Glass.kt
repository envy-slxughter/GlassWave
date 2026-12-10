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
    reflective: Boolean = true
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
    val full = quality == GlassQuality.FULL

    // Frost. Deliberately generous: this is what makes it read as glass.
    val blurRadius = radius * (0.85f - 0.15f * press)

    // Refraction strengthens with pressure, like a lens pushed into the surface.
    val refractionHeight = radius * (0.75f + 0.35f * press + 0.25f * dragMag)
    val refractionAmount = radius * (1.15f + 0.55f * press + 0.45f * dragMag)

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
            val stretch = 1f + 0.07f * dragMag + 0.025f * press
            val squash = 1f - 0.05f * dragMag - 0.012f * press
            scaleX = scale * stretch
            scaleY = scale * squash
            translationX = drag.x * 0.2f
            translationY = drag.y * 0.2f
        },
        highlight = {
            if (!reflective) {
                null
            } else {
                Highlight.Default.copy(
                    width = (0.8f + 0.6f * press).dp,
                    alpha = (0.7f + 0.3f * press).coerceIn(0f, 1f),
                    style = HighlightStyle.Default(
                        color = Color.White.copy(alpha = (0.7f + 0.3f * press).coerceIn(0f, 1f)),
                        // The sweep leans toward wherever the finger pulls the glass.
                        angle = 52f + drag.x / 18f,
                        falloff = 0.8f
                    )
                )
            }
        },
        innerShadow = {
            InnerShadow(
                radius = 6.dp,
                offset = androidx.compose.ui.unit.DpOffset(0f.dp, 3.dp),
                color = Color.Black.copy(alpha = 0.34f),
                alpha = 0.85f
            )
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
            // Body: tiny neutral wash, slightly cooler at the bottom.
            drawOutline(
                outline = shape.createOutline(size, layoutDirection, this),
                brush = Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = 0.075f + 0.05f * press),
                        Color.White.copy(alpha = 0.02f),
                        Color(0xFF9FC4FF).copy(alpha = 0.05f)
                    )
                )
            )
            if (reflective) {
                // Static gleam in the top-left, like a pane catching a window.
                drawOutline(
                    outline = shape.createOutline(size, layoutDirection, this),
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.10f),
                            Color.White.copy(alpha = 0.03f),
                            Color.Transparent
                        ),
                        start = Offset(0f, 0f),
                        end = Offset(size.width * 0.55f, size.height * 0.7f)
                    )
                )

                // Moving sheen: a soft band that slides with the finger.
                val travel = (drag.x + drag.y * 0.45f).coerceIn(-size.width, size.width)
                drawOutline(
                    outline = shape.createOutline(size, layoutDirection, this),
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.16f + 0.10f * press),
                            Color.Transparent,
                            Color.White.copy(alpha = 0.04f)
                        ),
                        start = Offset(travel * 0.6f - size.width * 0.35f, 0f),
                        end = Offset(size.width * 1.15f + travel * 0.6f, size.height)
                    )
                )
            }
        },
        onDrawFront = {
            if (reflective) {
                val outline = shape.createOutline(size, layoutDirection, this)
                // Thickness: a darker hairline just inside the edge.
                drawOutline(
                    outline = outline,
                    color = Color.Black.copy(alpha = 0.18f),
                    style = Stroke(width = 3.2f)
                )
                // Rim: bright where the light lands, fading out lower down.
                drawOutline(
                    outline = outline,
                    brush = Brush.verticalGradient(
                        0f to Color.White.copy(alpha = (0.55f + 0.25f * press).coerceIn(0f, 1f)),
                        0.45f to Color.White.copy(alpha = 0.14f),
                        1f to Color.White.copy(alpha = 0.28f)
                    ),
                    style = Stroke(width = 1.6f)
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
