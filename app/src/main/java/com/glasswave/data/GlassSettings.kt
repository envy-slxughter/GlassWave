package com.glasswave.data

import android.content.Context
import androidx.annotation.DrawableRes
import com.glasswave.R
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

/** Sleep-timer choices shown in the Experimental Lab. */
enum class SleepTimerPreset(val label: String, val minutes: Int) {
    OFF("Off", 0),
    M15("15m", 15),
    M30("30m", 30),
    M45("45m", 45),
    M60("60m", 60),
    END_OF_TRACK("End of Track", -1)
}

/** Visual style of the beat-reactive rim around the album art / video frame. */
enum class BeatRimMode(val label: String) {
    PURE_GLASS("Pure Glass"),
    ALBUM_GLOW("Album Glow")
}

/** Global motion feel. FAST keeps the current snappy timing. */
enum class AnimationSpeed(val label: String) {
    FAST("Fast"),
    RELAXED("Relaxed")
}

/** Full-bleed Shinkai wallpaper presets shown in Customization -> Backgrounds. */
enum class WallpaperPreset(val label: String, @DrawableRes val resId: Int) {
    NONE("None", 0),
    COSMIC_BLUE("Cosmic Blue", R.drawable.cosmic_blue_shinkai),
    GLOWING_GOLDEN("Glowing Golden", R.drawable.glowing_golden_shinkai),
    MAGENTA_FLOW("Magenta Flow", R.drawable.magenta_flow_shinkai),
    CRIMSON_GLOW("Crimson Glow", R.drawable.crimson_glow_shinkai),
    EMERALD_AQUA("Emerald Aqua", R.drawable.emerald_aqua_shinkai)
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
    private const val KEY_EXP_PITCH = "experimental_pitch_control"
    private const val KEY_EXP_BEAT = "experimental_beat_pulse"
    private const val KEY_GLASS_REFRACTION = "glass_refraction_height"
    private const val KEY_GLASS_CHROMATIC = "glass_chromatic_amount"
    private const val KEY_GLASS_SPRING = "glass_spring_damping"
    private const val KEY_GLASS_DRAG = "glass_drag_resistance"
    private const val KEY_SLEEP_PRESET = "sleep_timer_preset"
    private const val KEY_SLEEP_DEADLINE = "sleep_timer_deadline"
    private const val KEY_PLAYBACK_PITCH = "playback_pitch"
    private const val KEY_LINK_SPEED_PITCH = "link_speed_pitch"
    private const val KEY_SKIP_WARNING = "skip_experimental_warning"
    private const val KEY_BEAT_RIM_MODE = "beat_rim_mode"
    private const val KEY_BEAT_INTENSITY = "beat_pulse_intensity"
    private const val KEY_GLASS_PRESS = "glass_press_scale"
    private const val KEY_SHOW_FPS = "show_fps_overlay"
    private const val KEY_FORCE_MAX_REFRESH = "force_max_refresh_rate"
    private const val KEY_ANIMATION_SPEED = "animation_speed"
    private const val KEY_WALLPAPER = "wallpaper_preset"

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

    // ---- Experimental Lab ------------------------------------------------

    private val _experimentalPitchControl = MutableStateFlow(false)
    val experimentalPitchControl: StateFlow<Boolean> = _experimentalPitchControl

    private val _experimentalBeatPulse = MutableStateFlow(false)
    val experimentalBeatPulse: StateFlow<Boolean> = _experimentalBeatPulse

    private val _glassRefractionHeight = MutableStateFlow(12f)
    val glassRefractionHeight: StateFlow<Float> = _glassRefractionHeight

    private val _glassChromaticAmount = MutableStateFlow(1.0f)
    val glassChromaticAmount: StateFlow<Float> = _glassChromaticAmount

    private val _glassSpringDamping = MutableStateFlow(0.72f)
    val glassSpringDamping: StateFlow<Float> = _glassSpringDamping

    private val _glassDragResistance = MutableStateFlow(0.45f)
    val glassDragResistance: StateFlow<Float> = _glassDragResistance

    private val _glassPressScale = MutableStateFlow(0.94f)
    val glassPressScale: StateFlow<Float> = _glassPressScale

    private val _showFpsOverlay = MutableStateFlow(false)
    val showFpsOverlay: StateFlow<Boolean> = _showFpsOverlay

    private val _forceMaxRefreshRate = MutableStateFlow(false)
    val forceMaxRefreshRate: StateFlow<Boolean> = _forceMaxRefreshRate

    private val _animationSpeed = MutableStateFlow(AnimationSpeed.FAST)
    val animationSpeed: StateFlow<AnimationSpeed> = _animationSpeed

    private val _wallpaperPreset = MutableStateFlow(WallpaperPreset.NONE)
    val wallpaperPreset: StateFlow<WallpaperPreset> = _wallpaperPreset

    private val _sleepPreset = MutableStateFlow(SleepTimerPreset.OFF)
    val sleepPreset: StateFlow<SleepTimerPreset> = _sleepPreset

    private val _sleepDeadline = MutableStateFlow(0L)
    val sleepDeadline: StateFlow<Long> = _sleepDeadline

    private val _playbackPitch = MutableStateFlow(1.0f)
    val playbackPitch: StateFlow<Float> = _playbackPitch

    private val _linkSpeedPitch = MutableStateFlow(true)
    val linkSpeedPitch: StateFlow<Boolean> = _linkSpeedPitch

    private val _skipExperimentalWarning = MutableStateFlow(false)
    val skipExperimentalWarning: StateFlow<Boolean> = _skipExperimentalWarning

    private val _beatRimMode = MutableStateFlow(BeatRimMode.PURE_GLASS)
    val beatRimMode: StateFlow<BeatRimMode> = _beatRimMode

    private val _beatPulseIntensity = MutableStateFlow(1.0f)
    val beatPulseIntensity: StateFlow<Float> = _beatPulseIntensity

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
        _playbackSpeed.value = prefs.getFloat(KEY_PLAYBACK_SPEED, 1.0f).coerceIn(0.5f, 2.0f)
        _showSongSpeedControl.value = prefs.getBoolean(KEY_SHOW_SONG_SPEED, true)
        _experimentalPitchControl.value = prefs.getBoolean(KEY_EXP_PITCH, false)
        _experimentalBeatPulse.value = prefs.getBoolean(KEY_EXP_BEAT, false)
        _glassRefractionHeight.value = prefs.getFloat(KEY_GLASS_REFRACTION, 12f)
        _glassChromaticAmount.value = prefs.getFloat(KEY_GLASS_CHROMATIC, 1.0f)
        _glassSpringDamping.value = prefs.getFloat(KEY_GLASS_SPRING, 0.72f)
        _glassDragResistance.value = prefs.getFloat(KEY_GLASS_DRAG, 0.45f)
        _glassPressScale.value = prefs.getFloat(KEY_GLASS_PRESS, 0.94f)
        _showFpsOverlay.value = prefs.getBoolean(KEY_SHOW_FPS, false)
        _forceMaxRefreshRate.value = prefs.getBoolean(KEY_FORCE_MAX_REFRESH, false)
        _animationSpeed.value = prefs.getString(KEY_ANIMATION_SPEED, null)
            ?.let { runCatching { AnimationSpeed.valueOf(it) }.getOrNull() }
            ?: AnimationSpeed.FAST
        _wallpaperPreset.value = prefs.getString(KEY_WALLPAPER, null)
            ?.let { runCatching { WallpaperPreset.valueOf(it) }.getOrNull() }
            ?: WallpaperPreset.NONE
        _sleepPreset.value = prefs.getString(KEY_SLEEP_PRESET, null)
            ?.let { runCatching { SleepTimerPreset.valueOf(it) }.getOrNull() }
            ?: SleepTimerPreset.OFF
        _sleepDeadline.value = prefs.getLong(KEY_SLEEP_DEADLINE, 0L)
        _playbackPitch.value = prefs.getFloat(KEY_PLAYBACK_PITCH, 1.0f)
        _linkSpeedPitch.value = prefs.getBoolean(KEY_LINK_SPEED_PITCH, true)
        _skipExperimentalWarning.value = prefs.getBoolean(KEY_SKIP_WARNING, false)
        _beatRimMode.value = prefs.getString(KEY_BEAT_RIM_MODE, null)
            ?.let { runCatching { BeatRimMode.valueOf(it) }.getOrNull() }
            ?: BeatRimMode.PURE_GLASS
        _beatPulseIntensity.value = prefs.getFloat(KEY_BEAT_INTENSITY, 1.0f)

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
        val clamped = speed.coerceIn(0.5f, 2.0f)
        _playbackSpeed.value = clamped
        prefs()?.edit()?.putFloat(KEY_PLAYBACK_SPEED, clamped)?.apply()
    }

    fun setShowSongSpeedControl(show: Boolean) {
        _showSongSpeedControl.value = show
        prefs()?.edit()?.putBoolean(KEY_SHOW_SONG_SPEED, show)?.apply()
    }

    fun setExperimentalPitchControl(enabled: Boolean) {
        _experimentalPitchControl.value = enabled
        prefs()?.edit()?.putBoolean(KEY_EXP_PITCH, enabled)?.apply()
    }

    fun setExperimentalBeatPulse(enabled: Boolean) {
        _experimentalBeatPulse.value = enabled
        prefs()?.edit()?.putBoolean(KEY_EXP_BEAT, enabled)?.apply()
    }

    fun setGlassRefractionHeight(value: Float) {
        _glassRefractionHeight.value = value
        prefs()?.edit()?.putFloat(KEY_GLASS_REFRACTION, value)?.apply()
    }

    fun setGlassChromaticAmount(value: Float) {
        _glassChromaticAmount.value = value
        prefs()?.edit()?.putFloat(KEY_GLASS_CHROMATIC, value)?.apply()
    }

    fun setGlassSpringDamping(value: Float) {
        _glassSpringDamping.value = value
        prefs()?.edit()?.putFloat(KEY_GLASS_SPRING, value)?.apply()
    }

    fun setGlassDragResistance(value: Float) {
        _glassDragResistance.value = value
        prefs()?.edit()?.putFloat(KEY_GLASS_DRAG, value)?.apply()
    }

    fun setGlassPressScale(value: Float) {
        _glassPressScale.value = value
        prefs()?.edit()?.putFloat(KEY_GLASS_PRESS, value)?.apply()
    }

    fun setShowFpsOverlay(show: Boolean) {
        _showFpsOverlay.value = show
        prefs()?.edit()?.putBoolean(KEY_SHOW_FPS, show)?.apply()
    }

    fun setForceMaxRefreshRate(enabled: Boolean) {
        _forceMaxRefreshRate.value = enabled
        prefs()?.edit()?.putBoolean(KEY_FORCE_MAX_REFRESH, enabled)?.apply()
    }

    fun setAnimationSpeed(speed: AnimationSpeed) {
        _animationSpeed.value = speed
        prefs()?.edit()?.putString(KEY_ANIMATION_SPEED, speed.name)?.apply()
    }

    fun setWallpaperPreset(preset: WallpaperPreset) {
        _wallpaperPreset.value = preset
        prefs()?.edit()?.putString(KEY_WALLPAPER, preset.name)?.apply()
    }

    fun resetGlassTuner() {
        setGlassRefractionHeight(12f)
        setGlassChromaticAmount(1.0f)
        setGlassSpringDamping(0.72f)
        setGlassDragResistance(0.45f)
        setGlassPressScale(0.94f)
    }

    fun resetBeatRim() {
        setBeatRimMode(BeatRimMode.PURE_GLASS)
        setBeatPulseIntensity(1.0f)
    }

    fun setSleepTimer(preset: SleepTimerPreset) {
        _sleepPreset.value = preset
        // End of Track uses -1 as "armed until the track finishes", never the Off value 0.
        _sleepDeadline.value = when {
            preset.minutes > 0 -> System.currentTimeMillis() + preset.minutes * 60_000L
            preset == SleepTimerPreset.END_OF_TRACK -> -1L
            else -> 0L
        }
        prefs()?.edit()
            ?.putString(KEY_SLEEP_PRESET, preset.name)
            ?.putLong(KEY_SLEEP_DEADLINE, _sleepDeadline.value)
            ?.apply()
    }

    fun setPlaybackPitch(pitch: Float) {
        _playbackPitch.value = pitch
        prefs()?.edit()?.putFloat(KEY_PLAYBACK_PITCH, pitch)?.apply()
    }

    fun setLinkSpeedPitch(linked: Boolean) {
        _linkSpeedPitch.value = linked
        prefs()?.edit()?.putBoolean(KEY_LINK_SPEED_PITCH, linked)?.apply()
    }

    fun setSkipExperimentalWarning(skip: Boolean) {
        _skipExperimentalWarning.value = skip
        prefs()?.edit()?.putBoolean(KEY_SKIP_WARNING, skip)?.apply()
    }

    fun setBeatRimMode(mode: BeatRimMode) {
        _beatRimMode.value = mode
        prefs()?.edit()?.putString(KEY_BEAT_RIM_MODE, mode.name)?.apply()
    }

    fun setBeatPulseIntensity(intensity: Float) {
        _beatPulseIntensity.value = intensity
        prefs()?.edit()?.putFloat(KEY_BEAT_INTENSITY, intensity)?.apply()
    }

    private fun prefs() = appContext?.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    /** AGSL shaders (the liquid lens) require Android 13 / API 33. */
    fun supportsLiquidLens(): Boolean =
        android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU

    fun isSupportedDevice(): Boolean = android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S
}
