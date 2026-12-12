package com.glasswave.data

import android.content.ContentUris
import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** An MP4 from MediaStore or a manually imported document URI. */
data class VideoItem(
    val uri: Uri,
    val title: String,
    val durationMs: Long,
    val thumbnailUri: Uri?,
    val bucketId: Long? = null,
    val bucketName: String? = null
) {
    val key: String get() = uri.toString()

    val durationLabel: String
        get() {
            val totalSeconds = (durationMs / 1000L).coerceAtLeast(0L)
            return "%d:%02d".format(totalSeconds / 60, totalSeconds % 60)
        }
}

/** A folder of MP4s, used by the VLC-style Videos browser. */
data class VideoFolder(
    val key: String,
    val name: String,
    val videos: List<VideoItem>
)

/** Groups videos by their MediaStore bucket, with imported files in their own folder. */
fun List<VideoItem>.toVideoFolders(): List<VideoFolder> =
    groupBy { it.bucketId?.toString() ?: it.bucketName ?: "videos" }
        .map { (key, list) ->
            VideoFolder(
                key = key,
                name = list.first().bucketName ?: "Videos",
                videos = list
            )
        }
        .sortedBy { it.name.lowercase() }

/**
 * Loads MP4s from MediaStore plus user-imported URIs.
 *
 * Audio is untouched: this only queries the video collection, so MP4 files can never leak
 * into the Songs list. Trashed and zero-length entries are skipped.
 */
suspend fun loadVideos(context: Context, imported: List<String>): List<VideoItem> =
    withContext(Dispatchers.IO) {
        val videos = mutableListOf<VideoItem>()
        val seen = mutableSetOf<String>()

        runCatching {
            val projection = arrayOf(
                MediaStore.Video.Media._ID,
                MediaStore.Video.Media.DISPLAY_NAME,
                MediaStore.Video.Media.DURATION,
                MediaStore.Video.Media.MIME_TYPE,
                MediaStore.Video.Media.BUCKET_ID,
                MediaStore.Video.Media.BUCKET_DISPLAY_NAME
            )
            var selection = "${MediaStore.Video.Media.MIME_TYPE} = ? " +
                "AND ${MediaStore.Video.Media.DURATION} > 0"
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                selection += " AND ${MediaStore.Video.Media.IS_TRASHED} = 0"
            }
            context.contentResolver.query(
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                projection,
                selection,
                arrayOf("video/mp4"),
                "${MediaStore.Video.Media.DISPLAY_NAME} COLLATE NOCASE ASC"
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
                val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME)
                val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION)
                val bucketIdCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.BUCKET_ID)
                val bucketNameCol =
                    cursor.getColumnIndexOrThrow(MediaStore.Video.Media.BUCKET_DISPLAY_NAME)
                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    val uri = ContentUris.withAppendedId(
                        MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                        id
                    )
                    if (seen.add(uri.toString())) {
                        videos += VideoItem(
                            uri = uri,
                            title = cursor.getString(nameCol) ?: "Video",
                            durationMs = cursor.getLong(durationCol),
                            thumbnailUri = uri,
                            bucketId = cursor.getLong(bucketIdCol),
                            bucketName = cursor.getString(bucketNameCol) ?: "Videos"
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
                // Unreadable document: still list it so the user knows it was imported.
            } finally {
                runCatching { retriever.release() }
            }
            videos += VideoItem(
                uri = uri,
                title = title,
                durationMs = duration,
                thumbnailUri = uri,
                bucketId = -1L,
                bucketName = "Imported MP4s"
            )
        }
        videos
    }
