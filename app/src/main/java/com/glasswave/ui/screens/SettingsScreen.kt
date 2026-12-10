package com.glasswave.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import com.glasswave.ui.glass.GlassCard
import com.glasswave.ui.theme.Accent
import com.glasswave.ui.theme.Mist
import com.glasswave.ui.theme.MistDim
import com.kyant.backdrop.Backdrop

@Composable
fun SettingsScreen(
    quality: GlassQuality,
    onQualityChange: (GlassQuality) -> Unit,
    onScan: () -> Unit,
    onBack: () -> Unit,
    backdrop: Backdrop,
    modifier: Modifier = Modifier
) {
    Column(
        modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            // Bottom inset keeps the last card clear of the floating tab bar.
            .padding(start = 20.dp, end = 20.dp, top = 48.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.08f))
                    .clickable(onClick = onBack)
                    .padding(horizontal = 16.dp, vertical = 9.dp)
            ) {
                Text("Back", color = Mist, style = MaterialTheme.typography.labelSmall)
            }
        }
        Text("Settings", style = MaterialTheme.typography.displaySmall, color = Mist)

        // Each option re-renders the very same glass surfaces with a smaller shader budget.

        GlassCard(backdrop, quality, Modifier.fillMaxWidth()) {
            Column {
                Text("Glass rendering", style = MaterialTheme.typography.titleMedium, color = Mist)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Reduce or disable blur and refraction shaders on slower devices or older Android versions.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MistDim
                )
                Spacer(Modifier.height(14.dp))
                GlassQuality.entries.forEach { option ->
                    QualityRow(
                        title = when (option) {
                            GlassQuality.FULL -> "Full liquid glass"
                            GlassQuality.REDUCED -> "Reduced (blur only)"
                            GlassQuality.OFF -> "Off (solid surfaces)"
                        },
                        subtitle = when (option) {
                            GlassQuality.FULL -> "Blur + lens refraction. Best on Android 12+."
                            GlassQuality.REDUCED -> "Skips shader refraction work."
                            GlassQuality.OFF -> "No backdrop sampling at all."
                        },
                        selected = quality == option,
                        onClick = { onQualityChange(option) },
                        backdrop = backdrop,
                        quality = quality
                    )
                }
            }
        }

        GlassCard(backdrop, quality, Modifier.fillMaxWidth()) {
            Column {
                Text("Library", style = MaterialTheme.typography.titleMedium, color = Mist)
                Spacer(Modifier.height(10.dp))
                Box(
                    Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Accent.copy(alpha = 0.16f))
                        .clickable(onClick = onScan)
                        .padding(horizontal = 18.dp, vertical = 10.dp)
                ) {
                    Text("Rescan device", color = Accent, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}

@Composable
private fun QualityRow(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
    backdrop: Backdrop,
    quality: GlassQuality
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(if (selected) Accent.copy(alpha = 0.12f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = if (selected) Accent else Mist)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MistDim)
        }
        Box(
            Modifier
                .size(10.dp)
                .clip(RoundedCornerShape(50))
                .background(if (selected) Accent else Color.White.copy(alpha = 0.15f))
        )
    }
}
