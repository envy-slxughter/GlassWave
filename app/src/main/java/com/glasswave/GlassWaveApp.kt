package com.glasswave

import android.app.Application
import com.glasswave.data.GlassSettings
import com.glasswave.playback.PlaybackConnection

class GlassWaveApp : Application() {
    override fun onCreate() {
        super.onCreate()
        GlassSettings.init(this)
        PlaybackConnection.connect(this)
    }
}
