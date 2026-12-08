package com.glasswave.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.glasswave.data.GlassQuality
import com.glasswave.playback.AudioEffects
import com.glasswave.playback.EffectsState
import com.glasswave.ui.glass.LiquidSlider
import com.glasswave.ui.glass.liquidGlass
import com.glasswave.ui.theme.Accent
import com.glasswave.ui.theme.Mist
import com.glasswave.ui.theme.MistDim
import com.kyant.backdrop.Backdrop

/**
 * Equalizer + bass boost sheet. Bands come from the device's own Equalizer, so unsupported
 * devices show an explanatory line instead of crashing.
 */
@Composable
fun EqSheet(
    effects: EffectsState,
    backdrop: Backdrop,
    quality: GlassQuality,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier
            .fillMaxWidth()
            .liquidGlass(backdrop, quality, RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp), radius = 20.dp)
            .padding(horizontal = 22.dp, vertical = 20.dp)
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Sound", style = MaterialTheme.typography.titleLarge, color = Mist)
            Text(
                if (effects.enabled) "On" else "Off",
                color = if (effects.enabled) Accent else MistDim,
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.08f))
                    .clickable(enabled = effects.available || effects.bassAvailable) {
                        AudioEffects.setEnabled(!effects.enabled)
                    }
                    .padding(horizontal = 16.dp, vertical = 9.dp)
            )
        }

        if (!effects.available && !effects.bassAvailable) {
            Spacer(Modifier.height(12.dp))
            Text(
                effects.message ?: "Audio effects are not available on this device.",
                style = MaterialTheme.typography.bodyMedium,
                color = MistDim
            )
        }

        if (effects.bassAvailable) {
            Spacer(Modifier.height(16.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Bass boost", style = MaterialTheme.typography.titleMedium, color = Mist)
                Text("${effects.bassStrength}%", style = MaterialTheme.typography.labelSmall, color = MistDim)
            }
            LiquidSlider(
                value = effects.bassStrength / 100f,
                onValueChange = { AudioEffects.setBassStrength((it * 100).toInt()) },
                backdrop = backdrop,
                quality = quality,
                enabled = effects.bassAvailable
            )
        }

        if (effects.bands.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                effects.bands.forEach { band ->
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(band.label, style = MaterialTheme.typography.labelSmall, color = MistDim)
                        val range = (band.maxMb - band.minMb).toFloat().coerceAtLeast(1f)
                        LiquidSlider(
                            value = (band.levelMb - band.minMb) / range,
                            onValueChange = { f ->
                                AudioEffects.setBandLevel(
                                    band.index,
                                    (band.minMb + f * range).toInt().toShort()
                                )
                            },
                            backdrop = backdrop,
                            quality = quality
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(50))
                .background(Color.White.copy(alpha = 0.08f))
                .clickable(onClick = onDismiss)
                .padding(vertical = 14.dp),
            contentAlignment = Alignment.Center
        ) {
            Text("Done", color = Mist)
        }
    }
}
