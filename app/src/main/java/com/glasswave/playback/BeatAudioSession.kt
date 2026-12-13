package com.glasswave.playback

/**
 * Shares the live ExoPlayer audio session with the UI.
 *
 * The playback service and the activity run in the same process, so the Experimental Lab's
 * beat pulse can attach a Visualizer to the exact session producing the music.
 */
object BeatAudioSession {
    @Volatile
    var audioSessionId: Int = 0
}
