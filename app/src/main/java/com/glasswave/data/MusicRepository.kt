package com.glasswave.data

import android.content.ContentResolver
import android.content.Context
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Scans device storage through MediaStore and keeps only the audio formats GlassWave supports:
 * MP3, FLAC, OGG, WAV and M4A/AAC.
 */
class MusicRepository(private val context: Context) {

    companion object {
        private val SUPPORTED_EXTENSIONS = setOf("mp3", "flac", "ogg", "oga", "wav", "m4a", "aac", "opus")

        private val PROJECTION = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.DISPLAY_NAME,
            MediaStore.Audio.Media.MIME_TYPE
        )
    }

    suspend fun scan(): List<Track> = withContext(Dispatchers.IO) {
        val resolver: ContentResolver = context.contentResolver
        val tracks = mutableListOf<Track>()

        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0 AND " +
            "${MediaStore.Audio.Media.DURATION} > 1000"

        runCatching {
            resolver.query(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                PROJECTION,
                selection,
                null,
                "${MediaStore.Audio.Media.TITLE} COLLATE NOCASE ASC"
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                val albumIdCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
                val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DISPLAY_NAME)
                val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.MIME_TYPE)

                while (cursor.moveToNext()) {
                    val name = cursor.getString(nameCol).orEmpty()
                    val mime = cursor.getString(mimeCol).orEmpty()
                    val extension = name.substringAfterLast('.', "").lowercase()
                    val supported = extension in SUPPORTED_EXTENSIONS ||
                        mime.startsWith("audio/mpeg") ||
                        mime.startsWith("audio/flac") ||
                        mime.startsWith("audio/ogg") ||
                        mime.startsWith("audio/wav") ||
                        mime.startsWith("audio/x-wav") ||
                        mime.startsWith("audio/mp4") ||
                        mime.startsWith("audio/aac")
                    if (!supported) continue

                    val id = cursor.getLong(idCol)
                    val artist = cursor.getString(artistCol)
                    val album = cursor.getString(albumCol)
                    tracks += Track(
                        id = id,
                        uri = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI.buildUpon()
                            .appendPath(id.toString())
                            .build(),
                        title = cursor.getString(titleCol) ?: name,
                        artist = if (artist.isNullOrBlank() || artist == "<unknown>") "Unknown artist" else artist,
                        album = if (album.isNullOrBlank() || album == "<unknown>") "Unknown album" else album,
                        durationMs = cursor.getLong(durationCol),
                        albumId = cursor.getLong(albumIdCol)
                    )
                }
            }
        }

        tracks.distinctBy { it.id }
    }
}
