package com.glasswave.playback

import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.session.MediaController
import com.glasswave.data.Track
import com.glasswave.data.VideoItem

/** Turns library tracks into Media3 queue items and starts playback from the tapped row. */
object PlaybackActions {

    fun play(controller: MediaController?, tracks: List<Track>, startIndex: Int) {
        if (controller == null || tracks.isEmpty()) return
        val items = tracks.map { it.toMediaItem() }
        controller.setMediaItems(items, startIndex.coerceIn(0, items.lastIndex), 0L)
        controller.prepare()
        controller.play()
    }

    /** Queues [track] right after the current item (long-press "Play next"). */
    fun playNext(controller: MediaController?, track: Track) {
        if (controller == null) return
        val index = (controller.currentMediaItemIndex + 1)
            .coerceIn(0, controller.mediaItemCount)
        controller.addMediaItem(index, track.toMediaItem())
    }

    /** Appends [track] to the end of the queue. */
    fun addToQueue(controller: MediaController?, track: Track) {
        controller?.addMediaItem(track.toMediaItem())
    }

    /** Plays a video file through the same player; the player UI swaps in a PlayerView. */
    fun playVideos(controller: MediaController?, videos: List<VideoItem>, startIndex: Int) {
        if (controller == null || videos.isEmpty()) return
        val items = videos.map { video ->
            MediaItem.Builder()
                .setMediaId("video:${video.uri}")
                .setUri(video.uri)
                .setMimeType("video/mp4")
                .setMediaMetadata(
                    MediaMetadata.Builder()
                        .setTitle(video.title)
                        .setIsBrowsable(false)
                        .setIsPlayable(true)
                        .build()
                )
                .build()
        }
        controller.setMediaItems(items, startIndex.coerceIn(0, items.lastIndex), 0L)
        controller.prepare()
        controller.play()
    }

    private fun Track.toMediaItem(): MediaItem =
        MediaItem.Builder()
            .setMediaId(id.toString())
            .setUri(uri)
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(title)
                    .setArtist(artist)
                    .setAlbumTitle(album)
                    .setArtworkUri(artworkUri)
                    .setIsBrowsable(false)
                    .setIsPlayable(true)
                    .build()
            )
            .build()
}
