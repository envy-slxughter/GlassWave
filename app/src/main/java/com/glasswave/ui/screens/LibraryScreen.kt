package com.glasswave.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.util.Size
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.window.Dialog
import com.glasswave.data.Playlist
import com.glasswave.ui.ResolvedPlaylist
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.core.content.ContextCompat
import com.glasswave.data.AlbumGroup
import com.glasswave.data.ArtistGroup
import com.glasswave.data.GlassQuality
import com.glasswave.data.Track
import com.glasswave.data.VideoFolder
import com.glasswave.data.VideoItem
import com.glasswave.data.loadVideos
import com.glasswave.data.toVideoFolders
import com.glasswave.ui.LibraryState
import com.glasswave.ui.glass.ChevronGlyph
import com.glasswave.ui.glass.CloseGlyph
import com.glasswave.ui.glass.GlassSearchField
import com.glasswave.ui.glass.GlyphType
import com.glasswave.ui.glass.LiquidButton
import com.glasswave.ui.glass.glassGesture
import com.glasswave.ui.glass.rememberGlassInteraction
import com.glasswave.ui.glass.LiquidGlassTabBar
import com.glasswave.ui.glass.SearchGlyph
import com.glasswave.ui.glass.ShuffleGlyph
import com.glasswave.ui.glass.SongArtwork
import com.glasswave.ui.glass.TransportGlyph
import com.glasswave.ui.glass.VideoThumbnail
import com.glasswave.ui.glass.entrance
import com.glasswave.ui.glass.liquidGlass
import com.glasswave.ui.glass.pressScale
import com.glasswave.ui.theme.Accent
import com.glasswave.ui.theme.GlassTheme
import com.glasswave.ui.theme.Mist
import com.glasswave.ui.theme.MistDim
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Library tab: which slice of the library is on screen.
 *
 * Kept as an enum so [rememberSaveable] can restore it across rotation, and so the tab bar
 * and the content switch from a single source of truth.
 */
enum class LibrarySection(val label: String) {
    Songs("Songs"),
    Artists("Artists"),
    Albums("Albums"),
    Playlists("Playlists"),
    // Only shown when experimental video mode is enabled; never mixes with Songs.
    Videos("Videos")
}

/** Videos tab layout: VLC-style folder grid or one flat list. */
private enum class VideoView { Folders, All }

/**
 * Free-drag spring physics for the Videos tab's glass buttons.
 *
 * The transform is the outermost modifier (zIndex + graphicsLayer applied before
 * clip/liquidGlass), so the whole capsule, specular rim and label travel together. Drag
 * deltas are captured and consumed in the Initial pass so list scrolling can never steal
 * the gesture, while a clean tap still fires [onClick].
 */
@Composable
private fun Modifier.videoGlassDrag(onClick: () -> Unit): Modifier {
    val scope = rememberCoroutineScope()
    val currentOnClick by rememberUpdatedState(onClick)
    val scale = remember { Animatable(1f) }
    val dragOffset = remember { Animatable(Offset.Zero, Offset.VectorConverter) }
    var isDragging by remember { mutableStateOf(false) }
    // Calm return: well damped with no slingshot past rest, like the Settings/Search circles.
    val settle = spring<Offset>(
        dampingRatio = 0.72f,
        stiffness = 380f,
        visibilityThreshold = Offset(0.5f, 0.5f)
    )
    val scaleSettle = spring<Float>(dampingRatio = 0.72f, stiffness = 380f)

    return this
        .zIndex(if (isDragging) 20f else 0f)
        .graphicsLayer {
            translationX = dragOffset.value.x
            translationY = dragOffset.value.y
            scaleX = scale.value
            scaleY = scale.value
        }
        .pointerInput(Unit) {
            awaitEachGesture {
                val down = awaitFirstDown(
                    requireUnconsumed = false,
                    pass = PointerEventPass.Initial
                )
                isDragging = true
                // Gentle press dip, never a dramatic squash.
                scope.launch { scale.animateTo(0.96f, scaleSettle) }

                var total = Offset.Zero
                var canceled = false
                var change = down
                while (change.pressed) {
                    val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                    val next = event.changes.firstOrNull { it.id == down.id }
                    if (next == null) {
                        canceled = true
                        break
                    }
                    val delta = next.positionChange()
                    if (delta != Offset.Zero) {
                        // Light resistance: the pill trails the finger instead of matching it.
                        total += delta * 0.45f
                        next.consume()
                        scope.launch { dragOffset.snapTo(total) }
                    }
                    change = next
                }

                isDragging = false
                val tapped = !canceled && total.getDistance() <= viewConfiguration.touchSlop
                scope.launch {
                    launch {
                        // Subtle pop, capped at 1.03x, then settle.
                        scale.animateTo(1.03f, scaleSettle)
                        scale.animateTo(1f, scaleSettle)
                    }
                    launch { dragOffset.animateTo(Offset.Zero, settle) }
                }
                if (tapped) currentOnClick()
            }
        }
}

@Composable
fun LibraryScreen(
    state: LibraryState,
    backdrop: LayerBackdrop,
    appBackdrop: Backdrop,
    quality: GlassQuality,
    onScan: () -> Unit,
    onPlay: (List<Track>, Int) -> Unit,
    onQueryChange: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onCreatePlaylist: (String) -> String?,
    onToggleLike: (Long) -> Unit,
    onRemoveFromPlaylist: (String, Long) -> Unit,
    onRequestSongMenu: (SongMenuTarget) -> Unit,
    onRequestDeletePlaylist: (ResolvedPlaylist) -> Unit,
    experimentalVideoMode: Boolean,
    importedVideoUris: List<String>,
    onImportVideos: (List<Uri>) -> Unit,
    onPlayVideo: (List<VideoItem>, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val visible = state.visibleTracks

    // Entrance animation only plays for the first screenful. When the user flings the list,
    // items must appear instantly â€” fading them in made fast scrolling feel like waiting.
    val listState = rememberLazyListState()
    var allowEntrance by remember { mutableStateOf(true) }
    LaunchedEffect(listState) {
        snapshotFlow { listState.firstVisibleItemIndex }
            .collect { if (it > 0) allowEntrance = false }
    }
    var section by rememberSaveable { mutableStateOf(LibrarySection.Songs) }
    var openArtists by remember { mutableStateOf(emptySet<String>()) }
    var isSearching by rememberSaveable { mutableStateOf(false) }
    val searchFocus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current

    // The Videos tab exists only in experimental mode; MP4s never enter the Songs list.
    val sections = remember(experimentalVideoMode) {
        LibrarySection.entries.filter { it != LibrarySection.Videos || experimentalVideoMode }
    }
    LaunchedEffect(sections) {
        if (section !in sections) section = LibrarySection.Songs
    }

    val context = LocalContext.current
    val videoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        uris.forEach {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    it,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
        }
        onImportVideos(uris)
    }

    var videos by remember { mutableStateOf<List<VideoItem>>(emptyList()) }
    var videosLoading by remember { mutableStateOf(false) }

    // Device video access: READ_MEDIA_VIDEO on Android 13+, READ_EXTERNAL_STORAGE below.
    val videoPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_VIDEO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }
    var videoPermissionGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, videoPermission) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var videoPermissionDenied by remember { mutableStateOf(false) }
    var videoScanKey by remember { mutableStateOf(0) }
    val videoPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        videoPermissionGranted = granted
        videoPermissionDenied = !granted
        // Re-scan the video collection immediately once access is granted.
        if (granted) videoScanKey++
    }
    // Ask when experimental mode is enabled, and again when the Videos tab is opened.
    LaunchedEffect(experimentalVideoMode, section) {
        if (experimentalVideoMode && !videoPermissionGranted && !videoPermissionDenied) {
            videoPermissionLauncher.launch(videoPermission)
        }
    }

    LaunchedEffect(
        experimentalVideoMode,
        importedVideoUris,
        videoScanKey,
        videoPermissionGranted
    ) {
        if (!experimentalVideoMode) return@LaunchedEffect
        videosLoading = true
        videos = loadVideos(context, importedVideoUris)
        videosLoading = false
    }

    // VLC-style folder browser state for the Videos tab.
    val videoFolders = remember(videos) { videos.toVideoFolders() }
    var videosView by rememberSaveable { mutableStateOf(VideoView.Folders) }
    var openFolder by rememberSaveable { mutableStateOf<String?>(null) }
    // Folder detail behaves like its own screen: system back returns to the grid.
    BackHandler(enabled = openFolder != null) { openFolder = null }

    // System back / swipe-back leaves search instead of closing the app.
    BackHandler(enabled = isSearching) {
        onQueryChange("")
        isSearching = false
        keyboard?.hide()
    }

    val density = LocalDensity.current
    // Measured height of the floating header; list content starts below it.
    var headerHeight by remember { mutableStateOf(180.dp) }

    Box(modifier.fillMaxSize()) {
        // The scrolling list is recorded into its own layer. The floating tab bar samples
        // that layer, so song rows and album art refract through it while scrolling.
        Box(
            Modifier
                .fillMaxSize()
                .layerBackdrop(backdrop)
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 20.dp,
                    end = 20.dp,
                    top = headerHeight + 12.dp,
                    bottom = 132.dp
                ),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {

                if (state.loading) {
                    item(key = "loading", contentType = "status") {
                        Row(
                            Modifier.fillMaxWidth().padding(vertical = 32.dp),
                            horizontalArrangement = Arrangement.Center
                        ) {
                            CircularProgressIndicator(
                                color = Accent,
                                modifier = Modifier.size(26.dp),
                                strokeWidth = 2.dp
                            )
                        }
                    }
                } else if (visible.isEmpty() && section != LibrarySection.Videos) {
                    item(key = "empty", contentType = "status") {
                        EmptyState(
                            scanned = state.scanned,
                            error = state.error,
                            onScan = onScan,
                            backdrop = appBackdrop,
                            quality = quality
                        )
                    }
                } else {
                    when (section) {
                        LibrarySection.Songs -> {
                            item(key = "songs-label", contentType = "label") {
                                SectionLabel("${visible.size} songs")
                            }
                            itemsIndexed(
                                items = visible,
                                key = { _, track -> "song-${track.id}" },
                                contentType = { _, _ -> "song" }
                            ) { index, track ->
                                SongRow(
                                    track = track,
                                    index = index,
                                    animateEntrance = allowEntrance,
                                    onClick = { onPlay(visible, index) },
                                    onLongClick = {
                                        onRequestSongMenu(
                                            SongMenuTarget(
                                                track = track,
                                                isLiked = track.id in state.likedSongIds
                                            )
                                        )
                                    }
                                )
                            }
                        }

                        LibrarySection.Artists -> {
                            item(key = "artists-label", contentType = "label") {
                                SectionLabel("${state.artists.size} artists")
                            }
                            itemsIndexed(
                                items = state.artists,
                                key = { _, artist -> "artist-${artist.name}" },
                                contentType = { _, _ -> "artist" }
                            ) { index, artist ->
                                ArtistBlock(
                                    artist = artist,
                                    index = index,
                                    animateEntrance = allowEntrance,
                                    expanded = artist.name in openArtists,
                                    onToggle = {
                                        openArtists = if (artist.name in openArtists) {
                                            openArtists - artist.name
                                        } else {
                                            openArtists + artist.name
                                        }
                                    },
                                    onPlay = onPlay
                                )
                            }
                        }

                        LibrarySection.Albums -> {
                            item(key = "albums-label", contentType = "label") {
                                SectionLabel("${state.albums.size} albums")
                            }
                            val rows = state.albums.chunked(2)
                            itemsIndexed(
                                items = rows,
                                key = { index, _ -> "album-row-$index" },
                                contentType = { _, _ -> "album-row" }
                            ) { rowIndex, pair ->
                                Row(
                                    Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    pair.forEachIndexed { column, album ->
                                        AlbumTile(
                                            album = album,
                                            index = rowIndex * 2 + column,
                                            animateEntrance = allowEntrance,
                                            modifier = Modifier.weight(1f),
                                            onClick = { onPlay(album.tracks, 0) }
                                        )
                                    }
                                    // Keeps a lone album at half width instead of stretching it.
                                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                        LibrarySection.Playlists -> {
                            item(key = "liked-songs", contentType = "liked") {
                                LikedSongsCard(
                                    tracks = state.likedTracks,
                                    onPlay = onPlay,
                                    backdrop = appBackdrop,
                                    quality = quality,
                                    onRemoveTrack = { track -> onToggleLike(track.id) },
                                    onLongPressTrack = { track ->
                                        onRequestSongMenu(
                                            SongMenuTarget(
                                                track = track,
                                                isLiked = true,
                                                fromLiked = true
                                            )
                                        )
                                    }
                                )
                            }
                            item(key = "playlists-label", contentType = "label") {
                                SectionLabel("${state.resolvedPlaylists.size} playlists")
                            }
                            item(key = "playlist-new", contentType = "playlist") {
                                NewPlaylistRow(
                                    onCreate = { name -> onCreatePlaylist(name) },
                                    backdrop = appBackdrop,
                                    quality = quality
                                )
                            }
                            itemsIndexed(
                                items = state.resolvedPlaylists,
                                key = { _, item -> "playlist-${item.playlist.id}" },
                                contentType = { _, _ -> "playlist" }
                            ) { index, item ->
                                PlaylistBlock(
                                    item = item,
                                    index = index,
                                    animateEntrance = allowEntrance,
                                    onPlay = onPlay,
                                    onRequestDelete = { onRequestDeletePlaylist(item) },
                                    onRemoveTrack = { track ->
                                        onRemoveFromPlaylist(item.playlist.id, track.id)
                                    },
                                    onLongPressTrack = { track ->
                                        onRequestSongMenu(
                                            SongMenuTarget(
                                                track = track,
                                                isLiked = track.id in state.likedSongIds,
                                                playlistId = item.playlist.id
                                            )
                                        )
                                    }
                                )
                            }
                        }

                        LibrarySection.Videos -> {
                            val folderVideos = videoFolders
                                .firstOrNull { it.key == openFolder }?.videos
                                ?: emptyList()

                            item(key = "videos-controls", contentType = "videos") {
                                Row(
                                    Modifier
                                        .fillMaxWidth()
                                        // Droplets may travel past the row while dragged.
                                        .graphicsLayer { clip = false },
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    VideoGlassPill(
                                        label = "Folders",
                                        onClick = {
                                            videosView = VideoView.Folders
                                            openFolder = null
                                        },
                                        backdrop = appBackdrop,
                                        quality = quality,
                                        selected = openFolder == null &&
                                            videosView == VideoView.Folders
                                    )
                                    VideoGlassPill(
                                        label = "All Videos",
                                        onClick = {
                                            videosView = VideoView.All
                                            openFolder = null
                                        },
                                        backdrop = appBackdrop,
                                        quality = quality,
                                        selected = openFolder == null &&
                                            videosView == VideoView.All
                                    )
                                    Spacer(Modifier.weight(1f))
                                    VideoGlassPill(
                                        label = "＋ MP4",
                                        onClick = { videoPicker.launch(arrayOf("video/mp4")) },
                                        backdrop = appBackdrop,
                                        quality = quality,
                                        tint = Accent
                                    )
                                }
                            }

                            if (!videoPermissionGranted) {
                                item(key = "videos-permission", contentType = "videos") {
                                    VideoGlassPill(
                                        label = "Grant Video Access",
                                        onClick = {
                                            videoPermissionLauncher.launch(videoPermission)
                                        },
                                        backdrop = appBackdrop,
                                        quality = quality,
                                        tint = Accent
                                    )
                                }
                            }

                            when {
                                openFolder != null -> {
                                    item(key = "videos-folder-header", contentType = "label") {
                                        FolderHeader(
                                            name = videoFolders
                                                .firstOrNull { it.key == openFolder }
                                                ?.name ?: "Videos",
                                            count = folderVideos.size,
                                            onBack = { openFolder = null },
                                            backdrop = appBackdrop,
                                            quality = quality
                                        )
                                    }
                                    itemsIndexed(
                                        items = folderVideos,
                                        key = { _, video -> "video-${video.key}" },
                                        contentType = { _, _ -> "video" }
                                    ) { index, video ->
                                        VideoRow(
                                            video = video,
                                            onClick = { onPlayVideo(folderVideos, index) }
                                        )
                                    }
                                }
                                videosView == VideoView.Folders -> {
                                    item(key = "videos-label", contentType = "label") {
                                        SectionLabel(
                                            if (videosLoading) {
                                                "Loading videos"
                                            } else {
                                                "${videoFolders.size} folders"
                                            }
                                        )
                                    }
                                    itemsIndexed(
                                        items = videoFolders,
                                        key = { _, folder -> "folder-${folder.key}" },
                                        contentType = { _, _ -> "folder" }
                                    ) { _, folder ->
                                        FolderRow(
                                            folder = folder,
                                            onClick = { openFolder = folder.key }
                                        )
                                    }
                                }
                                else -> {
                                    item(key = "videos-label", contentType = "label") {
                                        SectionLabel(
                                            if (videosLoading) {
                                                "Loading videos"
                                            } else {
                                                "${videos.size} videos"
                                            }
                                        )
                                    }
                                    itemsIndexed(
                                        items = videos,
                                        key = { _, video -> "video-${video.key}" },
                                        contentType = { _, _ -> "video" }
                                    ) { index, video ->
                                        VideoRow(
                                            video = video,
                                            onClick = { onPlayVideo(videos, index) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Floating scrim: solid theme background behind the status bar and "Library" title,
        // fading to transparent just below the tab bar. Scrolling song titles stay readable
        // while album art still refracts through the glass pills above it.
        val windowBackground = if (GlassTheme.isDark) Color(0xFF000000) else Color(0xFFF5F5F7)
        Box(
            Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height(headerHeight)
                .background(
                    Brush.verticalGradient(
                        0f to windowBackground,
                        0.62f to windowBackground.copy(alpha = 0.85f),
                        1f to Color.Transparent
                    )
                )
        )

        // Floating header: title, Settings, tab bar / search. It sits outside the recorded
        // layer so the glass never samples itself.
        Column(
            Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .onSizeChanged { headerHeight = with(density) { it.height.toDp() } }
                .statusBarsPadding()
                .padding(start = 20.dp, end = 20.dp, top = 4.dp)
        ) {
            LibraryHeader(
                songCount = state.tracks.size,
                artistCount = state.artists.size,
                onOpenSettings = onOpenSettings,
                backdrop = backdrop,
                quality = quality
            )
            Spacer(Modifier.height(12.dp))
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Crossfade(
                    targetState = isSearching,
                    modifier = Modifier.weight(1f),
                    animationSpec = tween(180),
                    label = "librarySearchRow"
                ) { searching ->
                    if (searching) {
                        GlassSearchField(
                            query = state.query,
                            onQueryChange = onQueryChange,
                            backdrop = backdrop,
                            quality = quality,
                            focusRequester = searchFocus,
                            onBack = {
                                onQueryChange("")
                                isSearching = false
                                keyboard?.hide()
                            }
                        )
                    } else {
                        LiquidGlassTabBar(
                            tabs = sections.map { it.label },
                            selected = sections.indexOf(section).coerceAtLeast(0),
                            onSelect = { section = sections[it] },
                            backdrop = backdrop,
                            quality = quality,
                            compact = sections.size > 4
                        )
                    }
                }
                LiquidButton(
                    backdrop = backdrop,
                    quality = quality,
                    size = 48.dp,
                    onClick = {
                        if (!isSearching) {
                            isSearching = true
                        } else if (state.query.isNotEmpty()) {
                            onQueryChange("")
                        } else {
                            isSearching = false
                            keyboard?.hide()
                        }
                    }
                ) {
                    if (isSearching) {
                        CloseGlyph(tint = Mist, size = 18)
                    } else {
                        SearchGlyph(tint = Mist, size = 18)
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
        }
    }

    }

    @Composable
    private fun LibraryHeader(
        songCount: Int,
        artistCount: Int,
        onOpenSettings: () -> Unit,
        backdrop: Backdrop,
        quality: GlassQuality
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    "Library",
                    style = MaterialTheme.typography.displaySmall,
                    color = Mist
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    if (songCount == 0) "Your music" else "$songCount songs \u00B7 $artistCount artists",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MistDim
                )
            }
            // Same clear refractive pane as the transport pill, not an opaque grey circle.
            LiquidButton(
                backdrop = backdrop,
                quality = quality,
                size = 42.dp,
                onClick = onOpenSettings
            ) {
                SettingsGlyph(tint = MistDim)
            }
        }
    }

    /** Minimal gear-ish indicator: two stacked sliders read as "settings" at this size. */
    @Composable
    private fun SettingsGlyph(tint: Color, modifier: Modifier = Modifier) {
        androidx.compose.foundation.Canvas(modifier.size(16.dp)) {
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
                drawCircle(color = tint, radius = stroke * 1.35f, center = androidx.compose.ui.geometry.Offset(knobX, h * y))
            }
        }
    }

    /**
     * Built-in Liked Songs playlist, pinned above user playlists.
     *
     * Behaves exactly like a custom playlist: tap the header to expand the tracks, with
     * play/shuffle shortcuts. It reads [LibraryState.likedTracks], so liking or unliking a
     * song anywhere updates the count and the list immediately.
     */
    @Composable
    private fun LikedSongsCard(
        tracks: List<Track>,
        onPlay: (List<Track>, Int) -> Unit,
        backdrop: Backdrop,
        quality: GlassQuality,
        onRemoveTrack: (Track) -> Unit,
        onLongPressTrack: (Track) -> Unit
    ) {
        var expanded by remember { mutableStateOf(false) }
        val enabled = tracks.isNotEmpty()

        Column(Modifier.fillMaxWidth()) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .liquidGlass(backdrop, quality, RoundedCornerShape(18.dp), radius = 16.dp)
                    .clickable { expanded = !expanded }
                    .padding(horizontal = 12.dp, vertical = 12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Custom gradient heart cover instead of album art.
                    Box(
                        Modifier
                            .size(50.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(Color(0xFF8B5CF6), Accent, Color(0xFFFF6FB5))
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Favorite,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            "Liked Songs",
                            style = MaterialTheme.typography.titleMedium,
                            color = Mist
                        )
                        Text(
                            if (tracks.isEmpty()) "No liked songs yet" else "${tracks.size} songs",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MistDim
                        )
                    }
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable(enabled = enabled) { onPlay(tracks, 0) }
                            .padding(8.dp)
                    ) {
                        TransportGlyph(GlyphType.Play, if (enabled) Mist else MistDim, size = 20)
                    }
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable(enabled = enabled) { onPlay(tracks.shuffled(), 0) }
                            .padding(8.dp)
                    ) {
                        ShuffleGlyph(tint = if (enabled) Accent else MistDim, size = 18)
                    }
                    Icon(
                        imageVector = if (expanded) {
                            Icons.Rounded.KeyboardArrowUp
                        } else {
                            Icons.Rounded.KeyboardArrowDown
                        },
                        contentDescription = if (expanded) "Collapse" else "Expand",
                        tint = MistDim,
                        modifier = Modifier
                            .padding(start = 2.dp)
                            .size(20.dp)
                    )
                }
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(
                    animationSpec = spring(dampingRatio = 0.82f, stiffness = 380f),
                    expandFrom = Alignment.Top
                ) + fadeIn(animationSpec = tween(180)),
                exit = shrinkVertically(
                    animationSpec = spring(dampingRatio = 0.9f, stiffness = 500f),
                    shrinkTowards = Alignment.Top
                ) + fadeOut(animationSpec = tween(120))
            ) {
                Column(Modifier.padding(start = 14.dp)) {
                    if (tracks.isEmpty()) {
                        Text(
                            "Tap the heart on any song while playing to add it here",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MistDim,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp)
                        )
                    } else {
                        tracks.forEachIndexed { index, track ->
                            SongRow(
                                track = track,
                                index = 0,
                                animateEntrance = false,
                                compact = true,
                                onClick = { onPlay(tracks, index) },
                                onLongClick = { onLongPressTrack(track) },
                                trailing = {
                                    RemoveTrackButton { onRemoveTrack(track) }
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    /** Glass pill for the Videos toolbar, using the Home Screen button interaction. */
    @Composable
    private fun VideoGlassPill(
        label: String,
        onClick: () -> Unit,
        backdrop: Backdrop,
        quality: GlassQuality,
        selected: Boolean = false,
        tint: Color = if (selected) Accent else MistDim
    ) {
        // Outermost transform: the whole capsule and label travel together.
        Box(
            Modifier
                .height(38.dp)
                .videoGlassDrag(onClick)
                .clip(CircleShape)
                .liquidGlass(backdrop, quality, CircleShape, radius = 12.dp)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Medium
                ),
                color = tint
            )
        }
    }

    /** VLC-style folder card: preview frame, folder name and video count. */
    @Composable
    private fun FolderRow(folder: VideoFolder, onClick: () -> Unit) {
        val preview = folder.videos.firstOrNull()
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .clickable(onClick = onClick)
                .padding(horizontal = 6.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (preview != null) {
                VideoThumbnail(
                    uri = preview.thumbnailUri ?: preview.uri,
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    folder.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = Mist,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    "${folder.videos.size} videos",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MistDim
                )
            }
            ChevronGlyph(tint = MistDim, down = false)
        }
    }

    /** Back button + folder title for the drilled-in folder list. */
    @Composable
    private fun FolderHeader(
        name: String,
        count: Int,
        onBack: () -> Unit,
        backdrop: Backdrop,
        quality: GlassQuality
    ) {
        Row(
            Modifier.graphicsLayer { clip = false },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                Modifier
                    .size(42.dp)
                    .videoGlassDrag(onBack)
                    .clip(CircleShape)
                    .liquidGlass(backdrop, quality, CircleShape, radius = 14.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = Mist,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column(Modifier.weight(1f)) {
                Text(
                    name,
                    style = MaterialTheme.typography.titleMedium,
                    color = Mist,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    "$count videos",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MistDim
                )
            }
        }
    }

    @Composable
    private fun VideoRow(video: VideoItem, onClick: () -> Unit) {
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .clickable(onClick = onClick)
                .padding(horizontal = 6.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            VideoThumbnail(
                uri = video.thumbnailUri ?: video.uri,
                modifier = Modifier
                    .size(50.dp)
                    .clip(RoundedCornerShape(11.dp))
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    video.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = Mist,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    "Video \u00B7 ${video.durationLabel}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MistDim
                )
            }
            TransportGlyph(GlyphType.Play, MistDim, size = 18)
        }
    }

    @Composable
    private fun SectionLabel(text: String) {
        Text(
            text.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = MistDim,
            modifier = Modifier.padding(start = 4.dp, top = 14.dp, bottom = 6.dp)
        )
    }

    /** One song. Uses a cheap pressed highlight instead of a per-row glass shader. */
    @OptIn(ExperimentalFoundationApi::class)
    @Composable
    private fun SongRow(
        track: Track,
        index: Int,
        onClick: () -> Unit,
        onLongClick: (() -> Unit)? = null,
        animateEntrance: Boolean = true,
        compact: Boolean = false,
        leadingInset: Int = 0,
        trailing: (@Composable () -> Unit)? = null
    ) {
        val source = remember { MutableInteractionSource() }
        val pressed by source.collectIsPressedAsState()

        Row(
            Modifier
                .fillMaxWidth()
                .padding(start = leadingInset.dp)
                .entrance(index, animateEntrance, travel = 18f)
                .clip(RoundedCornerShape(14.dp))
                .background(
                    if (pressed) Color.White.copy(alpha = 0.07f) else Color.Transparent
                )
                .pressScale(source)
                .combinedClickable(
                    interactionSource = source,
                    indication = null,
                    onClick = onClick,
                    onLongClick = onLongClick
                )
                .padding(horizontal = 6.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SongArtwork(
                trackId = track.id,
                uri = track.artworkUri,
                modifier = Modifier
                    .size(if (compact) 38.dp else 50.dp)
                    .clip(RoundedCornerShape(if (compact) 9.dp else 11.dp)),
                maxPx = 256
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    track.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = Mist,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(1.dp))
                Text(
                    if (compact) track.artist else "${track.artist} \u00B7 ${track.album}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MistDim,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(8.dp))
            Text(track.durationLabel, style = MaterialTheme.typography.labelSmall, color = MistDim)
            if (trailing != null) {
                Spacer(Modifier.width(2.dp))
                trailing()
            }
        }
    }

    /** Compact trailing action used to drop a song out of a playlist. */
    @Composable
    private fun RemoveTrackButton(onClick: () -> Unit) {
        Box(
            Modifier
                .size(32.dp)
                .clip(RoundedCornerShape(50))
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Remove from playlist",
                tint = MistDim,
                modifier = Modifier.size(15.dp)
            )
        }
    }

    /** Artist row that expands in place to reveal that artist's songs. */
    @Composable
    private fun ArtistBlock(
        artist: ArtistGroup,
        index: Int,
        animateEntrance: Boolean,
        expanded: Boolean,
        onToggle: () -> Unit,
        onPlay: (List<Track>, Int) -> Unit
    ) {
        val source = remember { MutableInteractionSource() }
        val pressed by source.collectIsPressedAsState()

        Column(
            Modifier
                .fillMaxWidth()
                .entrance(index, enabled = animateEntrance, travel = 18f)
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        if (pressed) Color.White.copy(alpha = 0.07f) else Color.Transparent
                    )
                    .pressScale(source)
                    .clickable(interactionSource = source, indication = null, onClick = onToggle)
                    .padding(horizontal = 6.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SongArtwork(
                    trackId = artist.tracks.firstOrNull()?.id,
                    uri = artist.artworkUri,
                    modifier = Modifier
                        .size(50.dp)
                        .clip(CircleShape),
                    maxPx = 256
                )
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        artist.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = Mist,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        "${artist.albumCount} albums \u00B7 ${artist.tracks.size} songs",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MistDim
                    )
                }
                ChevronGlyph(tint = MistDim, down = expanded)
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(
                    animationSpec = spring(dampingRatio = 0.82f, stiffness = 380f),
                    expandFrom = Alignment.Top
                ) + fadeIn(animationSpec = tween(180)),
                exit = shrinkVertically(
                    animationSpec = spring(dampingRatio = 0.9f, stiffness = 500f),
                    shrinkTowards = Alignment.Top
                ) + fadeOut(animationSpec = tween(120))
            ) {
                Column(Modifier.padding(start = 14.dp)) {
                    artist.tracks.forEachIndexed { trackIndex, track ->
                        SongRow(
                            track = track,
                            index = 0,
                            animateEntrance = false,
                            compact = true,
                            onClick = { onPlay(artist.tracks, trackIndex) }
                        )
                    }
                }
            }
        }
    }

    /** Square album tile, Apple Music style. */
    @Composable
    private fun AlbumTile(
        album: AlbumGroup,
        index: Int,
        animateEntrance: Boolean,
        modifier: Modifier = Modifier,
        onClick: () -> Unit
    ) {
        val source = remember { MutableInteractionSource() }
        Column(
            modifier
                .entrance(index, enabled = animateEntrance, travel = 22f)
                .clip(RoundedCornerShape(16.dp))
                .pressScale(source, 0.955f)
                .clickable(interactionSource = source, indication = null, onClick = onClick)
                .padding(4.dp)
        ) {
            SongArtwork(
                trackId = album.tracks.firstOrNull()?.id,
                uri = album.artworkUri,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(12.dp)),
                maxPx = 420
            )
            Spacer(Modifier.height(7.dp))
            Text(
                album.name,
                style = MaterialTheme.typography.titleMedium,
                color = Mist,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                album.artist,
                style = MaterialTheme.typography.bodyMedium,
                color = MistDim,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(4.dp))
        }
    }

    @Composable
    private fun EmptyState(
        scanned: Boolean,
        error: String?,
        onScan: () -> Unit,
        backdrop: Backdrop,
        quality: GlassQuality
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(top = 12.dp)
                .liquidGlass(backdrop, quality, RoundedCornerShape(26.dp), radius = 22.dp)
                .padding(20.dp)
        ) {
            Text(
                if (scanned) "Nothing here yet" else "Your library is waiting",
                style = MaterialTheme.typography.titleMedium,
                color = Mist
            )
            Spacer(Modifier.height(6.dp))
            Text(
                error ?: if (scanned) {
                    "No supported audio files (MP3, FLAC, OGG, WAV, M4A) were found on this device."
                } else {
                    "Grant audio access, then scan to list the music stored on this device."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MistDim
            )
            Spacer(Modifier.height(16.dp))
            val source = remember { MutableInteractionSource() }
            Box(
                Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Accent.copy(alpha = 0.18f))
                    .pressScale(source, 0.96f)
                    .clickable(interactionSource = source, indication = null, onClick = onScan)
                    .padding(horizontal = 20.dp, vertical = 10.dp)
            ) {
                Text("Scan device", color = Accent, fontWeight = FontWeight.Medium)
            }
        }
    }

    /** Row that opens a small inline field to name a new playlist. */
    @Composable
    private fun NewPlaylistRow(
        onCreate: (String) -> Unit,
        backdrop: Backdrop,
        quality: GlassQuality
    ) {
        var naming by remember { mutableStateOf(false) }
        var draft by remember { mutableStateOf("") }
        val source = remember { MutableInteractionSource() }

        if (!naming) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .liquidGlass(backdrop, quality, RoundedCornerShape(14.dp), radius = 12.dp)
                    .pressScale(source, 0.97f)
                    .clickable(interactionSource = source, indication = null) { naming = true }
                    .padding(horizontal = 14.dp, vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "ï¼‹  New playlist",
                    style = MaterialTheme.typography.titleMedium,
                    color = Accent
                )
            }
        } else {
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .liquidGlass(backdrop, quality, RoundedCornerShape(14.dp), radius = 12.dp)
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.weight(1f)) {
                    if (draft.isEmpty()) {
                        Text(
                            "Playlist name",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MistDim
                        )
                    }
                    BasicTextField(
                        value = draft,
                        onValueChange = { draft = it },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = Mist),
                        cursorBrush = SolidColor(Accent),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Text(
                    "Create",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (draft.isBlank()) MistDim else Accent,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable(enabled = draft.isNotBlank()) {
                            onCreate(draft)
                            draft = ""
                            naming = false
                        }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                )
                Text(
                    "Cancel",
                    style = MaterialTheme.typography.labelSmall,
                    color = MistDim,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable {
                            draft = ""
                            naming = false
                        }
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                )
            }
        }
    }

    /** A playlist row that expands to its songs, with delete on long-press. */
    @OptIn(ExperimentalFoundationApi::class)
    @Composable
    private fun PlaylistBlock(
        item: ResolvedPlaylist,
        index: Int,
        animateEntrance: Boolean,
        onPlay: (List<Track>, Int) -> Unit,
        onRequestDelete: () -> Unit,
        onRemoveTrack: (Track) -> Unit,
        onLongPressTrack: (Track) -> Unit
    ) {
        val source = remember { MutableInteractionSource() }
        val pressed by source.collectIsPressedAsState()
        var expanded by remember { mutableStateOf(false) }

        Column(
            Modifier
                .fillMaxWidth()
                .entrance(index, enabled = animateEntrance, travel = 18f)
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (pressed) Color.White.copy(alpha = 0.07f) else Color.Transparent)
                    .pressScale(source)
                    .combinedClickable(
                        interactionSource = source,
                        indication = null,
                        onClick = { expanded = !expanded },
                        onLongClick = onRequestDelete
                    )
                    .padding(horizontal = 6.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SongArtwork(
                    trackId = item.tracks.firstOrNull()?.id,
                    uri = item.tracks.firstOrNull()?.artworkUri,
                    modifier = Modifier
                        .size(50.dp)
                        .clip(RoundedCornerShape(11.dp)),
                    maxPx = 256
                )
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        item.playlist.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = Mist,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        "${item.tracks.size} songs",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MistDim
                    )
                }
                ChevronGlyph(tint = MistDim, down = expanded)
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(
                    animationSpec = spring(dampingRatio = 0.82f, stiffness = 380f),
                    expandFrom = Alignment.Top
                ) + fadeIn(animationSpec = tween(180)),
                exit = shrinkVertically(
                    animationSpec = spring(dampingRatio = 0.9f, stiffness = 500f),
                    shrinkTowards = Alignment.Top
                ) + fadeOut(animationSpec = tween(120))
            ) {
                Column(Modifier.padding(start = 14.dp)) {
                    item.tracks.forEachIndexed { trackIndex, track ->
                        SongRow(
                            track = track,
                            index = 0,
                            animateEntrance = false,
                            compact = true,
                            onClick = { onPlay(item.tracks, trackIndex) }
                        )
                    }
                }
            }
        }
    }
