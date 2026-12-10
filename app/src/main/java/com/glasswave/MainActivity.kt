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
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import com.glasswave.playback.rememberNowPlayingState
import com.glasswave.ui.LibraryViewModel
import com.glasswave.ui.screens.EqSheet
import com.glasswave.ui.screens.LibraryScreen
import com.glasswave.ui.screens.MiniPlayer
import com.glasswave.ui.screens.NowPlayingScreen
import com.glasswave.ui.screens.SettingsScreen
import androidx.compose.runtime.State
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.draw.blur
import com.glasswave.playback.NowPlayingState
import com.glasswave.ui.screens.GlassSearchField
import com.glasswave.ui.glass.SongArtwork
import com.glasswave.ui.glass.SearchGlyph
import com.glasswave.ui.glass.LiquidButton
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import com.glasswave.ui.theme.Mist
import androidx.compose.foundation.layout.Row
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.expandVertically
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.spring
import androidx.compose.animation.AnimatedVisibility
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.glasswave.ui.theme.GlassWaveTheme
import com.glasswave.ui.theme.Accent
import com.glasswave.ui.theme.AccentDeep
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
    val nowPlaying = rememberNowPlayingState(controller)
    val quality by GlassSettings.quality.collectAsState()
    val effects by AudioEffects.state.collectAsState()

    var destination by remember { mutableStateOf(Destination.Library) }
    var showEq by remember { mutableStateOf(false) }
    var searching by rememberSaveable { mutableStateOf(false) }

    val backdrop = rememberLayerBackdrop()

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
        // Everything drawn into this layer is what the glass surfaces sample.
        AppBackground(
            nowPlaying = nowPlaying,
            backdrop = backdrop
        )

        when (destination) {
            Destination.Library -> LibraryScreen(
                state = libraryState,
                backdrop = backdrop,
                quality = quality,
                onScan = { ensurePermissionAndScan() },
                onPlay = { tracks, index -> PlaybackActions.play(controller, tracks, index) },
                onOpenSettings = { destination = Destination.Settings },
                onCreatePlaylist = { name -> library.createPlaylist(name) },
                onAddToPlaylist = { playlistId, trackId ->
                    library.addToPlaylist(playlistId, trackId)
                },
                onDeletePlaylist = { playlistId -> library.deletePlaylist(playlistId) }
            )
            Destination.NowPlaying -> NowPlayingScreen(
                nowPlaying = nowPlaying,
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

        if (destination == Destination.Library) {
            // Bottom bar: mini player pill + a separate round search button. Search is here
            // rather than in the header so it is reachable one-handed, and the floating input
            // opens directly above both.
            Column(
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .imePadding()
                    .padding(start = 16.dp, end = 16.dp, bottom = 22.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AnimatedVisibility(
                    visible = searching,
                    enter = fadeIn(animationSpec = tween(140)) + expandVertically(
                        animationSpec = spring(dampingRatio = 0.9f, stiffness = 620f),
                        expandFrom = Alignment.Bottom
                    ),
                    exit = fadeOut(animationSpec = tween(110)) + shrinkVertically(
                        animationSpec = spring(dampingRatio = 0.95f, stiffness = 700f),
                        shrinkTowards = Alignment.Bottom
                    )
                ) {
                    GlassSearchField(
                        query = libraryState.query,
                        onQueryChange = library::setQuery,
                        backdrop = backdrop,
                        quality = quality
                    )
                }

                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val hasItem = nowPlaying.value.hasItem
                    if (hasItem) {
                        MiniPlayer(
                            nowPlaying = nowPlaying,
                            backdrop = backdrop,
                            quality = quality,
                            onExpand = { destination = Destination.NowPlaying },
                            onTogglePlay = { togglePlay(controller) },
                            onNext = { controller?.seekToNextMediaItem() },
                            onSeek = { fraction ->
                                val duration = controller?.duration ?: 0L
                                if (duration > 0) controller?.seekTo((duration * fraction).toLong())
                            },
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        Spacer(Modifier.weight(1f))
                    }

                    LiquidButton(
                        backdrop = backdrop,
                        quality = quality,
                        size = 58.dp,
                        onClick = {
                            searching = !searching
                            if (!searching) library.setQuery("")
                        }
                    ) {
                        SearchGlyph(if (searching) Accent else Mist, size = 22)
                    }
                }
            }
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
                    backdrop = backdrop,
                    quality = quality,
                    onDismiss = { showEq = false }
                )
            }
        }
    }

    // Ask for the media-notification permission on Android 13+ so the background
    // playback notification is visible; harmless to skip if already granted.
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

/**
 * The app's backdrop, and the reason the glass looks like glass.
 *
 * Glass needs colour and structure behind it. Over a near-black gradient the refraction is
 * almost invisible, so when a track is playing its cover is used - blurred and scrimmed -
 * exactly like the reference player. Reading the player state *inside* this composable keeps
 * the twice-a-second position updates from re-composing the library list.
 */
@Composable
private fun AppBackground(
    nowPlaying: State<NowPlayingState>,
    backdrop: LayerBackdrop
) {
    val state = nowPlaying.value

    Box(
        Modifier
            .fillMaxSize()
            .layerBackdrop(backdrop)
    ) {
        // Static base, always present.
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(Color(0xFF1D3A5F), Color(0xFF0B1120), Ink),
                        radius = 1400f
                    )
                )
        )

        if (state.hasItem) {
            // The same composable the rows use, so a track without embedded art still fills
            // the screen with its own gradient instead of leaving the glass over black.
            // Blurred just enough that text stays readable and the lens still has structure.
            SongArtwork(
                trackId = state.trackId,
                uri = state.artworkUri,
                label = state.title,
                modifier = Modifier
                    .fillMaxSize()
                    .blur(24.dp),
                contentScale = ContentScale.Crop,
                maxPx = 512,
                showNote = false
            )
            // Scrim: legibility without washing the colour out - the colour is what the
            // glass refracts.
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Ink.copy(alpha = 0.42f),
                                Ink.copy(alpha = 0.74f)
                            )
                        )
                    )
            )
        }

        // Soft colour blobs: extra structure for the lens edges to bend.
        Box(
            Modifier
                .offset(x = (-90).dp, y = 60.dp)
                .size(380.dp)
                .background(
                    Brush.radialGradient(
                        listOf(Accent.copy(alpha = if (state.hasItem) 0.18f else 0.45f), Color.Transparent)
                    ),
                    CircleShape
                )
        )
        Box(
            Modifier
                .offset(x = 150.dp, y = 380.dp)
                .size(460.dp)
                .background(
                    Brush.radialGradient(
                        listOf(AccentDeep.copy(alpha = if (state.hasItem) 0.16f else 0.35f), Color.Transparent)
                    ),
                    CircleShape
                )
        )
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
