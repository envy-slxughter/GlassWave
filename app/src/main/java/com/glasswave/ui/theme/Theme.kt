package com.glasswave.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * Apple Music-inspired palette shared by every custom glass surface.
 *
 * Backed by snapshot state rather than a CompositionLocal so plain draw scopes
 * (Canvas, drawBackdrop) can read it too. [isDark] is set once by [GlassWaveTheme].
 *
 * Dark: pure OLED black through deep charcoal, neutral frosted glass, white specular.
 * Light: off-white #F5F5F7 with white elevated surfaces, dark-grey specular and
 * high-contrast charcoal text.
 */
object GlassTheme {

    var isDark by mutableStateOf(true)

    val background: Color get() = if (isDark) Color(0xFF000000) else Color(0xFFF5F5F7)
    val elevated: Color get() = if (isDark) Color(0xFF121214) else Color(0xFFFFFFFF)
    val textPrimary: Color get() = if (isDark) Color(0xFFF2F2F7) else Color(0xFF1C1C1E)
    val textSecondary: Color get() = if (isDark) Color(0xFF9A9AA2) else Color(0xFF6E6E73)
    val accent: Color get() = if (isDark) Color(0xFF8EC5FF) else Color(0xFF0A84FF)
    val accentDeep: Color get() = if (isDark) Color(0xFF4C9EFF) else Color(0xFF0066CC)

    /** Specular edge: white on dark glass, dark grey on light glass. */
    val specular: Color get() = if (isDark) Color.White else Color(0xFF3A3A3C)

    /** Face wash for the glass surface. */
    val washTop: Color get() = if (isDark) {
        Color.White.copy(alpha = 0.14f)
    } else {
        Color.White.copy(alpha = 0.72f)
    }
    val washBottom: Color get() = if (isDark) {
        Color.White.copy(alpha = 0.04f)
    } else {
        Color.White.copy(alpha = 0.30f)
    }

    /** Flat frosted fill used by the LOW preset. */
    val frost: Color get() = if (isDark) {
        Color.White.copy(alpha = 0.10f)
    } else {
        Color.White.copy(alpha = 0.55f)
    }

    /** Neutral overlay that stays visible on both backgrounds. */
    fun overlay(alpha: Float): Color =
        if (isDark) Color.White.copy(alpha = alpha) else Color.Black.copy(alpha = alpha * 0.6f)
}

// Same names as before, now backed by the active palette: every call site in the app
// becomes theme-aware without being rewritten.
val Ink: Color get() = GlassTheme.background
val InkElevated: Color get() = GlassTheme.elevated
val Mist: Color get() = GlassTheme.textPrimary
val MistDim: Color get() = GlassTheme.textSecondary
val Accent: Color get() = GlassTheme.accent
val AccentDeep: Color get() = GlassTheme.accentDeep

private val DarkScheme = darkColorScheme(
    primary = Color(0xFF8EC5FF),
    onPrimary = Color.Black,
    secondary = Color(0xFF4C9EFF),
    background = Color(0xFF000000),
    onBackground = Color(0xFFF2F2F7),
    surface = Color(0xFF121214),
    onSurface = Color(0xFFF2F2F7),
    surfaceVariant = Color(0xFF1B1B1E),
    onSurfaceVariant = Color(0xFF9A9AA2)
)

private val LightScheme = lightColorScheme(
    primary = Color(0xFF0A84FF),
    onPrimary = Color.White,
    secondary = Color(0xFF0066CC),
    background = Color(0xFFF5F5F7),
    onBackground = Color(0xFF1C1C1E),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF1C1C1E),
    surfaceVariant = Color(0xFFECECEF),
    onSurfaceVariant = Color(0xFF6E6E73)
)

private val GlassTypography = Typography(
    displaySmall = TextStyle(fontSize = 32.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.5).sp),
    titleLarge = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.SemiBold),
    titleMedium = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Medium),
    bodyMedium = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Normal),
    labelSmall = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.8.sp)
)

@Composable
fun GlassWaveTheme(darkTheme: Boolean = true, content: @Composable () -> Unit) {
    // Set before children compose so every surface reads the matching palette.
    GlassTheme.isDark = darkTheme
    MaterialTheme(
        colorScheme = if (darkTheme) DarkScheme else LightScheme,
        typography = GlassTypography,
        content = content
    )
}
