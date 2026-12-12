package com.glasswave.ui.glass

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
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

/** Music-note fallback shown when a track has no embedded cover art. */
@Composable
fun MusicNoteGlyph(tint: Color, modifier: Modifier = Modifier, size: Int = 22) {
    Canvas(modifier.size(size.dp)) {
        val w = this.size.width
        val h = this.size.height
        val headRadius = w * 0.15f
        val headCenter = Offset(w * 0.30f, h * 0.72f)
        drawCircle(tint, radius = headRadius, center = headCenter)
        drawLine(
            color = tint,
            start = Offset(headCenter.x + headRadius * 0.9f, headCenter.y),
            end = Offset(w * 0.64f, h * 0.18f),
            strokeWidth = w * 0.10f,
            cap = androidx.compose.ui.graphics.StrokeCap.Round
        )
        val flag = Path().apply {
            moveTo(w * 0.64f, h * 0.18f)
            lineTo(w * 0.86f, h * 0.30f)
            lineTo(w * 0.64f, h * 0.42f)
        }
        drawPath(
            flag,
            tint,
            style = androidx.compose.ui.graphics.drawscope.Stroke(
                width = w * 0.09f,
                cap = androidx.compose.ui.graphics.StrokeCap.Round,
                join = androidx.compose.ui.graphics.StrokeJoin.Round
            )
        )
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

/** Two crossing arrows: the standard "shuffle" mark. */
@Composable
fun ShuffleGlyph(tint: Color, modifier: Modifier = Modifier, size: Int = 22) {
    Canvas(modifier.size(size.dp)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = w * 0.09f

        drawLine(
            color = tint,
            start = Offset(w * 0.14f, h * 0.28f),
            end = Offset(w * 0.78f, h * 0.70f),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
        drawLine(
            color = tint,
            start = Offset(w * 0.14f, h * 0.72f),
            end = Offset(w * 0.78f, h * 0.30f),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
        // Arrow heads on the right-hand ends.
        drawLine(
            color = tint,
            start = Offset(w * 0.64f, h * 0.62f),
            end = Offset(w * 0.80f, h * 0.72f),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
        drawLine(
            color = tint,
            start = Offset(w * 0.80f, h * 0.72f),
            end = Offset(w * 0.70f, h * 0.56f),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
        drawLine(
            color = tint,
            start = Offset(w * 0.64f, h * 0.38f),
            end = Offset(w * 0.80f, h * 0.28f),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
        drawLine(
            color = tint,
            start = Offset(w * 0.80f, h * 0.28f),
            end = Offset(w * 0.70f, h * 0.44f),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
    }
}

/** Rounded loop with arrows; [one] overlays a small "1" for repeat-one mode. */
@Composable
fun RepeatGlyph(
    tint: Color,
    modifier: Modifier = Modifier,
    size: Int = 22,
    one: Boolean = false
) {
    Canvas(modifier.size(size.dp)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = w * 0.085f

        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.16f, h * 0.28f),
            size = Size(w * 0.68f, h * 0.44f),
            cornerRadius = CornerRadius(w * 0.16f),
            style = Stroke(width = stroke)
        )

        // Arrow heads: top-right and bottom-left, showing the loop direction.
        drawLine(
            color = tint,
            start = Offset(w * 0.68f, h * 0.21f),
            end = Offset(w * 0.84f, h * 0.28f),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
        drawLine(
            color = tint,
            start = Offset(w * 0.84f, h * 0.28f),
            end = Offset(w * 0.68f, h * 0.35f),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
        drawLine(
            color = tint,
            start = Offset(w * 0.32f, h * 0.79f),
            end = Offset(w * 0.16f, h * 0.72f),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
        drawLine(
            color = tint,
            start = Offset(w * 0.16f, h * 0.72f),
            end = Offset(w * 0.32f, h * 0.65f),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )

        if (one) {
            drawLine(
                color = tint,
                start = Offset(w * 0.48f, h * 0.39f),
                end = Offset(w * 0.48f, h * 0.61f),
                strokeWidth = stroke,
                cap = StrokeCap.Round
            )
            drawLine(
                color = tint,
                start = Offset(w * 0.40f, h * 0.45f),
                end = Offset(w * 0.48f, h * 0.39f),
                strokeWidth = stroke,
                cap = StrokeCap.Round
            )
        }
    }
}

/** Simple "x" close mark for dismissing the search row. */
@Composable
fun CloseGlyph(tint: Color, modifier: Modifier = Modifier, size: Int = 18) {
    Canvas(modifier.size(size.dp)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = w * 0.11f
        val inset = w * 0.24f

        drawLine(
            color = tint,
            start = Offset(inset, inset),
            end = Offset(w - inset, h - inset),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
        drawLine(
            color = tint,
            start = Offset(w - inset, inset),
            end = Offset(inset, h - inset),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
    }
}

/** Four corner brackets: enter fullscreen, or collapse arrows when [exit] is true. */
@Composable
fun FullscreenGlyph(
    tint: Color,
    modifier: Modifier = Modifier,
    size: Int = 18,
    exit: Boolean = false
) {
    Canvas(modifier.size(size.dp)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = w * 0.10f
        val inset = w * 0.18f
        val arm = w * 0.24f
        // Exit pulls the bracket inward: the corner sits closer to the centre.
        val shift = if (exit) arm * 0.45f else 0f
        val corners = listOf(
            Triple(inset + shift, inset + shift, Pair(1f, 1f)),
            Triple(w - inset - shift, inset + shift, Pair(-1f, 1f)),
            Triple(inset + shift, h - inset - shift, Pair(1f, -1f)),
            Triple(w - inset - shift, h - inset - shift, Pair(-1f, -1f))
        )
        corners.forEach { (x, y, dir) ->
            val (dx, dy) = dir
            drawLine(
                color = tint,
                start = Offset(x, y),
                end = Offset(x + arm * dx, y),
                strokeWidth = stroke,
                cap = StrokeCap.Round
            )
            drawLine(
                color = tint,
                start = Offset(x, y),
                end = Offset(x, y + arm * dy),
                strokeWidth = stroke,
                cap = StrokeCap.Round
            )
        }
    }
}

/** Rounded video frame with a play triangle, for the Audio/Video mode toggle. */
@Composable
fun VideoGlyph(tint: Color, modifier: Modifier = Modifier, size: Int = 14) {
    Canvas(modifier.size(size.dp)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = w * 0.09f
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.10f, h * 0.18f),
            size = Size(w * 0.80f, h * 0.64f),
            cornerRadius = CornerRadius(w * 0.14f),
            style = Stroke(width = stroke)
        )
        val triangle = Path().apply {
            moveTo(w * 0.42f, h * 0.36f)
            lineTo(w * 0.64f, h * 0.50f)
            lineTo(w * 0.42f, h * 0.64f)
            close()
        }
        drawPath(triangle, tint)
    }
}

/** Phone outline with a rotation arrow, for the orientation toggle. */
@Composable
fun ScreenRotationGlyph(tint: Color, modifier: Modifier = Modifier, size: Int = 18) {
    Canvas(modifier.size(size.dp)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = w * 0.09f

        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.34f, h * 0.16f),
            size = androidx.compose.ui.geometry.Size(w * 0.32f, h * 0.58f),
            cornerRadius = CornerRadius(w * 0.08f),
            style = Stroke(width = stroke)
        )
        drawArc(
            color = tint,
            startAngle = 120f,
            sweepAngle = 210f,
            useCenter = false,
            topLeft = Offset(w * 0.16f, h * 0.20f),
            size = androidx.compose.ui.geometry.Size(w * 0.50f, h * 0.50f),
            style = Stroke(width = stroke, cap = StrokeCap.Round)
        )
        // Arrow head at the end of the arc.
        drawLine(
            color = tint,
            start = Offset(w * 0.20f, h * 0.55f),
            end = Offset(w * 0.16f, h * 0.38f),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
        drawLine(
            color = tint,
            start = Offset(w * 0.16f, h * 0.38f),
            end = Offset(w * 0.32f, h * 0.42f),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
    }
}
