package com.glasswave.data

import android.content.ContentUris
import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** An MP4 from MediaStore or a manually imported document URI. */
data class VideoItem(
    val uri: Uri,
    val title: String,
    val durationMs: Long,
    val thumbnailUri: Uri?
) {
    val key: String get() = uri.toString()

    val durationLabel: String
        get() {
            val totalSeconds = (durationMs / 1000L).coerceAtLeast(0L)
            return "%d:%02d".format(totalSeconds / 60, totalSeconds % 60)
        }
}

/**
 * Loads MP4s from MediaStore plus user-imported URIs.
 *
 * Audio is untouched: this only queries the video collection, so MP4 files can never leak
 * into the Songs list.
 */
suspend fun loadVideos(context: Context, imported: List<String>): List<VideoItem> =
    withContext(Dispatchers.IO) {
        val videos = mutableListOf<VideoItem>()
        val seen = mutableSetOf<String>()

        runCatching {
            context.contentResolver.query(
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                arrayOf(
                    MediaStore.Video.Media._ID,
                    MediaStore.Video.Media.TITLE,
                    MediaStore.Video.Media.DURATION
                ),
                "${MediaStore.Video.Media.MIME_TYPE} = ?",
                arrayOf("video/mp4"),
                "${MediaStore.Video.Media.TITLE} COLLATE NOCASE ASC"
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
                val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.TITLE)
                val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION)
                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    val uri = ContentUris.withAppendedId(
                        MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                        id
                    )
                    if (seen.add(uri.toString())) {
                        videos += VideoItem(
                            uri = uri,
                            title = cursor.getString(titleCol) ?: "Video",
                            durationMs = cursor.getLong(durationCol),
                            thumbnailUri = uri
                        )
                    }
                }
            }
        }

        imported.forEach { raw ->
            if (!seen.add(raw)) return@forEach
            val uri = Uri.parse(raw)
            var title = uri.lastPathSegment?.substringAfterLast('/') ?: "Video"
            runCatching {
                context.contentResolver.query(uri, null, null, null, null)?.use { c ->
                    if (c.moveToFirst()) {
                        val nameIdx = c.getColumnIndex(MediaStore.MediaColumns.DISPLAY_NAME)
                        if (nameIdx >= 0) c.getString(nameIdx)?.let { title = it }
                    }
                }
            }
            var duration = 0L
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(context, uri)
                duration = retriever
                    .extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                    ?.toLongOrNull() ?: 0L
            } catch (_: Exception) {
                // Unreadable document: still list it so the user can remove it by omitting it.
            } finally {
                runCatching { retriever.release() }
            }
            videos += VideoItem(uri = uri, title = title, durationMs = duration, thumbnailUri = uri)
        }
        videos
    }
