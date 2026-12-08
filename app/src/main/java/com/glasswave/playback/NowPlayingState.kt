package com.glasswave.playback

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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

/** Polls the Media3 controller into Compose state (position updates while playing). */
@Composable
fun rememberNowPlaying(controller: MediaController?): NowPlayingState {
    var state by remember { mutableStateOf(NowPlayingState()) }

    LaunchedEffect(controller) {
        if (controller == null) {
            state = NowPlayingState()
            return@LaunchedEffect
        }
        while (true) {
            val item: MediaItem? = controller.currentMediaItem
            val metadata = item?.mediaMetadata
            state = NowPlayingState(
                hasItem = item != null,
                isPlaying = controller.isPlaying,
                title = metadata?.title?.toString() ?: "Nothing playing",
                artist = metadata?.artist?.toString() ?: "Local library",
                artworkUri = metadata?.artworkUri,
                positionMs = controller.currentPosition.coerceAtLeast(0L),
                durationMs = controller.duration.coerceAtLeast(0L),
                shuffle = controller.shuffleModeEnabled,
                repeatMode = controller.repeatMode
            )
            delay(500)
        }
    }
    return state
}
