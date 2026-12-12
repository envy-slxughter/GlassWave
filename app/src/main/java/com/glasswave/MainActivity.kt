package com.glasswave

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.zIndex
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.media3.common.Player
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaController
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.glasswave.data.BackgroundMode
import com.glasswave.data.GlassSettings
import com.glasswave.data.Track
import com.glasswave.playback.AudioEffects
import com.glasswave.playback.PlaybackActions
import com.glasswave.playback.PlaybackConnection
import com.glasswave.playback.rememberNowPlayingState
import com.glasswave.playback.rememberPlaybackPosition
import com.glasswave.playback.rememberQueue
import com.glasswave.ui.LibraryViewModel
import com.glasswave.ui.ResolvedPlaylist
import com.glasswave.ui.glass.LocalGlassQuality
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
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.glasswave.ui.theme.GlassWaveTheme
import com.glasswave.ui.theme.Accent
import com.glasswave.ui.theme.AccentDeep
import com.glasswave.ui.theme.GlassTheme
import com.glasswave.ui.theme.Ink
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val isDark by GlassSettings.isDarkTheme.collectAsState()
            GlassWaveTheme(darkTheme = isDark) { GlassWaveRoot() }
        }
    }
}

private enum class Destination { Welcome, Library, NowPlaying, Settings }

@Composable
private fun GlassWaveRoot() {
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
    val effects by AudioEffects.state.collectAsState()

    // First launch opens the welcome screen; afterwards the library is the home.
    var destination by remember {
        mutableStateOf(if (welcomeSeen) Destination.Library else Destination.Welcome)
    }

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

    // Speed applies to songs and videos; songs fall back to 1x when their control is off.
    LaunchedEffect(controller, playbackSpeed, showSongSpeedControl) {
        controller?.let { c ->
            val isVideo = c.currentMediaItem?.mediaId?.startsWith("video:") == true
            c.setPlaybackSpeed(
                if (!isVideo && !showSongSpeedControl) 1.0f else playbackSpeed
            )
        }
    }
    DisposableEffect(controller) {
        val listener = object : Player.Listener {
            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                val c = controller ?: return
                val isVideo = mediaItem?.mediaId?.startsWith("video:") == true
                c.setPlaybackSpeed(
                    if (!isVideo && !GlassSettings.showSongSpeedControl.value) {
                        1.0f
                    } else {
                        GlassSettings.playbackSpeed.value
                    }
                )
            }
        }
        controller?.addListener(listener)
        onDispose { controller?.removeListener(listener) }
    }

    CompositionLocalProvider(LocalGlassQuality provides quality) {
        Box(Modifier.fillMaxSize().background(Ink)) {
            // Everything drawn into this layer is what the glass surfaces sample.
            AppBackground(
                nowPlaying = nowPlaying,
                backgroundMode = backgroundMode,
                customBgUri = customBgUri,
                customBgIsVideo = customBgIsVideo,
                blurCustomBg = blurCustomBg,
                backdrop = backdrop
            )

            Crossfade(
                targetState = destination,
                modifier = Modifier.fillMaxSize(),
                animationSpec = tween(320),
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
                        playbackSpeed = playbackSpeed,
                        showSongSpeedControl = showSongSpeedControl,
                        onSpeedChange = { speed ->
                            GlassSettings.setPlaybackSpeed(speed)
                            controller?.setPlaybackSpeed(speed)
                        },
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
                        onCustomBackgroundPicked = GlassSettings::setCustomBackground,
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
