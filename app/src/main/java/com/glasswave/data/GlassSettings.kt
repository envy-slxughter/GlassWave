package com.glasswave.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Rendering presets for the Liquid Glass layer.
 *
 * [label] and [subtitle] are the exact strings shown in the welcome selector and Settings,
 * so the enum stays the single source of truth for what each preset means.
 */
enum class GlassQuality(val label: String, val subtitle: String) {
    LOW("Low", "Smooth & battery-friendly"),
    MID("Mid", "Balanced blur & refraction"),
    HIGH("High", "Full iOS 26 liquid lens")
}

/** What is painted behind the library and the player. */
enum class BackgroundMode(val label: String) {
    PLAIN("Plain"),
    BLURRED_SONG("Blurred Song Art"),
    CUSTOM_MEDIA("Custom Photo / MP4")
}

/**
 * User-controlled rendering budget, background choice and playback flags.
 *
 * Backed by one dedicated SharedPreferences file that is read synchronously in
 * [init] (from Application.onCreate) and written with `.apply()` on every change, so
 * values survive navigation and process restarts.
 */
object GlassSettings {

    private const val PREFS = "glasswave_prefs"
    private const val LEGACY_PREFS = "glasswave_settings"
    private const val KEY_MIGRATED = "migrated_from_legacy"

    private const val KEY_QUALITY = "glass_quality"
    private const val KEY_WELCOME_SEEN = "welcome_seen"
    private const val KEY_DARK_THEME = "dark_theme"
    private const val KEY_BLURRED_BG = "blurred_song_bg"
    private const val KEY_BG_MODE = "background_mode"
    private const val KEY_CUSTOM_URI = "custom_bg_uri"
    private const val KEY_CUSTOM_VIDEO = "custom_bg_is_video"
    private const val KEY_BLUR_CUSTOM = "blur_custom_bg"
    private const val KEY_DOUBLE_TAP = "double_tap_seek"
    private const val KEY_VIDEO_MODE = "experimental_video_mode"
    private const val KEY_VIDEO_URIS = "imported_video_uris"
    private const val KEY_PLAYBACK_SPEED = "playback_speed"
    private const val KEY_SHOW_SONG_SPEED = "show_song_speed_control"

    private val _quality = MutableStateFlow(GlassQuality.HIGH)
    val quality: StateFlow<GlassQuality> = _quality

    private val _welcomeSeen = MutableStateFlow(false)
    val welcomeSeen: StateFlow<Boolean> = _welcomeSeen

    private val _isDarkTheme = MutableStateFlow(true)
    val isDarkTheme: StateFlow<Boolean> = _isDarkTheme

    private val _backgroundMode = MutableStateFlow(BackgroundMode.PLAIN)
    val backgroundMode: StateFlow<BackgroundMode> = _backgroundMode

    private val _customBgUri = MutableStateFlow<String?>(null)
    val customBgUri: StateFlow<String?> = _customBgUri

    private val _customBgIsVideo = MutableStateFlow(false)
    val customBgIsVideo: StateFlow<Boolean> = _customBgIsVideo

    private val _blurCustomBg = MutableStateFlow(false)
    val blurCustomBg: StateFlow<Boolean> = _blurCustomBg

    private val _doubleTapSeek = MutableStateFlow(true)
    val doubleTapSeek: StateFlow<Boolean> = _doubleTapSeek

    private val _experimentalVideoMode = MutableStateFlow(false)
    val experimentalVideoMode: StateFlow<Boolean> = _experimentalVideoMode

    private val _videoUris = MutableStateFlow<List<String>>(emptyList())
    val videoUris: StateFlow<List<String>> = _videoUris

    private val _playbackSpeed = MutableStateFlow(1.0f)
    val playbackSpeed: StateFlow<Float> = _playbackSpeed

    private val _showSongSpeedControl = MutableStateFlow(true)
    val showSongSpeedControl: StateFlow<Boolean> = _showSongSpeedControl

    private var appContext: Context? = null

    fun init(context: Context) {
        if (appContext != null) return
        appContext = context.applicationContext
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

        // One-time migration from the old preferences file so nothing is lost.
        if (!prefs.getBoolean(KEY_MIGRATED, false)) {
            val legacy = context.getSharedPreferences(LEGACY_PREFS, Context.MODE_PRIVATE)
            val stored = legacy.all
            if (stored.isNotEmpty()) {
                val editor = prefs.edit()
                stored.forEach { (key, value) ->
                    when (value) {
                        is String -> editor.putString(key, value)
                        is Boolean -> editor.putBoolean(key, value)
                        is Int -> editor.putInt(key, value)
                        is Long -> editor.putLong(key, value)
                        is Float -> editor.putFloat(key, value)
                        is Set<*> -> editor.putStringSet(
                            key,
                            value.mapNotNull { it as? String }.toSet()
                        )
                    }
                }
                editor.putBoolean(KEY_MIGRATED, true).apply()
            }
        }

        _quality.value = migrateQuality(prefs.getString(KEY_QUALITY, null))
        _welcomeSeen.value = prefs.getBoolean(KEY_WELCOME_SEEN, false)
        _isDarkTheme.value = prefs.getBoolean(KEY_DARK_THEME, true)
        _backgroundMode.value = prefs.getString(KEY_BG_MODE, null)
            ?.let { runCatching { BackgroundMode.valueOf(it) }.getOrNull() }
            ?: if (prefs.getBoolean(KEY_BLURRED_BG, false)) {
                BackgroundMode.BLURRED_SONG
            } else {
                BackgroundMode.PLAIN
            }
        _customBgUri.value = prefs.getString(KEY_CUSTOM_URI, null)
        _customBgIsVideo.value = prefs.getBoolean(KEY_CUSTOM_VIDEO, false)
        _blurCustomBg.value = prefs.getBoolean(KEY_BLUR_CUSTOM, false)
        _doubleTapSeek.value = prefs.getBoolean(KEY_DOUBLE_TAP, true)
        _experimentalVideoMode.value = prefs.getBoolean(KEY_VIDEO_MODE, false)
        _videoUris.value = prefs.getStringSet(KEY_VIDEO_URIS, emptySet())
            .orEmpty()
            .sorted()
        _playbackSpeed.value = prefs.getFloat(KEY_PLAYBACK_SPEED, 1.0f)
        _showSongSpeedControl.value = prefs.getBoolean(KEY_SHOW_SONG_SPEED, true)

        // Full lens refraction needs AGSL (Android 13+). Older devices start in frosted mode.
        if (!supportsLiquidLens() && _quality.value == GlassQuality.HIGH) {
            _quality.value = GlassQuality.LOW
        }
    }

    /**
     * Earlier builds stored FULL / REDUCED / OFF. Map those onto the new presets so an
     * upgrade never silently drops the user's choice.
     */
    private fun migrateQuality(raw: String?): GlassQuality = when (raw) {
        "FULL" -> GlassQuality.HIGH
        "REDUCED" -> GlassQuality.MID
        "OFF" -> GlassQuality.LOW
        null -> GlassQuality.HIGH
        else -> runCatching { GlassQuality.valueOf(raw) }.getOrDefault(GlassQuality.HIGH)
    }

    fun setQuality(quality: GlassQuality) {
        _quality.value = quality
        prefs()?.edit()?.putString(KEY_QUALITY, quality.name)?.apply()
    }

    fun setWelcomeSeen(seen: Boolean) {
        _welcomeSeen.value = seen
        prefs()?.edit()?.putBoolean(KEY_WELCOME_SEEN, seen)?.apply()
    }

    fun setDarkTheme(dark: Boolean) {
        _isDarkTheme.value = dark
        prefs()?.edit()?.putBoolean(KEY_DARK_THEME, dark)?.apply()
    }

    fun setBackgroundMode(mode: BackgroundMode) {
        _backgroundMode.value = mode
        prefs()?.edit()?.putString(KEY_BG_MODE, mode.name)?.apply()
    }

    fun setCustomBackground(uri: String, isVideo: Boolean) {
        _customBgUri.value = uri
        _customBgIsVideo.value = isVideo
        prefs()?.edit()
            ?.putString(KEY_CUSTOM_URI, uri)
            ?.putBoolean(KEY_CUSTOM_VIDEO, isVideo)
            ?.apply()
    }

    fun setBlurCustomBg(blur: Boolean) {
        _blurCustomBg.value = blur
        prefs()?.edit()?.putBoolean(KEY_BLUR_CUSTOM, blur)?.apply()
    }

    fun setDoubleTapSeek(enabled: Boolean) {
        _doubleTapSeek.value = enabled
        prefs()?.edit()?.putBoolean(KEY_DOUBLE_TAP, enabled)?.apply()
    }

    fun setExperimentalVideoMode(enabled: Boolean) {
        _experimentalVideoMode.value = enabled
        prefs()?.edit()?.putBoolean(KEY_VIDEO_MODE, enabled)?.apply()
    }

    /** Adds manually imported MP4 document URIs to the separate Videos list. */
    fun addVideoUris(uris: List<String>) {
        if (uris.isEmpty()) return
        val merged = (_videoUris.value + uris).distinct().sorted()
        _videoUris.value = merged
        prefs()?.edit()?.putStringSet(KEY_VIDEO_URIS, merged.toSet())?.apply()
    }

    fun setPlaybackSpeed(speed: Float) {
        _playbackSpeed.value = speed
        prefs()?.edit()?.putFloat(KEY_PLAYBACK_SPEED, speed)?.apply()
    }

    fun setShowSongSpeedControl(show: Boolean) {
        _showSongSpeedControl.value = show
        prefs()?.edit()?.putBoolean(KEY_SHOW_SONG_SPEED, show)?.apply()
    }

    private fun prefs() = appContext?.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    /** AGSL shaders (the liquid lens) require Android 13 / API 33. */
    fun supportsLiquidLens(): Boolean =
        android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU

    fun isSupportedDevice(): Boolean = android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S
}
