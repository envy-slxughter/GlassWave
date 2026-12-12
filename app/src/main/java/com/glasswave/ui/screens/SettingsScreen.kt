package com.glasswave.ui.screens

import android.content.Intent
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.glasswave.data.BackgroundMode
import com.glasswave.data.GlassQuality
import com.glasswave.ui.glass.GlassCard
import com.glasswave.ui.glass.LiquidGlassSwitch
import com.glasswave.ui.glass.liquidGlass
import com.glasswave.ui.theme.Accent
import com.glasswave.ui.theme.GlassTheme
import com.glasswave.ui.theme.Mist
import com.glasswave.ui.theme.MistDim
import com.kyant.backdrop.Backdrop

@Composable
fun SettingsScreen(
    quality: GlassQuality,
    onQualityChange: (GlassQuality) -> Unit,
    isDark: Boolean,
    onThemeChange: (Boolean) -> Unit,
    backgroundMode: BackgroundMode,
    onBackgroundModeChange: (BackgroundMode) -> Unit,
    customBgUri: String?,
    customBgIsVideo: Boolean,
    onCustomBackgroundPicked: (String, Boolean) -> Unit,
    blurCustomBg: Boolean,
    onBlurCustomBgChange: (Boolean) -> Unit,
    doubleTapSeek: Boolean,
    onDoubleTapSeekChange: (Boolean) -> Unit,
    showSongSpeedControl: Boolean,
    onShowSongSpeedControlChange: (Boolean) -> Unit,
    experimentalVideoMode: Boolean,
    onExperimentalVideoModeChange: (Boolean) -> Unit,
    onScan: () -> Unit,
    onShowWelcome: () -> Unit,
    onBack: () -> Unit,
    backdrop: Backdrop,
    modifier: Modifier = Modifier
) {
    var showCustomization by rememberSaveable { mutableStateOf(false) }

    if (showCustomization) {
        BackHandler { showCustomization = false }
        CustomizationScreen(
            quality = quality,
            onQualityChange = onQualityChange,
            isDark = isDark,
            onThemeChange = onThemeChange,
            backgroundMode = backgroundMode,
            onBackgroundModeChange = onBackgroundModeChange,
            customBgUri = customBgUri,
            customBgIsVideo = customBgIsVideo,
            onCustomBackgroundPicked = onCustomBackgroundPicked,
            blurCustomBg = blurCustomBg,
            onBlurCustomBgChange = onBlurCustomBgChange,
            doubleTapSeek = doubleTapSeek,
            onDoubleTapSeekChange = onDoubleTapSeekChange,
            showSongSpeedControl = showSongSpeedControl,
            onShowSongSpeedControlChange = onShowSongSpeedControlChange,
            onBack = { showCustomization = false },
            backdrop = backdrop
        )
        return
    }

    Column(
        modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, top = 48.dp, bottom = 40.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.08f))
                    .clickable(onClick = onBack)
                    .padding(horizontal = 16.dp, vertical = 9.dp)
            ) {
                Text("Back", color = Mist, style = MaterialTheme.typography.labelSmall)
            }
        }
        Text("Settings", style = MaterialTheme.typography.displaySmall, color = Mist)

        // Appearance, glass preset and background blur all live in one submenu.
        GlassCard(
            backdrop = backdrop,
            quality = quality,
            modifier = Modifier.fillMaxWidth(),
            interactive = true,
            onClick = { showCustomization = true }
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SlidersGlyph(tint = MistDim)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("Customization", style = MaterialTheme.typography.titleMedium, color = Mist)
                    Text(
                        "Appearance, glass rendering & background",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MistDim
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MistDim
                )
            }
        }

        GlassCard(backdrop, quality, Modifier.fillMaxWidth(), interactive = false) {
            Column {
                Text("Experimental", style = MaterialTheme.typography.titleMedium, color = Mist)
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            "MP4 / Video Support",
                            style = MaterialTheme.typography.titleMedium,
                            color = Mist
                        )
                        Text(
                            "Adds a separate Videos tab for MP4s without touching your Songs",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MistDim
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    LiquidGlassSwitch(
                        checked = experimentalVideoMode,
                        onCheckedChange = onExperimentalVideoModeChange
                    )
                }
            }
        }

        GlassCard(backdrop, quality, Modifier.fillMaxWidth(), interactive = false) {
            Column {
                Text("Welcome screen", style = MaterialTheme.typography.titleMedium, color = Mist)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Revisit the intro and preview each glass preset over the neutral backdrop.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MistDim
                )
                Spacer(Modifier.height(10.dp))
                AccentPill(text = "Show welcome screen", onClick = onShowWelcome)
            }
        }

        GlassCard(backdrop, quality, Modifier.fillMaxWidth(), interactive = false) {
            Column {
                Text("Library", style = MaterialTheme.typography.titleMedium, color = Mist)
                Spacer(Modifier.height(10.dp))
                AccentPill(text = "Rescan device", onClick = onScan)
            }
        }
    }
}

/** Dedicated submenu for appearance, glass preset and background blur. */
@Composable
private fun CustomizationScreen(
    quality: GlassQuality,
    onQualityChange: (GlassQuality) -> Unit,
    isDark: Boolean,
    onThemeChange: (Boolean) -> Unit,
    backgroundMode: BackgroundMode,
    onBackgroundModeChange: (BackgroundMode) -> Unit,
    customBgUri: String?,
    customBgIsVideo: Boolean,
    onCustomBackgroundPicked: (String, Boolean) -> Unit,
    blurCustomBg: Boolean,
    onBlurCustomBgChange: (Boolean) -> Unit,
    doubleTapSeek: Boolean,
    onDoubleTapSeekChange: (Boolean) -> Unit,
    showSongSpeedControl: Boolean,
    onShowSongSpeedControlChange: (Boolean) -> Unit,
    onBack: () -> Unit,
    backdrop: Backdrop
) {
    val context = LocalContext.current
    val mediaPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            // Keep access across restarts when the provider allows it.
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            val isVideo = context.contentResolver.getType(uri)
                ?.startsWith("video/") == true
            onCustomBackgroundPicked(uri.toString(), isVideo)
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, top = 48.dp, bottom = 40.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .clip(RoundedCornerShape(50))
                    .liquidGlass(backdrop, quality, RoundedCornerShape(50), radius = 12.dp)
                    .clickable(onClick = onBack)
                    .padding(horizontal = 16.dp, vertical = 9.dp)
            ) {
                Text("Back", color = Mist, style = MaterialTheme.typography.labelSmall)
            }
        }
        Text("Customization", style = MaterialTheme.typography.displaySmall, color = Mist)

        GlassCard(backdrop, quality, Modifier.fillMaxWidth(), interactive = false) {
            Column {
                Text("Appearance", style = MaterialTheme.typography.titleMedium, color = Mist)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ThemePill(
                        label = "Dark",
                        selected = isDark,
                        onClick = { onThemeChange(true) },
                        modifier = Modifier.weight(1f)
                    )
                    ThemePill(
                        label = "Light",
                        selected = !isDark,
                        onClick = { onThemeChange(false) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        GlassCard(backdrop, quality, Modifier.fillMaxWidth(), interactive = false) {
            Column {
                Text("Glass Rendering", style = MaterialTheme.typography.titleMedium, color = Mist)
                Spacer(Modifier.height(8.dp))
                val supportsLiquidLens = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                GlassQuality.entries.forEach { option ->
                    val enabled = option != GlassQuality.HIGH || supportsLiquidLens
                    QualityRow(
                        title = option.label + if (!enabled) " (Android 13+)" else "",
                        subtitle = option.subtitle,
                        selected = quality == option,
                        enabled = enabled,
                        onClick = { if (enabled) onQualityChange(option) }
                    )
                }
            }
        }

        GlassCard(backdrop, quality, Modifier.fillMaxWidth(), interactive = false) {
            Column {
                Text("Background", style = MaterialTheme.typography.titleMedium, color = Mist)
                Spacer(Modifier.height(8.dp))
                BackgroundMode.entries.forEach { mode ->
                    QualityRow(
                        title = mode.label,
                        subtitle = when (mode) {
                            BackgroundMode.PLAIN -> "Clean OLED black or off-white"
                            BackgroundMode.BLURRED_SONG -> "Blurred current track cover"
                            BackgroundMode.CUSTOM_MEDIA -> "Your own photo or looping MP4"
                        },
                        selected = backgroundMode == mode,
                        enabled = true,
                        onClick = { onBackgroundModeChange(mode) }
                    )
                }

                if (backgroundMode == BackgroundMode.CUSTOM_MEDIA) {
                    Spacer(Modifier.height(12.dp))
                    AccentPill(
                        text = "Choose Photo or MP4",
                        onClick = {
                            mediaPicker.launch(
                                PickVisualMediaRequest(
                                    ActivityResultContracts.PickVisualMedia.ImageAndVideo
                                )
                            )
                        }
                    )
                    if (customBgUri != null) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            if (customBgIsVideo) "Selected: MP4 video" else "Selected: photo",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MistDim
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                "Blur Custom Background",
                                style = MaterialTheme.typography.titleMedium,
                                color = Mist
                            )
                            Text(
                                "Soften the photo or video",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MistDim
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        LiquidGlassSwitch(
                            checked = blurCustomBg,
                            onCheckedChange = onBlurCustomBgChange
                        )
                    }
                }
            }
        }

        GlassCard(backdrop, quality, Modifier.fillMaxWidth(), interactive = false) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            "Double-Tap to Seek (±5s)",
                            style = MaterialTheme.typography.titleMedium,
                            color = Mist
                        )
                        Text(
                            "Double-tap the artwork to skip back or forward",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MistDim
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    LiquidGlassSwitch(
                        checked = doubleTapSeek,
                        onCheckedChange = onDoubleTapSeekChange
                    )
                }
                Spacer(Modifier.height(16.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            "Playback Speed for Songs",
                            style = MaterialTheme.typography.titleMedium,
                            color = Mist
                        )
                        Text(
                            "Show the speed pill for audio tracks",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MistDim
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    LiquidGlassSwitch(
                        checked = showSongSpeedControl,
                        onCheckedChange = onShowSongSpeedControlChange
                    )
                }
            }
        }
    }
}

/** Palette/sliders mark for the Customization row. */
@Composable
private fun SlidersGlyph(tint: Color, modifier: Modifier = Modifier) {
    androidx.compose.foundation.Canvas(modifier.size(18.dp)) {
        val w = size.width
        val h = size.height
        val stroke = w * 0.11f
        listOf(0.3f, 0.7f).forEachIndexed { index, y ->
            drawLine(
                color = tint,
                start = androidx.compose.ui.geometry.Offset(w * 0.1f, h * y),
                end = androidx.compose.ui.geometry.Offset(w * 0.9f, h * y),
                strokeWidth = stroke,
                cap = androidx.compose.ui.graphics.StrokeCap.Round
            )
            val knobX = if (index == 0) w * 0.62f else w * 0.38f
            drawCircle(
                color = tint,
                radius = stroke * 1.35f,
                center = androidx.compose.ui.geometry.Offset(knobX, h * y)
            )
        }
    }
}

@Composable
private fun ThemePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) Accent.copy(alpha = 0.18f) else GlassTheme.overlay(0.06f))
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            color = if (selected) Accent else Mist
        )
    }
}

@Composable
private fun AccentPill(text: String, onClick: () -> Unit) {    Box(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(Accent.copy(alpha = 0.16f))
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 10.dp)
    ) {
        Text(text, color = Accent, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun QualityRow(
    title: String,
    subtitle: String,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(if (selected) Accent.copy(alpha = 0.12f) else Color.Transparent)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.titleMedium,
                color = when {
                    !enabled -> MistDim.copy(alpha = 0.6f)
                    selected -> Accent
                    else -> Mist
                }
            )
            Text(
                subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = if (enabled) MistDim else MistDim.copy(alpha = 0.5f)
            )
        }
        Box(
            Modifier
                .size(10.dp)
                .clip(RoundedCornerShape(50))
                .background(
                    when {
                        !enabled -> Color.White.copy(alpha = 0.08f)
                        selected -> Accent
                        else -> Color.White.copy(alpha = 0.15f)
                    }
                )
        )
    }
}
