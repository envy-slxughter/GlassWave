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
