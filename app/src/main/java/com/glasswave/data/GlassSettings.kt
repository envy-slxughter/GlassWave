package com.glasswave.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

enum class GlassQuality { FULL, REDUCED, OFF }

/**
 * User-controlled rendering budget for the Liquid Glass layer. Older or slower devices
 * can drop the shader work (lens refraction, large blur radii) or disable it entirely.
 */
object GlassSettings {

    private const val PREFS = "glasswave_settings"
    private const val KEY_QUALITY = "glass_quality"

    private val _quality = MutableStateFlow(GlassQuality.FULL)
    val quality: StateFlow<GlassQuality> = _quality

    private var appContext: Context? = null

    fun init(context: Context) {
        if (appContext != null) return
        appContext = context.applicationContext
        // First launch (nothing stored) is always FULL liquid glass. Only an explicit
        // choice in Settings lowers the rendering budget.
        val stored = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_QUALITY, null)
        _quality.value = stored
            ?.let { runCatching { GlassQuality.valueOf(it) }.getOrNull() }
            ?: GlassQuality.FULL
    }

    fun setQuality(quality: GlassQuality) {
        _quality.value = quality
        appContext?.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            ?.edit()?.putString(KEY_QUALITY, quality.name)?.apply()
    }

    fun isSupportedDevice(): Boolean = android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S
}
