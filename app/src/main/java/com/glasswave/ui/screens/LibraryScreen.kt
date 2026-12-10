package com.glasswave.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.glasswave.data.AlbumGroup
import com.glasswave.data.ArtistGroup
import com.glasswave.data.GlassQuality
import com.glasswave.data.Track
import com.glasswave.ui.LibraryState
import com.glasswave.ui.glass.Artwork
import com.glasswave.ui.glass.ChevronGlyph
import com.glasswave.ui.glass.GlassTabBar
import com.glasswave.ui.glass.LiquidButton
import com.glasswave.ui.glass.SearchGlyph
import com.glasswave.ui.glass.entrance
import com.glasswave.ui.glass.liquidGlass
import com.glasswave.ui.glass.pressScale
import com.glasswave.ui.theme.Accent
import com.glasswave.ui.theme.Mist
import com.glasswave.ui.theme.MistDim
import com.kyant.backdrop.Backdrop
import kotlinx.coroutines.delay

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
    Playlists("Playlists")
}

@Composable
fun LibraryScreen(
    state: LibraryState,
    backdrop: Backdrop,
    quality: GlassQuality,
    onScan: () -> Unit,
    onPlay: (List<Track>, Int) -> Unit,
    onOpenSettings: () -> Unit,
    onCreatePlaylist: (String) -> String?,
    onAddToPlaylist: (String, Long) -> Unit,
    onDeletePlaylist: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val visible = state.visibleTracks
    var addTarget by remember { mutableStateOf<Track?>(null) }

    // Entrance animation only plays for the first screenful. When the user flings the list,
    // items must appear instantly — fading them in made fast scrolling feel like waiting.
    val listState = rememberLazyListState()
    var allowEntrance by remember { mutableStateOf(true) }
    LaunchedEffect(listState) {
        snapshotFlow { listState.firstVisibleItemIndex }
            .collect { if (it > 0) allowEntrance = false }
    }
    var section by rememberSaveable { mutableStateOf(LibrarySection.Songs) }
    var openArtists by remember { mutableStateOf(emptySet<String>()) }

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 48.dp, bottom = 132.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        item(key = "header", contentType = "header") {
            // Title + settings only. Search lives at the bottom of the screen next to the
            // mini player, so it stays reachable one-handed and the header stays clean.
            LibraryHeader(
                songCount = state.tracks.size,
                artistCount = state.artists.size,
                backdrop = backdrop,
                quality = quality,
                onOpenSettings = onOpenSettings
            )
        }

        item(key = "tabs", contentType = "tabs") {
            Spacer(Modifier.height(12.dp))
            GlassTabBar(
                tabs = LibrarySection.entries.map { it.label },
                selected = section.ordinal,
                onSelect = { section = LibrarySection.entries[it] },
                backdrop = backdrop,
                quality = quality
            )
            Spacer(Modifier.height(6.dp))
        }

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
        } else if (visible.isEmpty()) {
            item(key = "empty", contentType = "status") {
                EmptyState(
                    scanned = state.scanned,
                    error = state.error,
                    onScan = onScan,
                    backdrop = backdrop,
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
                            onLongClick = { addTarget = track }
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
                    item(key = "playlists-label", contentType = "label") {
                        SectionLabel("${state.resolvedPlaylists.size} playlists")
                    }
                    item(key = "playlist-new", contentType = "playlist") {
                        NewPlaylistRow(onCreate = { name -> onCreatePlaylist(name) })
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
                            onDelete = { onDeletePlaylist(item.playlist.id) }
                        )
                    }
                }
            }
        }
    }

    addTarget?.let { track ->
        AddToPlaylistSheet(
            track = track,
            playlists = state.resolvedPlaylists.map { it.playlist },
            onCreatePlaylist = { name -> onCreatePlaylist(name) },
            onAdd = { playlistId ->
                onAddToPlaylist(playlistId, track.id)
                addTarget = null
            },
            onDismiss = { addTarget = null }
        )
    }
}

@Composable
private fun LibraryHeader(
    songCount: Int,
    artistCount: Int,
    backdrop: Backdrop,
    quality: GlassQuality,
    onOpenSettings: () -> Unit
) {
    // Title on the left, a single round glass settings button on the right. Search is not
    // here any more - it lives in the bottom bar next to the mini player. No pill around the
    // title and no outline of any kind.
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(
                "Library",
                style = MaterialTheme.typography.displaySmall,
                color = Mist
            )
            Spacer(Modifier.height(2.dp))
            Text(
                if (songCount == 0) "Your music" else "$songCount songs · $artistCount artists",
                style = MaterialTheme.typography.bodyMedium,
                color = MistDim
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            LiquidButton(
                backdrop = backdrop,
                quality = quality,
                size = 44.dp,
                onClick = onOpenSettings
            ) {
                SettingsGlyph(tint = Mist)
            }
        }
    }
}

/** Minimal two-slider "settings" mark. Bright by default so it is never invisible. */
@Composable
private fun SettingsGlyph(tint: Color, modifier: Modifier = Modifier) {
    androidx.compose.foundation.Canvas(modifier.size(18.dp)) {
        val w = size.width
        val h = size.height
        val stroke = w * 0.12f
        listOf(0.32f, 0.68f).forEachIndexed { index, y ->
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
                radius = stroke * 1.4f,
                center = androidx.compose.ui.geometry.Offset(knobX, h * y)
            )
        }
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

/**
 * Floating glass search input.
 *
 * Lives above the bottom bar (mini player + search button) rather than under the title, so
 * the library header keeps just the title and the settings button. Public because MainActivity
 * owns the open/closed state for the whole bottom area.
 */
@Composable
fun GlassSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    backdrop: Backdrop,
    quality: GlassQuality,
    modifier: Modifier = Modifier,
    autoFocus: Boolean = true
) {
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current

    LaunchedEffect(Unit) {
        if (autoFocus) {
            // One frame of slack so the field is attached before focus is requested.
            delay(120)
            runCatching { focusRequester.requestFocus() }
            keyboard?.show()
        }
    }

    Row(
        modifier
            .fillMaxWidth()
            .liquidGlass(backdrop, quality, RoundedCornerShape(18.dp), radius = 18.dp)
            .padding(start = 14.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SearchGlyph(if (query.isEmpty()) MistDim else Accent, size = 18)
        Spacer(Modifier.width(10.dp))
        Box(
            Modifier
                .weight(1f)
                .padding(vertical = 12.dp)
        ) {
            if (query.isEmpty()) {
                Text(
                    "Artists, songs, albums",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MistDim
                )
            }
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = Mist),
                cursorBrush = SolidColor(Accent),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { keyboard?.hide() })
            )
        }
        if (query.isNotEmpty()) {
            Box(
                Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .clickable { onQueryChange("") },
                contentAlignment = Alignment.Center
            ) {
                Text("×", style = MaterialTheme.typography.titleMedium, color = MistDim)
            }
        }
    }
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
    leadingInset: Int = 0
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
        Artwork(
            trackId = track.id,
            uri = track.artworkUri,
            label = track.title,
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
                if (compact) track.artist else "${track.artist} · ${track.album}",
                style = MaterialTheme.typography.bodyMedium,
                color = MistDim,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.width(8.dp))
        Text(track.durationLabel, style = MaterialTheme.typography.labelSmall, color = MistDim)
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
            Artwork(
                trackId = artist.tracks.firstOrNull()?.id,
                uri = artist.artworkUri,
                label = artist.name,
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
                    "${artist.albumCount} albums · ${artist.tracks.size} songs",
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
        Artwork(
            trackId = album.tracks.firstOrNull()?.id,
            uri = album.artworkUri,
            label = album.name,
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
private fun NewPlaylistRow(onCreate: (String) -> Unit) {
    var naming by remember { mutableStateOf(false) }
    var draft by remember { mutableStateOf("") }
    val source = remember { MutableInteractionSource() }

    if (!naming) {
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(Accent.copy(alpha = 0.14f))
                .pressScale(source, 0.97f)
                .clickable(interactionSource = source, indication = null) { naming = true }
                .padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "＋  New playlist",
                style = MaterialTheme.typography.titleMedium,
                color = Accent
            )
        }
    } else {
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(Color.White.copy(alpha = 0.08f))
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
    onDelete: () -> Unit
) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    var expanded by remember { mutableStateOf(false) }
    var confirmingDelete by remember { mutableStateOf(false) }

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
                    onLongClick = { confirmingDelete = true }
                )
                .padding(horizontal = 6.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Artwork(
                trackId = item.tracks.firstOrNull()?.id,
                uri = item.tracks.firstOrNull()?.artworkUri,
                label = item.playlist.name,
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
                if (item.tracks.isEmpty()) {
                    Text(
                        "No songs yet. Long-press a song to add it here.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MistDim,
                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp)
                    )
                } else {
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

    if (confirmingDelete) {
        Dialog(onDismissRequest = { confirmingDelete = false }) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(com.glasswave.ui.theme.InkElevated.copy(alpha = 0.97f))
                    .padding(20.dp)
            ) {
                Text(
                    "Delete \"${item.playlist.name}\"?",
                    style = MaterialTheme.typography.titleMedium,
                    color = Mist
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "The songs stay on your device. Only the playlist is removed.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MistDim
                )
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Spacer(Modifier.weight(1f))
                    Text(
                        "Cancel",
                        style = MaterialTheme.typography.labelSmall,
                        color = MistDim,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable { confirmingDelete = false }
                            .padding(horizontal = 14.dp, vertical = 9.dp)
                    )
                    Text(
                        "Delete",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFFF6B6B),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color(0xFFFF6B6B).copy(alpha = 0.14f))
                            .clickable {
                                confirmingDelete = false
                                onDelete()
                            }
                            .padding(horizontal = 16.dp, vertical = 9.dp)
                    )
                }
            }
        }
    }
}

/**
 * Bottom sheet listing playlists for "add to playlist", with an inline create field.
 * A plain Dialog keeps this dependency-free.
 */
@Composable
private fun AddToPlaylistSheet(
    track: Track,
    playlists: List<Playlist>,
    onCreatePlaylist: (String) -> String?,
    onAdd: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var draft by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(26.dp))
                .background(com.glasswave.ui.theme.InkElevated.copy(alpha = 0.97f))
                .padding(18.dp)
        ) {
            Text(
                track.title,
                style = MaterialTheme.typography.titleMedium,
                color = Mist,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                "Add to playlist",
                style = MaterialTheme.typography.bodyMedium,
                color = MistDim
            )
            Spacer(Modifier.height(12.dp))

            Column(
                Modifier
                    .heightIn(max = 260.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                playlists.forEach { playlist ->
                    Text(
                        playlist.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = Mist,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onAdd(playlist.id) }
                            .padding(horizontal = 10.dp, vertical = 12.dp)
                    )
                }
            }

            Spacer(Modifier.height(10.dp))
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.White.copy(alpha = 0.08f))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.weight(1f)) {
                    if (draft.isEmpty()) {
                        Text(
                            "New playlist",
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
                    "Add",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (draft.isBlank()) MistDim else Accent,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable(enabled = draft.isNotBlank()) {
                            // Create, then immediately drop this song into it.
                            onCreatePlaylist(draft)?.let(onAdd)
                            draft = ""
                        }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }
    }
}
