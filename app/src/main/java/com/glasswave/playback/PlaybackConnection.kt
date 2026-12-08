package com.glasswave.playback

import android.content.ComponentName
import android.content.Context
import androidx.core.content.ContextCompat
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Single shared connection to [PlaybackService]. The UI observes [controller] and issues
 * transport commands through the Media3 controller; the service owns actual playback.
 */
object PlaybackConnection {

    private val _controller = MutableStateFlow<MediaController?>(null)
    val controller: StateFlow<MediaController?> = _controller

    private var connected = false

    fun connect(context: Context) {
        if (connected) return
        connected = true
        val token = SessionToken(context, ComponentName(context, PlaybackService::class.java))
        val future = MediaController.Builder(context.applicationContext, token).buildAsync()
        future.addListener(
            {
                _controller.value = runCatching { future.get() }.getOrNull()
            },
            ContextCompat.getMainExecutor(context)
        )
    }

    fun release() {
        _controller.value?.release()
        _controller.value = null
        connected = false
    }
}
