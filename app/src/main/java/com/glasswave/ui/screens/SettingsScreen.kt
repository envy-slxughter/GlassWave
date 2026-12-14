package com.glasswave.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.glasswave.data.BackgroundMode
import com.glasswave.data.AnimationSpeed
import com.glasswave.data.BeatRimMode
import com.glasswave.data.GlassQuality
import com.glasswave.data.GlassSettings
import com.glasswave.data.SleepTimerPreset
import com.glasswave.data.WallpaperPreset
import com.glasswave.ui.glass.GlassCard
import com.glasswave.ui.glass.GlassCircleButton
import com.glasswave.ui.glass.GlassPillButton
import com.glasswave.ui.glass.GlyphType
import com.glasswave.ui.glass.LiquidGlassSwitch
import com.glasswave.ui.glass.ShuffleGlyph
import com.glasswave.ui.glass.TransportGlyph
import com.glasswave.ui.glass.liquidGlass
import com.glasswave.ui.glass.liquidGlassInteractive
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
    var showLab by rememberSaveable { mutableStateOf(false) }
    var showLabWarning by rememberSaveable { mutableStateOf(false) }
    var dontShowAgain by rememberSaveable { mutableStateOf(false) }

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

    if (showLab) {
        BackHandler { showLab = false }
        ExperimentalLabScreen(
            onBack = { showLab = false },
            backdrop = backdrop,
            quality = quality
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
        Row(
            Modifier.graphicsLayer { clip = false },
            verticalAlignment = Alignment.CenterVertically
        ) {
            GlassCircleButton(
                onClick = onBack,
                backdrop = backdrop,
                quality = quality,
                size = 42.dp
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = Mist,
                    modifier = Modifier.size(22.dp)
                )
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

        GlassCard(
            backdrop = backdrop,
            quality = quality,
            modifier = Modifier.fillMaxWidth(),
            interactive = true,
            onClick = {
                if (GlassSettings.skipExperimentalWarning.value) {
                    showLab = true
                } else {
                    showLabWarning = true
                }
            }
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SlidersGlyph(tint = MistDim)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("Experimental Lab", style = MaterialTheme.typography.titleMedium, color = Mist)
                    Text(
                        "Pitch, beat pulse, glass tuner & sleep timer",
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

    if (showLabWarning) {
        GlassOverlayScrim(
            onDismiss = { showLabWarning = false },
            contentAlignment = Alignment.Center
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(28.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .liquidGlass(backdrop, quality, RoundedCornerShape(28.dp), radius = 24.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {}
                    .padding(20.dp)
            ) {
                Text(
                    "Experimental Lab",
                    style = MaterialTheme.typography.titleLarge,
                    color = Mist
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "Experimental features may cause visual glitches, audio artifacts, or playback instability.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MistDim
                )
                Spacer(Modifier.height(12.dp))
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(CircleShape)
                        .clickable { dontShowAgain = !dontShowAgain }
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(
                                if (dontShowAgain) {
                                    Accent
                                } else {
                                    Color.White.copy(alpha = 0.15f)
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (dontShowAgain) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = Color.Black,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "Don't show again",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Mist
                    )
                }
                Spacer(Modifier.height(16.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Spacer(Modifier.weight(1f))
                    LabPill(
                        text = "Go Back",
                        selected = false,
                        onClick = { showLabWarning = false },
                        backdrop = backdrop,
                        quality = quality,
                        tint = MistDim
                    )
                    LabPill(
                        text = "Enter Lab",
                        selected = true,
                        onClick = {
                            if (dontShowAgain) GlassSettings.setSkipExperimentalWarning(true)
                            showLabWarning = false
                            showLab = true
                        },
                        backdrop = backdrop,
                        quality = quality
                    )
                }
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

    val wallpaper by GlassSettings.wallpaperPreset.collectAsState()

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, top = 48.dp, bottom = 40.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            Modifier.graphicsLayer { clip = false },
            verticalAlignment = Alignment.CenterVertically
        ) {
            GlassCircleButton(
                onClick = onBack,
                backdrop = backdrop,
                quality = quality,
                size = 42.dp
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = Mist,
                    modifier = Modifier.size(22.dp)
                )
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
                        onClick = {
                            onBackgroundModeChange(mode)
                            // A mode choice replaces any active wallpaper preset.
                            GlassSettings.setWallpaperPreset(WallpaperPreset.NONE)
                        }
                    )
                }

                Spacer(Modifier.height(14.dp))
                Text("Wallpapers", style = MaterialTheme.typography.titleMedium, color = Mist)
                Spacer(Modifier.height(8.dp))
                WallpaperPreset.entries
                    .filter { it != WallpaperPreset.NONE }
                    .chunked(3)
                    .forEach { row ->
                        Row(
                            Modifier.graphicsLayer { clip = false },
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            row.forEach { preset ->
                                val active = wallpaper == preset
                                Column(
                                    Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable {
                                            GlassSettings.setWallpaperPreset(preset)
                                            onBackgroundModeChange(BackgroundMode.PLAIN)
                                        }
                                        .padding(4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Box(
                                        Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(16f / 9f)
                                            .clip(RoundedCornerShape(10.dp))
                                            .then(
                                                if (active) {
                                                    Modifier.border(
                                                        2.dp,
                                                        Accent,
                                                        RoundedCornerShape(10.dp)
                                                    )
                                                } else {
                                                    Modifier
                                                }
                                            )
                                    ) {
                                        Image(
                                            painter = painterResource(preset.resId),
                                            contentDescription = preset.label,
                                            modifier = Modifier.fillMaxSize(),
                                            contentScale = ContentScale.Crop
                                        )
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        preset.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (active) Accent else MistDim,
                                        maxLines = 1
                                    )
                                }
                            }
                            repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                        }
                        Spacer(Modifier.height(8.dp))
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

/** Experimental Lab: video mode, pitch, beat pulse, glass tuner and sleep timer. */
@Composable
private fun ExperimentalLabScreen(
    onBack: () -> Unit,
    backdrop: Backdrop,
    quality: GlassQuality
) {
    val context = LocalContext.current
    val videoMode by GlassSettings.experimentalVideoMode.collectAsState()
    val pitchControl by GlassSettings.experimentalPitchControl.collectAsState()
    val beatPulse by GlassSettings.experimentalBeatPulse.collectAsState()
    val sleepPreset by GlassSettings.sleepPreset.collectAsState()
    val showFps by GlassSettings.showFpsOverlay.collectAsState()
    val forceMaxRefresh by GlassSettings.forceMaxRefreshRate.collectAsState()
    val animationSpeed by GlassSettings.animationSpeed.collectAsState()

    var showPlayground by rememberSaveable { mutableStateOf(false) }

    if (showPlayground) {
        PhysicsPlaygroundScreen(
            onBack = { showPlayground = false },
            backdrop = backdrop,
            quality = quality
        )
        return
    }

    var pendingBeatEnable by remember { mutableStateOf(false) }
    val micPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted && pendingBeatEnable) GlassSettings.setExperimentalBeatPulse(true)
        pendingBeatEnable = false
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, top = 48.dp, bottom = 40.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            Modifier.graphicsLayer { clip = false },
            verticalAlignment = Alignment.CenterVertically
        ) {
            GlassCircleButton(
                onClick = onBack,
                backdrop = backdrop,
                quality = quality,
                size = 42.dp
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = Mist,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
        Text("Experimental Lab", style = MaterialTheme.typography.displaySmall, color = Mist)

        GlassCard(backdrop, quality, Modifier.fillMaxWidth(), interactive = false) {
            LabSwitchRow(
                title = "MP4 / Video Support",
                subtitle = "Adds a separate Videos tab for MP4s without touching your Songs",
                checked = videoMode,
                onCheckedChange = GlassSettings::setExperimentalVideoMode,
                backdrop = backdrop,
                quality = quality
            )
        }

        GlassCard(backdrop, quality, Modifier.fillMaxWidth(), interactive = false) {
            LabSwitchRow(
                title = "Tempo & Pitch Shifter",
                subtitle = "Slowed / Nightcore modes in the Playback Speed card",
                checked = pitchControl,
                onCheckedChange = GlassSettings::setExperimentalPitchControl,
                backdrop = backdrop,
                quality = quality
            )
        }

        GlassCard(backdrop, quality, Modifier.fillMaxWidth(), interactive = false) {
            LabSwitchRow(
                title = "Beat-Reactive Rim Pulse",
                subtitle = "Pulses the glass rim with the bass (microphone access required)",
                checked = beatPulse,
                onCheckedChange = { enable ->
                    if (enable) {
                        val granted = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.RECORD_AUDIO
                        ) == PackageManager.PERMISSION_GRANTED
                        if (granted) {
                            GlassSettings.setExperimentalBeatPulse(true)
                        } else {
                            pendingBeatEnable = true
                            micPermission.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    } else {
                        GlassSettings.setExperimentalBeatPulse(false)
                    }
                },
                backdrop = backdrop,
                quality = quality
            )
        }

        GlassCard(
            backdrop = backdrop,
            quality = quality,
            modifier = Modifier.fillMaxWidth(),
            interactive = true,
            onClick = { showPlayground = true }
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SlidersGlyph(tint = MistDim)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        "Button & Physics Playground",
                        style = MaterialTheme.typography.titleMedium,
                        color = Mist
                    )
                    Text(
                        "Tune refraction and springs, then drag every button style",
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
                Text("Animation Speed", style = MaterialTheme.typography.titleMedium, color = Mist)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Fast keeps snappy responses; Relaxed adds a slower, silkier glide and soft settle.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MistDim
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    Modifier.graphicsLayer { clip = false },
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AnimationSpeed.entries.forEach { speed ->
                        LabPill(
                            text = speed.label,
                            selected = animationSpeed == speed,
                            onClick = { GlassSettings.setAnimationSpeed(speed) },
                            backdrop = backdrop,
                            quality = quality,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        GlassCard(backdrop, quality, Modifier.fillMaxWidth(), interactive = false) {
            LabSwitchRow(
                title = "Unlock Max Refresh Rate (120Hz)",
                subtitle = "Override Android's 90Hz media cap and request the display's highest refresh rate.",
                checked = forceMaxRefresh,
                onCheckedChange = GlassSettings::setForceMaxRefreshRate,
                backdrop = backdrop,
                quality = quality
            )
        }

        GlassCard(backdrop, quality, Modifier.fillMaxWidth(), interactive = false) {
            LabSwitchRow(
                title = "Show FPS Overlay",
                subtitle = "Display real-time frame rate and frame time in the corner.",
                checked = showFps,
                onCheckedChange = GlassSettings::setShowFpsOverlay,
                backdrop = backdrop,
                quality = quality
            )
        }

        GlassCard(backdrop, quality, Modifier.fillMaxWidth(), interactive = false) {
            Column {
                Text("Sleep Timer", style = MaterialTheme.typography.titleMedium, color = Mist)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Fades out over the final 10 seconds.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MistDim
                )
                Spacer(Modifier.height(10.dp))
                SleepTimerPreset.entries.chunked(3).forEachIndexed { rowIndex, row ->
                    if (rowIndex > 0) Spacer(Modifier.height(8.dp))
                    Row(
                        Modifier.graphicsLayer { clip = false },
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        row.forEach { preset ->
                            LabPill(
                                text = preset.label,
                                selected = sleepPreset == preset,
                                onClick = { GlassSettings.setSleepTimer(preset) },
                                backdrop = backdrop,
                                quality = quality
                            )
                        }
                    }
                }
            }
        }

        GlassCard(backdrop, quality, Modifier.fillMaxWidth(), interactive = false) {
            Column {
                Text("Experimental Warning", style = MaterialTheme.typography.titleMedium, color = Mist)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Show the warning dialog again when opening Experimental Lab",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MistDim
                )
                Spacer(Modifier.height(10.dp))
                GlassPillButton(
                    onClick = { GlassSettings.setSkipExperimentalWarning(false) },
                    backdrop = backdrop,
                    quality = quality
                ) {
                    Text(
                        "Reset Warning",
                        style = MaterialTheme.typography.labelSmall,
                        color = Accent
                    )
                }
            }
        }
    }
}

@Composable
private fun LabSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    backdrop: Backdrop,
    quality: GlassQuality
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = Mist)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MistDim)
        }
        Spacer(Modifier.width(12.dp))
        LiquidGlassSwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun LabPill(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    backdrop: Backdrop,
    quality: GlassQuality,
    modifier: Modifier = Modifier,
    tint: Color = if (selected) Accent else MistDim
) {
    GlassPillButton(
        onClick = onClick,
        backdrop = backdrop,
        quality = quality,
        modifier = modifier,
        selected = selected,
        radius = 12.dp,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Text(
            text,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 13.5.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
            ),
            color = when {
                selected -> if (GlassTheme.isDark) Color(0xFF60A5FA) else Color(0xFF2563EB)
                else -> tint
            },
            maxLines = 1,
            softWrap = false
        )
    }
}

/** Slim expanding glass scrubber used by the tuner. */
@Composable
private fun LabSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    format: (Float) -> String,
    onValueChange: (Float) -> Unit
) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                label,
                style = MaterialTheme.typography.bodyMedium,
                color = Mist,
                modifier = Modifier.weight(1f)
            )
            Text(format(value), style = MaterialTheme.typography.labelSmall, color = MistDim)
        }
        Spacer(Modifier.height(6.dp))
        var dragging by remember { mutableStateOf(false) }
        val barHeight by animateDpAsState(
            targetValue = if (dragging) 13.dp else 6.dp,
            animationSpec = spring(0.65f, 400f),
            label = "labBarHeight"
        )
        val fraction = ((value - range.start) / (range.endInclusive - range.start))
            .coerceIn(0f, 1f)
        Box(
            Modifier
                .fillMaxWidth()
                .height(28.dp)
                .pointerInput(range) {
                    awaitEachGesture {
                        val down = awaitFirstDown(
                            requireUnconsumed = false,
                            pass = PointerEventPass.Initial
                        )
                        dragging = true
                        val width = size.width.toFloat().coerceAtLeast(1f)
                        fun update(x: Float) {
                            val f = (x / width).coerceIn(0f, 1f)
                            onValueChange(range.start + f * (range.endInclusive - range.start))
                        }
                        update(down.position.x)
                        var change = down
                        while (change.pressed) {
                            val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                            val next = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (next.pressed) {
                                next.consume()
                                update(next.position.x)
                            }
                            change = next
                        }
                        dragging = false
                    }
                },
            contentAlignment = Alignment.CenterStart
        ) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(barHeight)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.18f))
            )
            Box(
                Modifier
                    .fillMaxWidth(fraction)
                    .height(barHeight)
                    .clip(CircleShape)
                    .background(Accent)
            )
        }
    }
}

/** Dedicated, unclipped stage for tuning and feeling the glass physics. */
@Composable
private fun PhysicsPlaygroundScreen(
    onBack: () -> Unit,
    backdrop: Backdrop,
    quality: GlassQuality
) {
    val refraction by GlassSettings.glassRefractionHeight.collectAsState()
    val chromatic by GlassSettings.glassChromaticAmount.collectAsState()
    val springDamping by GlassSettings.glassSpringDamping.collectAsState()
    val dragResistance by GlassSettings.glassDragResistance.collectAsState()
    val pressScale by GlassSettings.glassPressScale.collectAsState()

    var playOn by remember { mutableStateOf(true) }
    var heartOn by remember { mutableStateOf(false) }
    var shuffleOn by remember { mutableStateOf(true) }
    var speedChip by remember { mutableStateOf(false) }
    var sleepChip by remember { mutableStateOf(false) }
    var nightcoreChip by remember { mutableStateOf(false) }
    var switchOn by remember { mutableStateOf(true) }

    BackHandler { onBack() }

    Column(
        Modifier
            .fillMaxSize()
            .padding(start = 20.dp, end = 20.dp, top = 48.dp, bottom = 20.dp)
    ) {
        Row(
            Modifier.graphicsLayer { clip = false },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            GlassCircleButton(
                onClick = onBack,
                backdrop = backdrop,
                quality = quality,
                size = 42.dp
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = Mist,
                    modifier = Modifier.size(22.dp)
                )
            }
            Text(
                "Physics Playground",
                style = MaterialTheme.typography.displaySmall,
                color = Mist
            )
        }

        Spacer(Modifier.height(8.dp))

        Column(Modifier.graphicsLayer { clip = false }) {
            LabSlider("Refraction Height", refraction, 4f..24f, { "%.0fdp".format(it) }) {
                GlassSettings.setGlassRefractionHeight(it)
            }
            LabSlider("Chromatic Aberration", chromatic, 0f..1.5f, { "%.2f".format(it) }) {
                GlassSettings.setGlassChromaticAmount(it)
            }
            LabSlider("Spring Bounciness", springDamping, 0.45f..0.85f, { "%.2f".format(it) }) {
                GlassSettings.setGlassSpringDamping(it)
            }
            LabSlider("Drag Resistance", dragResistance, 0.20f..0.75f, { "%.2f".format(it) }) {
                GlassSettings.setGlassDragResistance(it)
            }
            LabSlider("Press Scale", pressScale, 0.85f..0.98f, { "%.2f".format(it) }) {
                GlassSettings.setGlassPressScale(it)
            }
            GlassPillButton(
                onClick = { GlassSettings.resetGlassTuner() },
                backdrop = backdrop,
                quality = quality
            ) {
                Text(
                    "Reset Defaults",
                    style = MaterialTheme.typography.labelSmall,
                    color = Accent
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        // Open, unclipped stage: every style can be dragged without scroll conflicts.
        Box(
            Modifier
                .fillMaxWidth()
                .weight(1f)
                .graphicsLayer { clip = false },
            contentAlignment = Alignment.Center
        ) {
            Column(
                Modifier.graphicsLayer { clip = false },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    Modifier.graphicsLayer { clip = false },
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GlassCircleButton(
                        onClick = { playOn = !playOn },
                        backdrop = backdrop,
                        quality = quality
                    ) {
                        TransportGlyph(
                            if (playOn) GlyphType.Pause else GlyphType.Play,
                            if (playOn) Accent else MistDim,
                            size = 20
                        )
                    }
                    GlassCircleButton(
                        onClick = { heartOn = !heartOn },
                        backdrop = backdrop,
                        quality = quality
                    ) {
                        Icon(
                            imageVector = if (heartOn) {
                                Icons.Rounded.Favorite
                            } else {
                                Icons.Rounded.FavoriteBorder
                            },
                            contentDescription = "Like",
                            tint = if (heartOn) Accent else MistDim,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    GlassCircleButton(
                        onClick = { shuffleOn = !shuffleOn },
                        backdrop = backdrop,
                        quality = quality
                    ) {
                        ShuffleGlyph(tint = if (shuffleOn) Accent else MistDim, size = 20)
                    }
                }

                Row(
                    Modifier.graphicsLayer { clip = false },
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LabPill("0.75x", speedChip, { speedChip = !speedChip }, backdrop, quality)
                    LabPill("1x", !speedChip, { speedChip = false }, backdrop, quality)
                    LabPill("30m", sleepChip, { sleepChip = !sleepChip }, backdrop, quality)
                    LabPill(
                        "Nightcore",
                        nightcoreChip,
                        { nightcoreChip = !nightcoreChip },
                        backdrop,
                        quality
                    )
                }

                Row(
                    Modifier.graphicsLayer { clip = false },
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LabPill("Bounce Me", false, {}, backdrop, quality)
                    LabPill("Spring Test", false, {}, backdrop, quality)
                }

                LiquidGlassSwitch(checked = switchOn, onCheckedChange = { switchOn = it })
            }
        }
    }
}
