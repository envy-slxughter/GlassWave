package com.glasswave.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.glasswave.data.GlassQuality
import com.glasswave.data.Track
import com.glasswave.ui.LibraryState
import com.glasswave.ui.glass.Artwork
import com.glasswave.ui.glass.GlassCard
import com.glasswave.ui.glass.liquidGlass
import com.glasswave.ui.theme.Accent
import com.glasswave.ui.theme.Mist
import com.glasswave.ui.theme.MistDim
import com.kyant.backdrop.Backdrop

@Composable
fun LibraryScreen(
    state: LibraryState,
    backdrop: Backdrop,
    quality: GlassQuality,
    onQueryChange: (String) -> Unit,
    onScan: () -> Unit,
    onPlay: (List<Track>, Int) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val visible = state.visibleTracks

    LazyColumn(
        modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(
            start = 20.dp, end = 20.dp, top = 56.dp, bottom = 180.dp
        ),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text("GlassWave", style = MaterialTheme.typography.displaySmall, color = Mist)
                    Text(
                        "${state.tracks.size} local tracks",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MistDim
                    )
                }
                Box(
                    Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.08f))
                        .clickable(onClick = onOpenSettings)
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Text("Settings", color = Mist, style = MaterialTheme.typography.labelSmall)
                }
            }
        }

        item {
            Box(
                Modifier
                    .fillMaxWidth()
                    .liquidGlass(backdrop, quality, RoundedCornerShape(20.dp), radius = 12.dp)
                    .padding(horizontal = 18.dp, vertical = 14.dp)
            ) {
                if (state.query.isEmpty()) {
                    Text("Search title, artist or album", color = MistDim, style = MaterialTheme.typography.bodyMedium)
                }
                BasicTextField(
                    value = state.query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = Mist),
                    cursorBrush = SolidColor(Accent),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        if (visible.isEmpty() && !state.loading) {
            item {
                GlassCard(backdrop, quality, Modifier.fillMaxWidth()) {
                    Column {
                        Text(
                            if (state.scanned) "Nothing here yet" else "Your library is waiting",
                            style = MaterialTheme.typography.titleMedium,
                            color = Mist
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            state.error ?: if (state.scanned)
                                "No supported audio files (MP3, FLAC, OGG, WAV, M4A) were found on this device."
                            else
                                "Grant audio access, then scan to list the music stored on this device.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MistDim
                        )
                        Spacer(Modifier.height(14.dp))
                        Box(
                            Modifier
                                .clip(RoundedCornerShape(50))
                                .background(Accent.copy(alpha = 0.18f))
                                .clickable(onClick = onScan)
                                .padding(horizontal = 20.dp, vertical = 10.dp)
                        ) {
                            Text("Scan device", color = Accent, fontWeight = FontWeight.Medium)
                        }
                    }
                }
            }
        }

        if (state.loading) {
            item {
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 24.dp),
                    horizontalArrangement = Arrangement.Center
                ) {
                    CircularProgressIndicator(color = Accent, modifier = Modifier.size(26.dp), strokeWidth = 2.dp)
                }
            }
        }

        itemsIndexed(visible, key = { _, t -> t.id }) { index, track ->
            TrackRow(
                track = track,
                backdrop = backdrop,
                quality = quality,
                onClick = { onPlay(visible, index) }
            )
        }
    }
}

@Composable
private fun TrackRow(
    track: Track,
    backdrop: Backdrop,
    quality: GlassQuality,
    onClick: () -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .liquidGlass(backdrop, quality, RoundedCornerShape(22.dp), radius = 10.dp)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Artwork(
            uri = track.artworkUri,
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(14.dp))
        )
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                track.title,
                style = MaterialTheme.typography.titleMedium,
                color = Mist,
                maxLines = 1
            )
            Text(
                "${track.artist} · ${track.album}",
                style = MaterialTheme.typography.bodyMedium,
                color = MistDim,
                maxLines = 1
            )
        }
        Spacer(Modifier.width(10.dp))
        Text(track.durationLabel, style = MaterialTheme.typography.labelSmall, color = MistDim)
    }
}
