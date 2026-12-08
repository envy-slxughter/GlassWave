package com.glasswave.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val Ink = Color(0xFF07080D)
val InkElevated = Color(0xFF12141C)
val Mist = Color(0xFFE8EDF7)
val MistDim = Color(0xFF9AA4B8)
val Accent = Color(0xFF7CC4FF)
val AccentDeep = Color(0xFF3D8BFF)

private val Scheme = darkColorScheme(
    primary = Accent,
    onPrimary = Ink,
    secondary = AccentDeep,
    background = Ink,
    onBackground = Mist,
    surface = InkElevated,
    onSurface = Mist,
    surfaceVariant = Color(0xFF1B1E28),
    onSurfaceVariant = MistDim
)

private val GlassTypography = Typography(
    displaySmall = TextStyle(fontSize = 32.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.5).sp),
    titleLarge = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.SemiBold),
    titleMedium = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Medium),
    bodyMedium = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Normal),
    labelSmall = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.8.sp)
)

@Composable
fun GlassWaveTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Scheme, typography = GlassTypography, content = content)
}
