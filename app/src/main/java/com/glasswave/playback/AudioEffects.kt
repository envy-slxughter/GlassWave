package com.glasswave.playback

import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

data class EqBand(val index: Short, val label: String, val levelMb: Short, val minMb: Short, val maxMb: Short)

data class EffectsState(
    val enabled: Boolean = false,
    val available: Boolean = false,
    val bassAvailable: Boolean = false,
    val bassStrength: Int = 0,
    val bands: List<EqBand> = emptyList(),
    val message: String? = null
)

/**
 * Thin, defensive wrapper over Android's platform audio effects. Every call is guarded because
 * many devices simply do not expose Equalizer/BassBoost for a given audio session.
 */
object AudioEffects {

    private val _state = MutableStateFlow(EffectsState())
    val state: StateFlow<EffectsState> = _state

    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var sessionId: Int = 0

    @Synchronized
    fun attach(audioSessionId: Int) {
        if (audioSessionId == 0 || audioSessionId == android.media.audiofx.AudioEffect.ERROR) return
        if (audioSessionId == sessionId && equalizer != null) return
        release()
        sessionId = audioSessionId

        val eq = runCatching { Equalizer(0, audioSessionId) }.getOrNull()
        val bass = runCatching { BassBoost(0, audioSessionId) }.getOrNull()

        equalizer = eq
        bassBoost = bass

        if (eq == null) {
            _state.value = EffectsState(
                enabled = false,
                available = false,
                bassAvailable = bass != null,
                message = "Equalizer is not supported on this device."
            )
            return
        }

        val range = runCatching { eq.bandLevelRange }.getOrNull() ?: shortArrayOf(-1500, 1500)
        val bands = (0 until runCatching { eq.numberOfBands.toInt() }.getOrDefault(0)).map { i ->
            val index = i.toShort()
            val freqHz = runCatching { eq.getCenterFreq(index) / 1000 }.getOrDefault(0)
            EqBand(
                index = index,
                label = if (freqHz >= 1000) "${freqHz / 1000}k" else "$freqHz",
                levelMb = runCatching { eq.getBandLevel(index) }.getOrDefault(0),
                minMb = range[0],
                maxMb = range[1]
            )
        }

        // Preset 0 is the device's built-in flat/normal curve; names are OEM-defined.
        runCatching { eq.usePreset(0.toShort()) }
        _state.value = EffectsState(
            enabled = false,
            available = true,
            bassAvailable = bass != null,
            bassStrength = runCatching { bass?.roundedStrength?.toInt() ?: 0 }.getOrDefault(0),
            bands = bands
        )
        applyEnabled(false)
    }

    @Synchronized
    fun setEnabled(enabled: Boolean) {
        if (_state.value.available || _state.value.bassAvailable) {
            _state.value = _state.value.copy(enabled = enabled)
            applyEnabled(enabled)
        }
    }

    @Synchronized
    fun setBandLevel(index: Short, levelMb: Short) {
        val eq = equalizer ?: return
        val band = _state.value.bands.firstOrNull { it.index == index } ?: return
        val clamped = levelMb.coerceIn(band.minMb, band.maxMb)
        val ok = runCatching { eq.setBandLevel(index, clamped) }.isSuccess
        if (ok) {
            _state.value = _state.value.copy(
                bands = _state.value.bands.map { if (it.index == index) it.copy(levelMb = clamped) else it }
            )
        }
    }

    @Synchronized
    fun setBassStrength(strength: Int) {
        val bass = bassBoost ?: return
        val ok = runCatching { bass.setStrength(strength.toShort()) }.isSuccess
        if (ok) {
            _state.value = _state.value.copy(bassStrength = strength, enabled = true)
            applyEnabled(true)
        }
    }

    private fun applyEnabled(enabled: Boolean) {
        runCatching { equalizer?.enabled = enabled }
        runCatching { bassBoost?.enabled = enabled && _state.value.bassStrength > 0 }
    }

    @Synchronized
    fun release() {
        runCatching { equalizer?.release() }
        runCatching { bassBoost?.release() }
        equalizer = null
        bassBoost = null
        sessionId = 0
    }
}
