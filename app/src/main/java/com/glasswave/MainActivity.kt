package com.glasswave

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import com.glasswave.data.GlassSettings
import com.glasswave.playback.AudioEffects
import com.glasswave.playback.PlaybackActions
import com.glasswave.playback.PlaybackConnection
import com.glasswave.playback.rememberNowPlaying
import com.glasswave.ui.LibraryViewModel
import com.glasswave.ui.screens.EqSheet
import com.glasswave.ui.screens.LibraryScreen
import com.glasswave.ui.screens.MiniPlayer
import com.glasswave.ui.screens.NowPlayingScreen
import com.glasswave.ui.screens.SettingsScreen
import com.glasswave.ui.theme.GlassWaveTheme
import com.glasswave.ui.theme.Ink
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            GlassWaveTheme { GlassWaveRoot() }
        }
    }
}

private enum class Destination { Library, NowPlaying, Settings }

@Composable
private fun GlassWaveRoot() {
    val context = LocalContext.current
    val library: LibraryViewModel = viewModel()
    val libraryState by library.state.collectAsState()
    val controller by PlaybackConnection.controller.collectAsState()
    val nowPlaying = rememberNowPlaying(controller)
    val quality by GlassSettings.quality.collectAsState()
    val effects by AudioEffects.state.collectAsState()

    var destination by remember { mutableStateOf(Destination.Library) }
    var showEq by remember { mutableStateOf(false) }

    val backdrop = rememberLayerBackdrop()
    val libraryBackdrop = rememberLayerBackdrop()
    val screenBackdrop = rememberLayerBackdrop()

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> if (granted) library.scan() }

    fun ensurePermissionAndScan() {
        val permission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_AUDIO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }
        val granted = ContextCompat.checkSelfPermission(context, permission) ==
            PackageManager.PERMISSION_GRANTED
        if (granted) library.scan() else permissionLauncher.launch(permission)
    }

    LaunchedEffect(Unit) { ensurePermissionAndScan() }

    Box(Modifier.fillMaxSize().background(Ink)) {
        // High-contrast color orbs and light streaks so lens refraction and chromatic dispersion show clearly
        Box(
            Modifier
                .fillMaxSize()
                .layerBackdrop(backdrop)
        ) {
            Canvas(Modifier.fillMaxSize()) {
                drawRect(
                    Brush.verticalGradient(
                        listOf(Color(0xFF0E1B33), Color(0xFF090D18), Ink)
                    )
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF38BDF8).copy(alpha = 0.55f), Color.Transparent),
                        center = Offset(size.width * 0.22f, size.height * 0.20f),
                        radius = size.width * 0.65f
                    ),
                    radius = size.width * 0.65f,
                    center = Offset(size.width * 0.22f, size.height * 0.20f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFA855F7).copy(alpha = 0.50f), Color.Transparent),
                        center = Offset(size.width * 0.82f, size.height * 0.48f),
                        radius = size.width * 0.70f
                    ),
                    radius = size.width * 0.70f,
                    center = Offset(size.width * 0.82f, size.height * 0.48f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFF43F5E).copy(alpha = 0.42f), Color.Transparent),
                        center = Offset(size.width * 0.28f, size.height * 0.82f),
                        radius = size.width * 0.68f
                    ),
                    radius = size.width * 0.68f,
                    center = Offset(size.width * 0.28f, size.height * 0.82f)
                )
                drawLine(
                    brush = Brush.linearGradient(
                        listOf(Color.Transparent, Color.White.copy(alpha = 0.26f), Color.Transparent)
                    ),
                    start = Offset(0f, size.height * 0.32f),
                    end = Offset(size.width, size.height * 0.16f),
                    strokeWidth = 36f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    brush = Brush.linearGradient(
                        listOf(Color.Transparent, Color(0xFF7DD3FC).copy(alpha = 0.28f), Color.Transparent)
                    ),
                    start = Offset(0f, size.height * 0.88f),
                    end = Offset(size.width, size.height * 0.70f),
                    strokeWidth = 44f,
                    cap = StrokeCap.Round
                )
            }
        }

        Box(
            Modifier
                .fillMaxSize()
                .layerBackdrop(screenBackdrop)
        ) {
            when (destination) {
                Destination.Library -> Box(
                    Modifier
                        .fillMaxSize()
                        .layerBackdrop(libraryBackdrop)
                ) {
                    LibraryScreen(
                        state = libraryState,
                        backdrop = backdrop,
                        quality = quality,
                        onQueryChange = library::setQuery,
                        onScan = { ensurePermissionAndScan() },
                        onPlay = { tracks, index -> PlaybackActions.play(controller, tracks, index) },
                        onOpenSettings = { destination = Destination.Settings }
                    )
                }
                Destination.NowPlaying -> NowPlayingScreen(
                    state = nowPlaying,
                    backdrop = backdrop,
                    quality = quality,
                    onTogglePlay = { togglePlay(controller) },
                    onNext = { controller?.seekToNextMediaItem() },
                    onPrevious = { controller?.seekToPreviousMediaItem() },
                    onSeek = { fraction ->
                        val duration = controller?.duration ?: 0L
                        if (duration > 0) controller?.seekTo((duration * fraction).toLong())
                    },
                    onToggleShuffle = {
                        controller?.shuffleModeEnabled = !(controller?.shuffleModeEnabled ?: false)
                    },
                    onCycleRepeat = { cycleRepeat(controller) },
                    onOpenEq = { showEq = true },
                    onCollapse = { destination = Destination.Library }
                )
                Destination.Settings -> SettingsScreen(
                    quality = quality,
                    onQualityChange = GlassSettings::setQuality,
                    onScan = { ensurePermissionAndScan() },
                    onBack = { destination = Destination.Library },
                    backdrop = backdrop
                )
            }
        }

        if (destination == Destination.Library) {
            MiniPlayer(
                state = nowPlaying,
                backdrop = libraryBackdrop,
                quality = quality,
                onExpand = { destination = Destination.NowPlaying },
                onTogglePlay = { togglePlay(controller) },
                onNext = { controller?.seekToNextMediaItem() },
                onSeek = { fraction ->
                    val duration = controller?.duration ?: 0L
                    if (duration > 0) controller?.seekTo((duration * fraction).toLong())
                },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 16.dp, vertical = 24.dp)
            )
        }

        if (showEq) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.45f)),
                contentAlignment = Alignment.BottomCenter
            ) {
                EqSheet(
                    effects = effects,
                    backdrop = screenBackdrop,
                    quality = quality,
                    onDismiss = { showEq = false }
                )
            }
        }
    }

    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context, Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}

private fun togglePlay(controller: MediaController?) {
    when {
        controller == null -> Unit
        controller.isPlaying -> controller.pause()
        controller.playbackState == Player.STATE_IDLE -> {
            controller.prepare()
            controller.play()
        }
        else -> controller.play()
    }
}

private fun cycleRepeat(controller: MediaController?) {
    val current = controller?.repeatMode ?: Player.REPEAT_MODE_OFF
    controller?.repeatMode = when (current) {
        Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
        Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
        else -> Player.REPEAT_MODE_OFF
    }
}
