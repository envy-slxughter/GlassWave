package com.glasswave.ui.screens

import android.os.Build
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.glasswave.BuildConfig
import com.glasswave.data.GlassQuality
import com.glasswave.ui.glass.GlassCard
import com.glasswave.ui.glass.LocalGlassQuality
import com.glasswave.ui.glass.MusicNoteGlyph
import com.glasswave.ui.glass.glassGesture
import com.glasswave.ui.glass.liquidGlass
import com.glasswave.ui.glass.rememberGlassInteraction
import com.glasswave.ui.theme.Accent
import com.glasswave.ui.theme.GlassTheme
import com.glasswave.ui.theme.Mist
import com.glasswave.ui.theme.MistDim
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop

/** Placeholder invite link; swap for the real server URL when it exists. */
const val DISCORD_INVITE_URL = "https://discord.gg"

private const val DEVELOPER_URL = "https://github.com/envy-slxughter"
private const val PROJECT_URL = "https://github.com/envy-slxughter/GlassWave"

/**
 * Music sources offered on the welcome screen. Only the local library is wired up; the
 * streaming options are visible but disabled until they exist.
 */
private enum class MusicSource(val label: String, val enabled: Boolean) {
    Offline("Offline", true),
    YouTubeMusic("YT Music", false),
    Both("Both", false)
}

/**
 * First-run introduction.
 *
 * A neutral, monochrome backdrop sits inside a [LayerBackdrop] so the glass cards above it
 * visibly change between LOW (flat frost), MID (soft blur) and HIGH (full liquid lens) -
 * no colourful wallpaper, matching the Apple Music-inspired theme.
 */
@Composable
fun WelcomeScreen(
    quality: GlassQuality,
    onQualityChange: (GlassQuality) -> Unit,
    isDark: Boolean,
    onThemeChange: (Boolean) -> Unit,
    onContinue: () -> Unit,
    modifier: Modifier = Modifier
) {
    val backdrop = rememberLayerBackdrop()
    var musicSource by rememberSaveable { mutableStateOf(MusicSource.Offline) }
    val supportsLiquidLens = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

    CompositionLocalProvider(LocalGlassQuality provides quality) {
        Box(modifier.fillMaxSize()) {
            NeutralBackdrop(backdrop)

            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(start = 22.dp, end = 22.dp, top = 56.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HeroCard(backdrop)

                Spacer(Modifier.height(6.dp))
                SectionTitle("Appearance")
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ChoicePill(
                        label = "Dark",
                        selected = isDark,
                        onClick = { onThemeChange(true) },
                        backdrop = backdrop,
                        modifier = Modifier.weight(1f)
                    )
                    ChoicePill(
                        label = "Light",
                        selected = !isDark,
                        onClick = { onThemeChange(false) },
                        backdrop = backdrop,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(Modifier.height(2.dp))
                SectionTitle("Music Source")
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MusicSource.entries.forEach { source ->
                        ChoicePill(
                            label = source.label,
                            selected = musicSource == source,
                            enabled = source.enabled,
                            badge = if (source.enabled) null else "Coming Soon",
                            onClick = { musicSource = source },
                            backdrop = backdrop,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Spacer(Modifier.height(2.dp))
                SectionTitle("Glass Quality")
                if (!supportsLiquidLens) {
                    CompatibilityWarning(backdrop)
                }
                GlassQuality.entries.forEach { option ->
                    val enabled = option != GlassQuality.HIGH || supportsLiquidLens
                    PresetOption(
                        option = option,
                        selected = option == quality,
                        enabled = enabled,
                        onClick = { if (enabled) onQualityChange(option) },
                        backdrop = backdrop
                    )
                }

                Spacer(Modifier.height(6.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ActionPill(
                        label = "Follow Dev",
                        url = DEVELOPER_URL,
                        backdrop = backdrop,
                        modifier = Modifier.weight(1f)
                    )
                    ActionPill(
                        label = "Star & Support",
                        url = PROJECT_URL,
                        backdrop = backdrop,
                        modifier = Modifier.weight(1f)
                    )
                    ActionPill(
                        label = "Join Discord",
                        url = DISCORD_INVITE_URL,
                        backdrop = backdrop,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(Modifier.height(10.dp))

                ContinueButton(onClick = onContinue, backdrop = backdrop)
            }
        }
    }
}

/**
 * Slow, monochrome sheen over a neutral base: structure for the lens without any colour.
 * Dark is OLED black into charcoal; light is off-white into white.
 */
@Composable
private fun NeutralBackdrop(backdrop: LayerBackdrop) {
    val transition = rememberInfiniteTransition(label = "ambient")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 18000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ambientPhase"
    )

    Box(
        Modifier
            .fillMaxSize()
            .layerBackdrop(backdrop)
            .background(
                Brush.verticalGradient(
                    if (GlassTheme.isDark) {
                        listOf(Color(0xFF141416), Color.Black, Color(0xFF0C0C0E))
                    } else {
                        listOf(Color.White, Color(0xFFF5F5F7), Color(0xFFEFEFF2))
                    }
                )
            )
    ) {
        val sheen = if (GlassTheme.isDark) {
            Color.White
        } else {
            Color.Black
        }
        AmbientBlob(sheen.copy(alpha = 0.05f), 420.dp, (-160).dp + (phase * 120).dp, 40.dp + (phase * 160).dp)
        AmbientBlob(sheen.copy(alpha = 0.04f), 380.dp, 180.dp - (phase * 140).dp, 300.dp + (phase * 120).dp)
        AmbientBlob(sheen.copy(alpha = 0.06f), 340.dp, (-60).dp + (phase * 180).dp, 560.dp - (phase * 140).dp)
    }
}

@Composable
private fun AmbientBlob(color: Color, size: Dp, x: Dp, y: Dp) {
    Box(
        Modifier
            .offset(x = x, y = y)
            .size(size)
            .background(
                Brush.radialGradient(
                    colors = listOf(color, Color.Transparent)
                ),
                CircleShape
            )
    )
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleMedium,
        color = Mist,
        modifier = Modifier.padding(start = 4.dp)
    )
}

@Composable
private fun HeroCard(backdrop: Backdrop) {
    GlassCard(
        backdrop = backdrop,
        quality = LocalGlassQuality.current,
        modifier = Modifier.fillMaxWidth(),
        interactive = false
    ) {
        Column(
            Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(GlassTheme.overlay(0.10f)),
                contentAlignment = Alignment.Center
            ) {
                MusicNoteGlyph(tint = Mist, size = 36)
            }
            Spacer(Modifier.height(14.dp))
            Text("GlassWave", style = MaterialTheme.typography.displaySmall, color = Mist)
            Spacer(Modifier.height(8.dp))
            Box(
                Modifier
                    .clip(RoundedCornerShape(50))
                    .background(GlassTheme.overlay(0.10f))
                    .padding(horizontal = 12.dp, vertical = 5.dp)
            ) {
                Text(
                    "v${BuildConfig.VERSION_NAME}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MistDim
                )
            }
        }
    }
}

/**
 * One glass segment of a selector. Disabled segments stay visible with a "Coming Soon"
 * badge instead of disappearing.
 */
@Composable
private fun ChoicePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    backdrop: Backdrop,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    badge: String? = null
) {
    val interaction = rememberGlassInteraction()
    Column(
        modifier
            .height(58.dp)
            .glassGesture(interaction, onClick = onClick)
            .liquidGlass(
                backdrop = backdrop,
                quality = LocalGlassQuality.current,
                shape = RoundedCornerShape(16.dp),
                radius = 14.dp,
                interaction = interaction
            ),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            label,
            style = MaterialTheme.typography.titleMedium,
            color = when {
                !enabled -> MistDim.copy(alpha = 0.55f)
                selected -> Accent
                else -> Mist
            },
            maxLines = 1
        )
        if (badge != null) {
            Text(
                badge,
                style = MaterialTheme.typography.labelSmall,
                color = Accent.copy(alpha = if (enabled) 1f else 0.55f),
                maxLines = 1
            )
        }
    }
}

@Composable
private fun PresetOption(
    option: GlassQuality,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    backdrop: Backdrop
) {
    val interaction = rememberGlassInteraction()
    Row(
        Modifier
            .fillMaxWidth()
            .glassGesture(interaction, onClick = onClick)
            .liquidGlass(
                backdrop = backdrop,
                quality = LocalGlassQuality.current,
                shape = RoundedCornerShape(20.dp),
                radius = 18.dp,
                interaction = interaction
            )
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                option.label + if (!enabled) " (Android 13+)" else "",
                style = MaterialTheme.typography.titleMedium,
                color = when {
                    !enabled -> MistDim.copy(alpha = 0.6f)
                    selected -> Accent
                    else -> Mist
                }
            )
            Text(
                option.subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = if (enabled) MistDim else MistDim.copy(alpha = 0.5f)
            )
        }
        Box(
            Modifier
                .size(12.dp)
                .clip(CircleShape)
                .background(
                    when {
                        !enabled -> GlassTheme.overlay(0.08f)
                        selected -> Accent
                        else -> GlassTheme.overlay(0.16f)
                    }
                )
        )
    }
}

/**
 * Compact tinted glass card shown on Android 12 / 12L, right above the preset selector.
 * It explains why HIGH is unavailable instead of silently ignoring the tap.
 */
@Composable
private fun CompatibilityWarning(backdrop: Backdrop) {
    Row(
        Modifier
            .fillMaxWidth()
            .liquidGlass(
                backdrop = backdrop,
                quality = LocalGlassQuality.current,
                shape = RoundedCornerShape(18.dp),
                radius = 16.dp
            )
            .background(Color(0x33FFB74D))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            "Android 12 or older detected — full Liquid Glass refraction requires Android 13+. Running in frosted compatibility mode.",
            style = MaterialTheme.typography.bodyMedium,
            color = Color(0xFFFFD180)
        )
    }
}

@Composable
private fun ActionPill(
    label: String,
    url: String,
    backdrop: Backdrop,
    modifier: Modifier = Modifier
) {
    val uriHandler = LocalUriHandler.current
    val interaction = rememberGlassInteraction()
    Box(
        modifier
            .height(44.dp)
            .glassGesture(interaction, onClick = { uriHandler.openUri(url) })
            .liquidGlass(
                backdrop = backdrop,
                quality = LocalGlassQuality.current,
                shape = RoundedCornerShape(percent = 50),
                radius = 14.dp,
                interaction = interaction
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = Mist,
            maxLines = 1
        )
    }
}

@Composable
private fun ContinueButton(onClick: () -> Unit, backdrop: Backdrop) {
    val interaction = rememberGlassInteraction()
    Box(
        Modifier
            .fillMaxWidth()
            .height(56.dp)
            .glassGesture(interaction, onClick = onClick)
            .liquidGlass(
                backdrop = backdrop,
                quality = LocalGlassQuality.current,
                shape = RoundedCornerShape(percent = 50),
                radius = 18.dp,
                interaction = interaction
            ),
        contentAlignment = Alignment.Center
    ) {
        Text("Continue", style = MaterialTheme.typography.titleMedium, color = Mist)
    }
}
