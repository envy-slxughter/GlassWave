package com.glasswave.ui.glass

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.unit.dp

enum class GlyphType { Play, Pause, Next, Previous }

/** Tiny vector-free transport icons so the app needs no icon dependency. */
@Composable
fun TransportGlyph(type: GlyphType, tint: Color, modifier: Modifier = Modifier, size: Int = 24) {
    Canvas(modifier.size(size.dp)) {
        val w = this.size.width
        val h = this.size.height
        val pad = w * 0.16f
        when (type) {
            GlyphType.Play -> {
                val path = Path().apply {
                    moveTo(pad + w * 0.02f, pad)
                    lineTo(w - pad, h / 2f)
                    lineTo(pad + w * 0.02f, h - pad)
                    close()
                }
                drawPath(path, tint)
            }
            GlyphType.Pause -> {
                val barW = w * 0.19f
                drawRect(tint, topLeft = Offset(w * 0.28f, pad), size = androidx.compose.ui.geometry.Size(barW, h - pad * 2))
                drawRect(tint, topLeft = Offset(w * 0.55f, pad), size = androidx.compose.ui.geometry.Size(barW, h - pad * 2))
            }
            GlyphType.Next -> {
                val path = Path().apply {
                    moveTo(pad, pad)
                    lineTo(w * 0.62f, h / 2f)
                    lineTo(pad, h - pad)
                    close()
                }
                drawPath(path, tint)
                drawRect(tint, topLeft = Offset(w * 0.66f, pad), size = androidx.compose.ui.geometry.Size(w * 0.16f, h - pad * 2))
            }
            GlyphType.Previous -> {
                val path = Path().apply {
                    moveTo(w - pad, pad)
                    lineTo(w * 0.38f, h / 2f)
                    lineTo(w - pad, h - pad)
                    close()
                }
                drawPath(path, tint)
                drawRect(tint, topLeft = Offset(w * 0.18f, pad), size = androidx.compose.ui.geometry.Size(w * 0.16f, h - pad * 2))
            }
        }
    }
}

/** Magnifier for the search field. Hand-drawn so no icon dependency is needed. */
@Composable
fun SearchGlyph(tint: Color, modifier: Modifier = Modifier, size: Int = 18) {
    Canvas(modifier.size(size.dp)) {
        val r = this.size.minDimension * 0.30f
        val center = Offset(this.size.width * 0.42f, this.size.height * 0.42f)
        drawCircle(
            color = tint,
            radius = r,
            center = center,
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = this.size.width * 0.09f)
        )
        drawLine(
            color = tint,
            start = Offset(center.x + r * 0.72f, center.y + r * 0.72f),
            end = Offset(this.size.width * 0.88f, this.size.height * 0.88f),
            strokeWidth = this.size.width * 0.09f,
            cap = androidx.compose.ui.graphics.StrokeCap.Round
        )
    }
}

/** Thin chevron used as an "open" affordance on artist rows. */
@Composable
fun ChevronGlyph(tint: Color, modifier: Modifier = Modifier, size: Int = 16, down: Boolean = false) {
    Canvas(modifier.size(size.dp)) {
        val w = this.size.width
        val h = this.size.height
        val start = Offset(w * 0.3f, if (down) h * 0.4f else h * 0.36f)
        val mid = Offset(w * 0.52f, if (down) h * 0.66f else h * 0.62f)
        val end = Offset(w * 0.74f, if (down) h * 0.4f else h * 0.36f)
        val path = Path().apply {
            moveTo(start.x, start.y)
            lineTo(mid.x, mid.y)
            lineTo(end.x, end.y)
        }
        drawPath(path, tint, style = androidx.compose.ui.graphics.drawscope.Stroke(
            width = w * 0.1f,
            cap = androidx.compose.ui.graphics.StrokeCap.Round,
            join = androidx.compose.ui.graphics.StrokeJoin.Round
        ))
    }
}

/** Two crossing arrows. Tinted by the caller to show whether shuffle is on. */
@Composable
fun ShuffleGlyph(tint: Color, modifier: Modifier = Modifier, size: Int = 22) {
    Canvas(modifier.size(size.dp)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = w * 0.095f
        val cap = androidx.compose.ui.graphics.StrokeCap.Round

        // Lower arrow: bottom-left to top-right.
        val lower = Path().apply {
            moveTo(w * 0.12f, h * 0.74f)
            cubicTo(w * 0.34f, h * 0.74f, w * 0.52f, h * 0.26f, w * 0.74f, h * 0.26f)
        }
        drawPath(lower, tint, style = androidx.compose.ui.graphics.drawscope.Stroke(width = stroke, cap = cap))

        // Upper arrow: top-left to bottom-right.
        val upper = Path().apply {
            moveTo(w * 0.12f, h * 0.26f)
            cubicTo(w * 0.34f, h * 0.26f, w * 0.52f, h * 0.74f, w * 0.74f, h * 0.74f)
        }
        drawPath(upper, tint, style = androidx.compose.ui.graphics.drawscope.Stroke(width = stroke, cap = cap))

        // Arrow heads.
        listOf(h * 0.26f, h * 0.74f).forEach { y ->
            val head = Path().apply {
                moveTo(w * 0.66f, y - h * 0.10f)
                lineTo(w * 0.78f, y)
                lineTo(w * 0.66f, y + h * 0.10f)
            }
            drawPath(head, tint, style = androidx.compose.ui.graphics.drawscope.Stroke(width = stroke, cap = cap))
        }
    }
}

/** Loop arrows. [one] swaps the loop for a "1" badge, matching REPEAT_MODE_ONE. */
@Composable
fun RepeatGlyph(tint: Color, modifier: Modifier = Modifier, size: Int = 22, one: Boolean = false) {
    Canvas(modifier.size(size.dp)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = w * 0.095f
        val cap = androidx.compose.ui.graphics.StrokeCap.Round

        // Rounded rectangle loop, open at the top-right and bottom-left for the arrow heads.
        val loop = Path().apply {
            moveTo(w * 0.26f, h * 0.30f)
            lineTo(w * 0.74f, h * 0.30f)
            cubicTo(w * 0.84f, h * 0.30f, w * 0.88f, h * 0.38f, w * 0.88f, h * 0.48f)
            lineTo(w * 0.88f, h * 0.56f)
        }
        drawPath(loop, tint, style = androidx.compose.ui.graphics.drawscope.Stroke(width = stroke, cap = cap))

        val loop2 = Path().apply {
            moveTo(w * 0.74f, h * 0.70f)
            lineTo(w * 0.26f, h * 0.70f)
            cubicTo(w * 0.16f, h * 0.70f, w * 0.12f, h * 0.62f, w * 0.12f, h * 0.52f)
            lineTo(w * 0.12f, h * 0.44f)
        }
        drawPath(loop2, tint, style = androidx.compose.ui.graphics.drawscope.Stroke(width = stroke, cap = cap))

        // Arrow heads: down at the right end, up at the left end.
        drawPath(
            Path().apply {
                moveTo(w * 0.80f, h * 0.44f)
                lineTo(w * 0.88f, h * 0.58f)
                lineTo(w * 0.96f, h * 0.44f)
            },
            tint,
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = stroke, cap = cap)
        )
        drawPath(
            Path().apply {
                moveTo(w * 0.04f, h * 0.56f)
                lineTo(w * 0.12f, h * 0.42f)
                lineTo(w * 0.20f, h * 0.56f)
            },
            tint,
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = stroke, cap = cap)
        )

        if (one) {
            // Filled dot in the middle reads as "repeat one" at small sizes.
            drawCircle(
                color = tint,
                radius = w * 0.10f,
                center = Offset(w * 0.5f, h * 0.5f)
            )
        }
    }
}
