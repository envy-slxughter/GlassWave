package com.glasswave.playback

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.Timeline
import androidx.media3.session.MediaController
import java.util.UUID
import kotlinx.coroutines.delay

data class NowPlayingState(
    val hasItem: Boolean = false,
    val isPlaying: Boolean = false,
    // Play/pause intent, updated instantly by the Player.Listener below. The icon follows
    // this instead of isPlaying (which waits for audio focus to settle).
    val playWhenReady: Boolean = false,
    val title: String = "",
    val artist: String = "",
    val artworkUri: Uri? = null,
    // MediaStore audio id, carried through MediaItem.mediaId. Used to load the song's own
    // thumbnail (and its embedded picture) instead of only the legacy album-art URI.
    val trackId: Long? = null,
    // True when the current item is an MP4 played from the Videos tab.
    val isVideo: Boolean = false,
    // The MP4's document/content URI, recovered from the "video:<uri>" media id.
    val videoUri: Uri? = null,
    val durationMs: Long = 0L,
    val shuffle: Boolean = false,
    val repeatMode: Int = Player.REPEAT_MODE_OFF
)

/**
 * Polls the Media3 controller into a [State] holder.
 *
 * Returning the holder rather than the value is deliberate: the caller passes it down and
 * only the player UI reads it. Reading it here in the root would re-compose the whole app
 * (library list included) twice a second, which is what made scrolling feel rough.
 *
 * Play/pause changes are pushed by a listener instead of polled, and the position is NOT
 * part of this state (see [rememberPlaybackPosition]) so glass shaders stay cached.
 */
@Composable
fun rememberNowPlayingState(controller: MediaController?): State<NowPlayingState> {
    val state = remember { mutableStateOf(NowPlayingState()) }

    // Immediate updates: the icon flips on the same frame as the tap.
    DisposableEffect(controller) {
        val listener = object : Player.Listener {
            override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
                state.value = state.value.copy(playWhenReady = playWhenReady)
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                state.value = state.value.copy(isPlaying = isPlaying)
            }
        }
        controller?.addListener(listener)
        onDispose { controller?.removeListener(listener) }
    }

    LaunchedEffect(controller) {
        if (controller == null) {
            state.value = NowPlayingState()
            return@LaunchedEffect
        }

        while (true) {
            val item: MediaItem? = controller.currentMediaItem
            val metadata = item?.mediaMetadata
            // No position here: equal values mean no recomposition at all.
            state.value = NowPlayingState(
                hasItem = item != null,
                isPlaying = controller.isPlaying,
                playWhenReady = controller.playWhenReady,
                title = metadata?.title?.toString() ?: "Nothing playing",
                artist = metadata?.artist?.toString() ?: "Local library",
                artworkUri = metadata?.artworkUri,
                trackId = item?.mediaId?.toLongOrNull(),
                isVideo = item?.mediaId?.startsWith("video:") == true,
                videoUri = item?.mediaId
                    ?.takeIf { it.startsWith("video:") }
                    ?.removePrefix("video:")
                    ?.let { Uri.parse(it) },
                durationMs = controller.duration.coerceAtLeast(0L),
                shuffle = controller.shuffleModeEnabled,
                repeatMode = controller.repeatMode
            )
            delay(500)
        }
    }
    return state
}

/**
 * Fast position polling, isolated from [rememberNowPlayingState].
 *
 * Only the scrubber and its labels read this, so 100ms updates never touch the glass
 * layers or the rest of the player UI.
 */
@Composable
fun rememberPlaybackPosition(controller: MediaController?): State<Long> {
    val position = remember { mutableStateOf(0L) }
    LaunchedEffect(controller) {
        if (controller == null) {
            position.value = 0L
            return@LaunchedEffect
        }
        while (true) {
            position.value = controller.currentPosition.coerceAtLeast(0L)
            delay(100L)
        }
    }
    return position
}

/** One entry in the player queue, as shown by the Up Next sheet. */
data class QueueEntry(
    val index: Int,
    val mediaId: String,
    val title: String,
    val artist: String,
    val trackId: Long?,
    val artworkUri: Uri?,
    /** Immutable identity for drag tracking; never derived from the list position. */
    val uid: String = UUID.randomUUID().toString()
)

/** Queue snapshot: every media item plus which one is playing. */
data class QueueState(
    val entries: List<QueueEntry> = emptyList(),
    val currentIndex: Int = 0
)

/**
 * Mirrors ExoPlayer's playlist order into Compose state.
 *
 * Timeline events cover insertions, removals and moves, so the Up Next sheet always shows
 * the same order the player will actually play.
 */
@Composable
fun rememberQueue(controller: MediaController?): State<QueueState> {
    val queue = remember { mutableStateOf(QueueState()) }

    DisposableEffect(controller) {
        fun refresh() {
            if (controller == null) {
                queue.value = QueueState()
                return
            }
            val entries = buildList {
                for (i in 0 until controller.mediaItemCount) {
                    val item = controller.getMediaItemAt(i)
                    val metadata = item.mediaMetadata
                    add(
                        QueueEntry(
                            index = i,
                            mediaId = item.mediaId,
                            title = metadata.title?.toString() ?: "Unknown",
                            artist = metadata.artist?.toString() ?: "",
                            trackId = item.mediaId.toLongOrNull(),
                            artworkUri = metadata.artworkUri
                        )
                    )
                }
            }
            queue.value = QueueState(
                entries = entries,
                currentIndex = controller.currentMediaItemIndex.coerceAtLeast(0)
            )
        }
        val listener = object : Player.Listener {
            override fun onTimelineChanged(timeline: Timeline, reason: Int) = refresh()
            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) = refresh()
        }
        controller?.addListener(listener)
        refresh()
        onDispose { controller?.removeListener(listener) }
    }
    return queue
}
