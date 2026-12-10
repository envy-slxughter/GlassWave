package com.glasswave.playback

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.LaunchedEffect
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import kotlinx.coroutines.delay

data class NowPlayingState(
    val hasItem: Boolean = false,
    val trackId: Long? = null,
    val isPlaying: Boolean = false,
    val title: String = "",
    val artist: String = "",
    val artworkUri: Uri? = null,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffle: Boolean = false,
    val repeatMode: Int = Player.REPEAT_MODE_OFF
) {
    val progress: Float
        get() = if (durationMs > 0L) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f
}

/**
 * Polls the Media3 controller into a [State] holder.
 *
 * Returning the holder rather than the value is deliberate: the caller passes it down and
 * only the player UI reads it. Reading it here in the root would re-compose the whole app
 * (library list included) twice a second, which is what made scrolling feel rough.
 */
@Composable
fun rememberNowPlayingState(controller: MediaController?): State<NowPlayingState> {
    val state = remember { mutableStateOf(NowPlayingState()) }

    LaunchedEffect(controller) {
        if (controller == null) {
            state.value = NowPlayingState()
            return@LaunchedEffect
        }

        // A playing track needs a smooth progress bar; a paused one does not.
        while (true) {
            val item: MediaItem? = controller.currentMediaItem
            val metadata = item?.mediaMetadata
            state.value = NowPlayingState(
                hasItem = item != null,
                // PlaybackActions stores the library track id as the media id, so the player
                // and the app backdrop can ask MediaStore for the same thumbnail the rows use.
                trackId = item?.mediaId?.toLongOrNull(),
                isPlaying = controller.isPlaying,
                title = metadata?.title?.toString() ?: "Nothing playing",
                artist = metadata?.artist?.toString() ?: "Local library",
                artworkUri = metadata?.artworkUri,
                positionMs = controller.currentPosition.coerceAtLeast(0L),
                durationMs = controller.duration.coerceAtLeast(0L),
                shuffle = controller.shuffleModeEnabled,
                repeatMode = controller.repeatMode
            )
            delay(if (controller.isPlaying) 500 else 1000)
        }
    }
    return state
}
