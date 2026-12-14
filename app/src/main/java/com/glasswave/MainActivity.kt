package com.glasswave

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.OpenableColumns
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.zIndex
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.media3.common.Player
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackParameters
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaController
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.glasswave.data.BackgroundMode
import com.glasswave.data.AnimationSpeed
import com.glasswave.data.GlassQuality
import com.glasswave.data.GlassSettings
import com.glasswave.data.SleepTimerPreset
import com.glasswave.data.Track
import com.glasswave.data.WallpaperPreset
import com.glasswave.playback.AudioEffects
import com.glasswave.playback.PlaybackActions
import com.glasswave.playback.PlaybackConnection
import com.glasswave.playback.rememberNowPlayingState
import com.glasswave.playback.rememberPlaybackPosition
import com.glasswave.playback.rememberQueue
import com.glasswave.ui.LibraryViewModel
import com.glasswave.ui.ResolvedPlaylist
import com.glasswave.ui.glass.GlassPhysics
import com.glasswave.ui.glass.LocalGlassPhysics
import com.glasswave.ui.glass.LocalGlassQuality
import com.glasswave.ui.glass.LocalAnimationSpeed
import com.glasswave.ui.glass.liquidGlass
import com.glasswave.ui.screens.EqSheet
import com.glasswave.ui.screens.LibraryScreen
import com.glasswave.ui.screens.MiniPlayer
import com.glasswave.ui.screens.NowPlayingScreen
import com.glasswave.ui.screens.SettingsScreen
import com.glasswave.ui.screens.AddToPlaylistOverlay
import com.glasswave.ui.screens.DeletePlaylistDialog
import com.glasswave.ui.screens.SongMenuOverlay
import com.glasswave.ui.screens.SongMenuTarget
import com.glasswave.ui.screens.QueueOverlay
import com.glasswave.ui.screens.WelcomeScreen
import androidx.compose.runtime.State
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.draw.blur
import com.glasswave.playback.NowPlayingState
import com.glasswave.ui.glass.SongArtwork
import com.glasswave.ui.glass.VideoThumbnail
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.glasswave.ui.theme.GlassWaveTheme
import com.glasswave.ui.theme.Accent
import com.glasswave.ui.theme.AccentDeep
import com.glasswave.ui.theme.GlassTheme
import com.glasswave.ui.theme.Ink
import com.glasswave.widget.GlassWaveWidgetProvider
import com.glasswave.widget.WidgetSnapshot
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged

/** A file opened from another app via ACTION_VIEW. */
data class ExternalOpen(val uri: Uri, val mimeType: String?)

class MainActivity : ComponentActivity() {

    private val pendingOpen = mutableStateOf<ExternalOpen?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleViewIntent(intent)
        setContent {
            val isDark by GlassSettings.isDarkTheme.collectAsState()
            GlassWaveTheme(darkTheme = isDark) {
                GlassWaveRoot(pendingOpen = pendingOpen)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleViewIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        // Re-apply after returning from background so the mode stays active.
        applyRefreshRateOverride(this, GlassSettings.forceMaxRefreshRate.value)
    }

    private fun handleViewIntent(intent: Intent?) {
        if (intent?.action != Intent.ACTION_VIEW) return
        val uri = intent.data ?: return
        pendingOpen.value = ExternalOpen(uri, intent.type)
    }
}

private enum class Destination { Welcome, Library, NowPlaying, Settings }

@Composable
private fun GlassWaveRoot(pendingOpen: MutableState<ExternalOpen?>) {
    val context = LocalContext.current
    val library: LibraryViewModel = viewModel()
    val libraryState by library.state.collectAsState()
    val controller by PlaybackConnection.controller.collectAsState()
    val nowPlaying = rememberNowPlayingState(controller)
    // 100ms position ticks live here, isolated from the now-playing state above.
    val positionMs = rememberPlaybackPosition(controller)
    // Up Next mirror of ExoPlayer's playlist order.
    val queueState by rememberQueue(controller)
    val quality by GlassSettings.quality.collectAsState()
    val welcomeSeen by GlassSettings.welcomeSeen.collectAsState()
    val isDarkTheme by GlassSettings.isDarkTheme.collectAsState()
    val backgroundMode by GlassSettings.backgroundMode.collectAsState()
    val customBgUri by GlassSettings.customBgUri.collectAsState()
    val customBgIsVideo by GlassSettings.customBgIsVideo.collectAsState()
    val blurCustomBg by GlassSettings.blurCustomBg.collectAsState()
    val doubleTapSeek by GlassSettings.doubleTapSeek.collectAsState()
    val experimentalVideoMode by GlassSettings.experimentalVideoMode.collectAsState()
    val videoUris by GlassSettings.videoUris.collectAsState()
    val playbackSpeed by GlassSettings.playbackSpeed.collectAsState()
    val showSongSpeedControl by GlassSettings.showSongSpeedControl.collectAsState()
    val experimentalPitchControl by GlassSettings.experimentalPitchControl.collectAsState()
    val playbackPitch by GlassSettings.playbackPitch.collectAsState()
    val linkSpeedPitch by GlassSettings.linkSpeedPitch.collectAsState()
    val sleepPreset by GlassSettings.sleepPreset.collectAsState()
    val sleepDeadline by GlassSettings.sleepDeadline.collectAsState()
    val beatPulseEnabled by GlassSettings.experimentalBeatPulse.collectAsState()
    val showFpsOverlay by GlassSettings.showFpsOverlay.collectAsState()
    val forceMaxRefreshRate by GlassSettings.forceMaxRefreshRate.collectAsState()
    val animationSpeed by GlassSettings.animationSpeed.collectAsState()
    val wallpaperPreset by GlassSettings.wallpaperPreset.collectAsState()
    val glassRefraction by GlassSettings.glassRefractionHeight.collectAsState()
    val glassChromatic by GlassSettings.glassChromaticAmount.collectAsState()
    val glassSpring by GlassSettings.glassSpringDamping.collectAsState()
    val glassDrag by GlassSettings.glassDragResistance.collectAsState()
    val glassPress by GlassSettings.glassPressScale.collectAsState()
    val effects by AudioEffects.state.collectAsState()

    // First launch opens the welcome screen; afterwards the library is the home.
    var destination by remember {
        mutableStateOf(if (welcomeSeen) Destination.Library else Destination.Welcome)
    }
    // Hoisted so an external MP4 opens in Video mode and an external song in Audio mode.
    var videoPlayAsAudio by remember { mutableStateOf(false) }

    // Modal overlays are hosted at the root so they always sit above the mini-player.
    var addTarget by remember { mutableStateOf<Track?>(null) }
    var deleteTarget by remember { mutableStateOf<ResolvedPlaylist?>(null) }
    var songMenuTarget by remember { mutableStateOf<SongMenuTarget?>(null) }
    var showQueue by remember { mutableStateOf(false) }

    val backdrop = rememberLayerBackdrop()
    // The library's scrolling content layer: the floating tab bar and the mini-player
    // both sample it, so album covers refract through them live.
    val libraryBackdrop = rememberLayerBackdrop()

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

    // Refresh-rate override: highest mode for the current resolution, or cleared.
    var maxRefreshRate by remember { mutableStateOf(0f) }
    LaunchedEffect(forceMaxRefreshRate) {
        maxRefreshRate = applyRefreshRateOverride(context, forceMaxRefreshRate)
    }

    // Dark status-bar icons on the light theme so the clock/battery stay readable.
    val hostActivity = context as? Activity
    LaunchedEffect(isDarkTheme, hostActivity) {
        val window = hostActivity?.window ?: return@LaunchedEffect
        WindowCompat.getInsetsController(window, window.decorView)
            .isAppearanceLightStatusBars = !isDarkTheme
    }

    // Keep the home-screen widget in sync with the active track and play state.
    LaunchedEffect(Unit) {
        snapshotFlow {
            val s = nowPlaying.value
            WidgetSnapshot(s.title, s.artist, s.playWhenReady, s.artworkUri)
        }
            .distinctUntilChanged()
            .collect { widget ->
                GlassWaveWidgetProvider.updateAllWidgets(
                    context,
                    widget.title,
                    widget.artist,
                    widget.isPlaying,
                    widget.artworkUri
                )
            }
    }

    // Files handed over by other apps via "Open with GlassWave".
    val externalOpen by pendingOpen
    LaunchedEffect(externalOpen, controller) {
        val open = externalOpen ?: return@LaunchedEffect
        val c = controller ?: return@LaunchedEffect
        val resolved = resolveExternalMedia(context, open.uri, open.mimeType)
        c.setMediaItem(resolved.mediaItem)
        c.prepare()
        c.play()
        videoPlayAsAudio = !resolved.isVideo
        destination = Destination.NowPlaying
        pendingOpen.value = null
    }

    // Speed applies to songs and videos; songs fall back to 1x when their control is off.
    LaunchedEffect(
        controller,
        playbackSpeed,
        showSongSpeedControl,
        experimentalPitchControl,
        playbackPitch
    ) {
        controller?.let { c ->
            val isVideo = c.currentMediaItem?.mediaId?.startsWith("video:") == true
            val speed = if (!isVideo && !showSongSpeedControl) 1.0f else playbackSpeed
            val pitch = if (experimentalPitchControl) playbackPitch else 1.0f
            c.setPlaybackParameters(PlaybackParameters(speed, pitch))
        }
    }

    // Sleep timer: fade the final 10 seconds, then pause and restore volume.
    // End of Track stays armed even while paused or before playback starts, and only
    // fires once the armed track actually finishes (natural end, loop or skip).
    LaunchedEffect(sleepPreset, sleepDeadline, controller) {
        if (sleepPreset == SleepTimerPreset.OFF) return@LaunchedEffect
        val player = controller ?: return@LaunchedEffect
        val armedIndex = player.currentMediaItemIndex
        var lastPosition = player.currentPosition

        while (true) {
            if (sleepPreset == SleepTimerPreset.END_OF_TRACK) {
                val position = player.currentPosition
                val finished = position + 500L < lastPosition ||
                    player.currentMediaItemIndex != armedIndex
                lastPosition = position
                if (finished) {
                    player.pause()
                    player.volume = 1f
                    GlassSettings.setSleepTimer(SleepTimerPreset.OFF)
                    break
                }
                val duration = player.duration
                if (duration <= 0L) {
                    // Not prepared yet: stay armed instead of firing immediately.
                    delay(200L)
                    continue
                }
                val remaining = (duration - position).coerceAtLeast(0L)
                player.volume = if (remaining <= 10_000L && player.isPlaying) {
                    (remaining / 10_000f).coerceIn(0f, 1f)
                } else {
                    1f
                }
                delay(200L)
            } else {
                val remaining = sleepDeadline - System.currentTimeMillis()
                if (remaining <= 0L) {
                    player.pause()
                    player.volume = 1f
                    GlassSettings.setSleepTimer(SleepTimerPreset.OFF)
                    break
                }
                player.volume = if (remaining <= 10_000L) {
                    (remaining / 10_000f).coerceIn(0f, 1f)
                } else {
                    1f
                }
                delay(200L)
            }
        }
    }

    DisposableEffect(controller) {
        val listener = object : Player.Listener {
            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                val c = controller ?: return
                val isVideo = mediaItem?.mediaId?.startsWith("video:") == true
                val speed = if (!isVideo && !GlassSettings.showSongSpeedControl.value) {
                    1.0f
                } else {
                    GlassSettings.playbackSpeed.value
                }
                val pitch = if (GlassSettings.experimentalPitchControl.value) {
                    GlassSettings.playbackPitch.value
                } else {
                    1.0f
                }
                c.setPlaybackParameters(PlaybackParameters(speed, pitch))
            }
        }
        controller?.addListener(listener)
        onDispose { controller?.removeListener(listener) }
    }

    CompositionLocalProvider(
        LocalGlassQuality provides quality,
        LocalGlassPhysics provides GlassPhysics(
            refractionHeight = glassRefraction,
            chromaticAberration = glassChromatic,
            springDampingRatio = glassSpring,
            dragResistance = glassDrag,
            pressScale = glassPress
        ),
        LocalAnimationSpeed provides animationSpeed
    ) {
        Box(Modifier.fillMaxSize().background(Ink)) {
            // Everything drawn into this layer is what the glass surfaces sample.
            AppBackground(
                nowPlaying = nowPlaying,
                backgroundMode = backgroundMode,
                customBgUri = customBgUri,
                customBgIsVideo = customBgIsVideo,
                blurCustomBg = blurCustomBg,
                wallpaperPreset = wallpaperPreset,
                backdrop = backdrop
            )

            Crossfade(
                targetState = destination,
                modifier = Modifier.fillMaxSize(),
                animationSpec = if (animationSpeed == AnimationSpeed.RELAXED) {
                    tween(
                        durationMillis = 528,
                        easing = CubicBezierEasing(0.22f, 1.0f, 0.36f, 1.0f)
                    )
                } else {
                    tween(320)
                },
                label = "destination"
            ) { dest ->
                when (dest) {
                    Destination.Welcome -> WelcomeScreen(
                        quality = quality,
                        onQualityChange = GlassSettings::setQuality,
                        isDark = isDarkTheme,
                        onThemeChange = GlassSettings::setDarkTheme,
                        onContinue = {
                            GlassSettings.setWelcomeSeen(true)
                            destination = Destination.Library
                        }
                    )
                    Destination.Library -> LibraryScreen(
                        state = libraryState,
                        backdrop = libraryBackdrop,
                        appBackdrop = backdrop,
                        quality = quality,
                        onScan = { ensurePermissionAndScan() },
                        onPlay = { tracks, index -> PlaybackActions.play(controller, tracks, index) },
                        onQueryChange = library::setQuery,
                        onOpenSettings = { destination = Destination.Settings },
                        onCreatePlaylist = { name -> library.createPlaylist(name) },
                        onToggleLike = library::toggleLike,
                        onRemoveFromPlaylist = library::removeFromPlaylist,
                        onRequestSongMenu = { songMenuTarget = it },
                        onRequestDeletePlaylist = { deleteTarget = it },
                        experimentalVideoMode = experimentalVideoMode,
                        importedVideoUris = videoUris,
                        onImportVideos = { uris ->
                            GlassSettings.addVideoUris(uris.map { it.toString() })
                        },
                        onPlayVideo = { videos, index ->
                            PlaybackActions.playVideos(controller, videos, index)
                        }
                    )
                    Destination.NowPlaying -> NowPlayingScreen(
                        nowPlaying = nowPlaying,
                        backdrop = backdrop,
                        quality = quality,
                        positionMs = positionMs,
                        backgroundMode = backgroundMode,
                        doubleTapSeekEnabled = doubleTapSeek,
                        onSeekTo = { ms -> controller?.seekTo(ms) },
                        likedSongIds = libraryState.likedSongIds,
                        onToggleLike = library::toggleLike,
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
                        onToggleRepeatOne = {
                            controller?.repeatMode = if (controller?.repeatMode == Player.REPEAT_MODE_ONE) {
                                Player.REPEAT_MODE_OFF
                            } else {
                                Player.REPEAT_MODE_ONE
                            }
                        },
                        queueOpen = showQueue,
                        onOpenQueue = { showQueue = true },
                        player = controller,
                        forceMaxRefreshRate = forceMaxRefreshRate,
                        maxRefreshRate = maxRefreshRate,
                        videoPlayAsAudio = videoPlayAsAudio,
                        onVideoPlayAsAudioChange = { videoPlayAsAudio = it },
                        playbackSpeed = playbackSpeed,
                        showSongSpeedControl = showSongSpeedControl,
                        onSpeedChange = { speed ->
                            GlassSettings.setPlaybackSpeed(speed)
                            if (GlassSettings.linkSpeedPitch.value &&
                                GlassSettings.experimentalPitchControl.value
                            ) {
                                val pitch = speed.coerceIn(0.5f, 2.0f)
                                GlassSettings.setPlaybackPitch(pitch)
                                controller?.setPlaybackParameters(
                                    PlaybackParameters(speed, pitch)
                                )
                            } else {
                                controller?.setPlaybackSpeed(speed)
                            }
                        },
                        experimentalPitchControl = experimentalPitchControl,
                        playbackPitch = playbackPitch,
                        onPitchChange = { pitch ->
                            GlassSettings.setPlaybackPitch(pitch)
                            controller?.setPlaybackParameters(
                                PlaybackParameters(GlassSettings.playbackSpeed.value, pitch)
                            )
                        },
                        linkSpeedPitch = linkSpeedPitch,
                        onLinkSpeedPitchChange = { linked ->
                            GlassSettings.setLinkSpeedPitch(linked)
                            if (linked && GlassSettings.experimentalPitchControl.value) {
                                val p = GlassSettings.playbackSpeed.value.coerceIn(0.5f, 2.0f)
                                GlassSettings.setPlaybackPitch(p)
                                controller?.setPlaybackParameters(
                                    PlaybackParameters(GlassSettings.playbackSpeed.value, p)
                                )
                            }
                        },
                        sleepPreset = sleepPreset,
                        sleepDeadline = sleepDeadline,
                        beatPulseEnabled = beatPulseEnabled,
                        onCollapse = { destination = Destination.Library }
                    )
                    Destination.Settings -> SettingsScreen(
                        quality = quality,
                        onQualityChange = GlassSettings::setQuality,
                        isDark = isDarkTheme,
                        onThemeChange = GlassSettings::setDarkTheme,
                        backgroundMode = backgroundMode,
                        onBackgroundModeChange = GlassSettings::setBackgroundMode,
                        customBgUri = customBgUri,
                        customBgIsVideo = customBgIsVideo,
                        onCustomBackgroundPicked = { uri, isVideo ->
                            GlassSettings.setCustomBackground(uri, isVideo)
                            GlassSettings.setWallpaperPreset(WallpaperPreset.NONE)
                        },
                        blurCustomBg = blurCustomBg,
                        onBlurCustomBgChange = GlassSettings::setBlurCustomBg,
                        doubleTapSeek = doubleTapSeek,
                        onDoubleTapSeekChange = GlassSettings::setDoubleTapSeek,
                        showSongSpeedControl = showSongSpeedControl,
                        onShowSongSpeedControlChange = GlassSettings::setShowSongSpeedControl,
                        experimentalVideoMode = experimentalVideoMode,
                        onExperimentalVideoModeChange = GlassSettings::setExperimentalVideoMode,
                        onScan = { ensurePermissionAndScan() },
                        onShowWelcome = { destination = Destination.Welcome },
                        onBack = { destination = Destination.Library },
                        backdrop = backdrop
                    )
                }
            }

            if (destination == Destination.Library) {
                Column(
                    Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 22.dp)
                ) {
                    // Mini-player spans the full bottom width; search now lives beside the tabs.
                    MiniPlayer(
                        nowPlaying = nowPlaying,
                        positionMs = positionMs,
                        backdrop = libraryBackdrop,
                        quality = quality,
                        onExpand = { destination = Destination.NowPlaying },
                        onTogglePlay = { togglePlay(controller) },
                        onNext = { controller?.seekToNextMediaItem() },
                        onPrevious = { controller?.seekToPreviousMediaItem() },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Highest overlay layer: above the mini-player and the floating header.
            if (addTarget != null || deleteTarget != null || songMenuTarget != null || showQueue) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .zIndex(10f)
                ) {
                    if (showQueue) {
                        QueueOverlay(
                            queue = queueState,
                            libraryTracks = libraryState.tracks,
                            onDismiss = { showQueue = false },
                            onJump = { index -> controller?.seekToDefaultPosition(index) },
                            onMove = { from, to -> controller?.moveMediaItem(from, to) },
                            onRemove = { index -> controller?.removeMediaItem(index) },
                            onClearUpNext = {
                                controller?.let { c ->
                                    for (i in c.mediaItemCount - 1 downTo c.currentMediaItemIndex + 1) {
                                        c.removeMediaItem(i)
                                    }
                                }
                            },
                            onAddSong = { track -> PlaybackActions.addToQueue(controller, track) },
                            backdrop = backdrop,
                            quality = quality
                        )
                    }
                    songMenuTarget?.let { target ->
                        SongMenuOverlay(
                            target = target,
                            onDismiss = { songMenuTarget = null },
                            onAddToPlaylist = {
                                addTarget = target.track
                                songMenuTarget = null
                            },
                            onToggleLike = {
                                library.toggleLike(target.track.id)
                                songMenuTarget = null
                            },
                            onPlayNext = {
                                PlaybackActions.playNext(controller, target.track)
                                songMenuTarget = null
                            },
                            onAddToQueue = {
                                PlaybackActions.addToQueue(controller, target.track)
                                songMenuTarget = null
                            },
                            onRemoveFromPlaylist = if (target.playlistId != null) {
                                {
                                    library.removeFromPlaylist(target.playlistId!!, target.track.id)
                                    songMenuTarget = null
                                }
                            } else {
                                null
                            },
                            onRemoveFromLiked = if (target.fromLiked) {
                                {
                                    library.toggleLike(target.track.id)
                                    songMenuTarget = null
                                }
                            } else {
                                null
                            },
                            backdrop = backdrop,
                            quality = quality
                        )
                    }

                    addTarget?.let { track ->
                        AddToPlaylistOverlay(
                            track = track,
                            playlists = libraryState.resolvedPlaylists.map { it.playlist },
                            onCreatePlaylist = { name -> library.createPlaylist(name) },
                            onAdd = { playlistId ->
                                library.addToPlaylist(playlistId, track.id)
                                addTarget = null
                            },
                            onDismiss = { addTarget = null },
                            backdrop = backdrop,
                            quality = quality
                        )
                    }

                    deleteTarget?.let { target ->
                        DeletePlaylistDialog(
                            playlistName = target.playlist.name,
                            onConfirm = {
                                library.deletePlaylist(target.playlist.id)
                                deleteTarget = null
                            },
                            onDismiss = { deleteTarget = null },
                            backdrop = backdrop,
                            quality = quality
                        )
                    }
                }
            }

            if (showFpsOverlay) {
                // Touch-passthrough: no pointer input, so it never blocks the UI below.
                FpsOverlay(
                    backdrop = backdrop,
                    quality = quality,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .statusBarsPadding()
                        .padding(12.dp)
                        .zIndex(15f)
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
 * Neutral Apple Music-style backdrop.
 *
 * No aurora mesh or colour blobs: dark mode is OLED black fading into charcoal, light
 * mode is off-white fading into white. Glass still gets structure from the gradient
 * itself and from the content drawn above it.
 */
@Composable
private fun AppBackground(
    nowPlaying: State<NowPlayingState>,
    backgroundMode: BackgroundMode,
    customBgUri: String?,
    customBgIsVideo: Boolean,
    blurCustomBg: Boolean,
    wallpaperPreset: WallpaperPreset,
    backdrop: LayerBackdrop
) {
    val now = nowPlaying.value

    Box(
        Modifier
            .fillMaxSize()
            .layerBackdrop(backdrop)
            .background(Ink)
    ) {
        // Neutral base, always present: OLED black to charcoal in dark, off-white in light.
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = if (GlassTheme.isDark) {
                            listOf(Color(0xFF1A1A1C), Color(0xFF0A0A0B), Color.Black)
                        } else {
                            listOf(Color.White, Color(0xFFF0F0F3), Color(0xFFF5F5F7))
                        },
                        radius = 1600f
                    )
                )
        )

        when {
            wallpaperPreset != WallpaperPreset.NONE -> {
                // Full-bleed Shinkai wallpaper: the glass above samples it directly.
                Image(
                    painter = painterResource(wallpaperPreset.resId),
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            }

            backgroundMode == BackgroundMode.BLURRED_SONG && now.hasItem -> {
                // Heavy blurred cover behind everything, crossfaded between tracks so the
                // glass pills above refract the album's colours. MP4s use their frame
                // thumbnail instead of a missing album cover.
                Crossfade(
                    targetState = now.videoUri ?: now.trackId,
                    animationSpec = tween(700),
                    label = "blurredSongBg"
                ) { key ->
                    if (now.isVideo && now.videoUri != null) {
                        VideoThumbnail(
                            uri = now.videoUri!!,
                            modifier = Modifier
                                .fillMaxSize()
                                .blur(55.dp),
                            maxPx = 480
                        )
                    } else {
                        SongArtwork(
                            trackId = if (key is Long) key else now.trackId,
                            uri = now.artworkUri,
                            modifier = Modifier
                                .fillMaxSize()
                                .blur(55.dp),
                            contentScale = ContentScale.Crop,
                            maxPx = 480
                        )
                    }
                }
                BackgroundScrim()
            }

            backgroundMode == BackgroundMode.CUSTOM_MEDIA && customBgUri != null -> {
                CustomMediaBackground(
                    uri = customBgUri,
                    isVideo = customBgIsVideo,
                    blur = blurCustomBg,
                    modifier = Modifier.fillMaxSize()
                )
                // Subtle contrast scrim so glass pills and text stay readable.
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(
                            if (GlassTheme.isDark) {
                                Color.Black.copy(alpha = 0.35f)
                            } else {
                                Color.White.copy(alpha = 0.45f)
                            }
                        )
                )
            }
        }
    }
}

/** Theme-matching scrim over the blurred song artwork. */
@Composable
private fun BackgroundScrim() {
    Box(
        Modifier
            .fillMaxSize()
            .background(
                if (GlassTheme.isDark) {
                    Color.Black.copy(alpha = 0.55f)
                } else {
                    Color.White.copy(alpha = 0.65f)
                }
            )
    )
}

/**
 * User-selected photo or looping muted MP4 behind the UI.
 *
 * Video uses a second, muted ExoPlayer rendered by a controller-less PlayerView zoomed to
 * fill; it is released in [DisposableEffect]. Images load through Coil.
 */
@Composable
private fun CustomMediaBackground(
    uri: String,
    isVideo: Boolean,
    blur: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val parsed = remember(uri) { Uri.parse(uri) }
    val blurModifier = if (blur) Modifier.blur(40.dp) else Modifier

    if (isVideo) {
        val player = remember(parsed) {
            ExoPlayer.Builder(context).build().apply {
                setMediaItem(MediaItem.fromUri(parsed))
                volume = 0f
                repeatMode = Player.REPEAT_MODE_ONE
                playWhenReady = true
                prepare()
            }
        }
        DisposableEffect(player) {
            onDispose { player.release() }
        }
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    useController = false
                    resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                    this.player = player
                }
            },
            update = { view -> view.player = player },
            modifier = modifier.then(blurModifier)
        )
    } else {
        AsyncImage(
            model = parsed,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = modifier.then(blurModifier)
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

private data class ExternalMedia(val mediaItem: MediaItem, val isVideo: Boolean)

/**
 * Builds a playable MediaItem for a file opened from another app.
 *
 * Resolves the display name and MIME type (falling back to the extension) so external MP4s
 * open in Video mode and songs in Audio mode. ExoPlayer resolves duration once prepared.
 */
private fun resolveExternalMedia(
    context: Context,
    uri: Uri,
    mimeHint: String?
): ExternalMedia {
    val resolver = context.contentResolver
    val mime = mimeHint ?: runCatching { resolver.getType(uri) }.getOrNull()
    val displayName = runCatching {
        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        }
    }.getOrNull()
        ?: uri.lastPathSegment?.substringAfterLast('/')
        ?: "Unknown"

    val extension = displayName.substringAfterLast('.', "").lowercase()
    val isVideo = mime?.startsWith("video/") == true ||
        extension in setOf("mp4", "mkv", "webm", "mov")

    val title = displayName.substringBeforeLast('.', displayName)
    val metadata = MediaMetadata.Builder()
        .setTitle(title)
        .setArtist(if (isVideo) "Video" else "External file")
        .setIsBrowsable(false)
        .setIsPlayable(true)
        .build()

    val builder = MediaItem.Builder()
        .setUri(uri)
        .setMediaId("external:$uri")
        .setMediaMetadata(metadata)
    if (mime != null) builder.setMimeType(mime)

    return ExternalMedia(builder.build(), isVideo)
}

/**
 * Requests the display's highest refresh rate for the current resolution, or clears the
 * override. Returns the chosen refresh rate (0 when disabled).
 */
private fun applyRefreshRateOverride(context: Context, enabled: Boolean): Float {
    val activity = context as? Activity ?: return 0f
    val window = activity.window
    if (!enabled) {
        window.attributes = window.attributes.apply {
            preferredDisplayModeId = 0
            preferredRefreshRate = 0f
        }
        return 0f
    }

    val display = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        activity.display
    } else {
        @Suppress("DEPRECATION")
        window.windowManager.defaultDisplay
    } ?: return 0f

    val current = display.mode
    val maxMode = display.supportedModes
        .filter {
            it.physicalWidth == current.physicalWidth &&
                it.physicalHeight == current.physicalHeight
        }
        .maxByOrNull { it.refreshRate }
        ?: return 0f

    window.attributes = window.attributes.apply {
        preferredDisplayModeId = maxMode.modeId
        preferredRefreshRate = maxMode.refreshRate
    }
    return maxMode.refreshRate
}

/**
 * Real-time frame-rate pill.
 *
 * Frames are measured with [withFrameNanos] and averaged over 500ms. The loop lives in a
 * LaunchedEffect, so it is cancelled completely when the overlay leaves composition.
 * No pointer input is attached: touches pass straight through to the UI below.
 */
@Composable
private fun FpsOverlay(
    backdrop: Backdrop,
    quality: GlassQuality,
    modifier: Modifier = Modifier
) {
    var fps by remember { mutableFloatStateOf(0f) }
    var frameMs by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(Unit) {
        var frames = 0
        var windowStart = 0L
        while (true) {
            withFrameNanos { now ->
                frames++
                if (windowStart == 0L) windowStart = now
                val elapsed = now - windowStart
                if (elapsed >= 500_000_000L) {
                    val seconds = elapsed / 1_000_000_000f
                    fps = frames / seconds
                    frameMs = 1000f / fps.coerceAtLeast(1f)
                    frames = 0
                    windowStart = now
                }
            }
        }
    }

    val color = when {
        fps >= 55f -> Color(0xFF4ADE80)
        fps >= 30f -> Color(0xFFFACC15)
        else -> Color(0xFFF87171)
    }

    Box(
        modifier
            .clip(CircleShape)
            .liquidGlass(backdrop, quality, CircleShape, radius = 12.dp)
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Text(
            text = "%.0f FPS • %.1fms".format(fps, frameMs),
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = FontFamily.Monospace,
                fontFeatureSettings = "tnum",
                fontWeight = FontWeight.SemiBold
            ),
            color = color
        )
    }
}
