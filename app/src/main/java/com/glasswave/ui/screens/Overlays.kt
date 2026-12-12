package com.glasswave.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.glasswave.data.GlassQuality
import com.glasswave.data.Playlist
import com.glasswave.data.Track
import com.glasswave.ui.glass.SongArtwork
import com.glasswave.ui.glass.liquidGlass
import com.glasswave.ui.theme.Accent
import com.glasswave.ui.theme.GlassTheme
import com.glasswave.ui.theme.Mist
import com.glasswave.ui.theme.MistDim
import com.kyant.backdrop.Backdrop

/**
 * What the long-press song menu was opened on.
 *
 * [playlistId] is set when the song is inside a custom playlist, [fromLiked] when it is in
 * Liked Songs; either context adds its own "remove" action.
 */
data class SongMenuTarget(
    val track: Track,
    val isLiked: Boolean = false,
    val playlistId: String? = null,
    val fromLiked: Boolean = false
)

/**
 * Shared full-screen scrim for modal overlays. Rendered at the top of the root Box (see
 * MainActivity), so it always sits above the mini-player and floating header.
 */
@Composable
fun GlassOverlayScrim(
    onDismiss: () -> Unit,
    contentAlignment: Alignment = Alignment.Center,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.45f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            ),
        contentAlignment = contentAlignment,
        content = content
    )
}

/**
 * Long-press song menu: context actions plus a Like toggle and, inside a playlist, a
 * Remove action. Styled with liquid glass like the rest of the overlays.
 */
@Composable
fun SongMenuOverlay(
    target: SongMenuTarget,
    onDismiss: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onToggleLike: () -> Unit,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
    onRemoveFromPlaylist: (() -> Unit)?,
    onRemoveFromLiked: (() -> Unit)?,
    backdrop: Backdrop,
    quality: GlassQuality
) {
    GlassOverlayScrim(onDismiss = onDismiss, contentAlignment = Alignment.BottomCenter) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .clip(RoundedCornerShape(28.dp))
                .liquidGlass(backdrop, quality, RoundedCornerShape(28.dp), radius = 24.dp)
                // Swallow taps so they never reach the scrim behind the card.
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {}
                .padding(18.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SongArtwork(
                    trackId = target.track.id,
                    uri = target.track.artworkUri,
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(12.dp)),
                    maxPx = 160
                )
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        target.track.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = Mist,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        target.track.artist,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MistDim,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            MenuAction(text = "Add to playlist", onClick = onAddToPlaylist)
            MenuAction(text = "Play next", onClick = onPlayNext)
            MenuAction(text = "Add to queue", onClick = onAddToQueue)
            MenuAction(
                text = if (target.isLiked) "Remove from Liked Songs" else "Like song",
                tint = if (target.isLiked) Accent else Mist,
                onClick = onToggleLike
            )
            if (onRemoveFromPlaylist != null) {
                MenuAction(
                    text = "Remove from playlist",
                    tint = Color(0xFFFF6B6B),
                    onClick = onRemoveFromPlaylist
                )
            }
            if (onRemoveFromLiked != null) {
                MenuAction(
                    text = "Remove from Liked Songs",
                    tint = Color(0xFFFF6B6B),
                    onClick = onRemoveFromLiked
                )
            }
        }
    }
}

@Composable
private fun MenuAction(
    text: String,
    onClick: () -> Unit,
    tint: Color = Mist
) {
    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 13.dp)
    ) {
        Text(text, style = MaterialTheme.typography.titleMedium, color = tint)
    }
}

/**
 * Bottom sheet listing playlists for "add to playlist", with an inline create field.
 * The playlist list scrolls with comfortable bottom padding so long lists stay reachable.
 */
@Composable
fun AddToPlaylistOverlay(
    track: Track,
    playlists: List<Playlist>,
    onCreatePlaylist: (String) -> String?,
    onAdd: (String) -> Unit,
    onDismiss: () -> Unit,
    backdrop: Backdrop,
    quality: GlassQuality
) {
    var draft by remember { mutableStateOf("") }

    GlassOverlayScrim(onDismiss = onDismiss, contentAlignment = Alignment.BottomCenter) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .clip(RoundedCornerShape(26.dp))
                .liquidGlass(backdrop, quality, RoundedCornerShape(26.dp), radius = 22.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {}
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
                    .padding(bottom = 8.dp)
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
                    .background(GlassTheme.overlay(0.08f))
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

/** Full-screen glass confirmation used for destructive playlist actions. */
@Composable
fun DeletePlaylistDialog(
    playlistName: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    backdrop: Backdrop,
    quality: GlassQuality
) {
    GlassOverlayScrim(onDismiss = onDismiss, contentAlignment = Alignment.Center) {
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
                "Delete \"$playlistName\"?",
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
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Spacer(Modifier.weight(1f))
                GlassActionPill(
                    text = "Cancel",
                    tint = MistDim,
                    onClick = onDismiss,
                    backdrop = backdrop,
                    quality = quality
                )
                GlassActionPill(
                    text = "Delete",
                    tint = Color(0xFFFF6B6B),
                    onClick = onConfirm,
                    backdrop = backdrop,
                    quality = quality
                )
            }
        }
    }
}

/** Rounded liquid-glass action pill used inside dialogs. */
@Composable
private fun GlassActionPill(
    text: String,
    tint: Color,
    onClick: () -> Unit,
    backdrop: Backdrop,
    quality: GlassQuality
) {
    Box(
        Modifier
            .clip(RoundedCornerShape(50))
            .liquidGlass(backdrop, quality, RoundedCornerShape(50), radius = 12.dp)
            .background(tint.copy(alpha = 0.14f))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 9.dp)
    ) {
        Text(text, style = MaterialTheme.typography.labelSmall, color = tint)
    }
}
