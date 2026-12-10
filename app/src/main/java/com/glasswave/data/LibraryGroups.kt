package com.glasswave.data

import android.net.Uri

/** One artist, with every track of theirs in the library. */
data class ArtistGroup(
    val name: String,
    val tracks: List<Track>
) {
    val artworkUri: Uri? get() = tracks.firstOrNull()?.artworkUri
    val albumCount: Int get() = tracks.map { it.album }.distinct().size
}

/** One album, with its tracks and the artist credit shared by them. */
data class AlbumGroup(
    val name: String,
    val artist: String,
    val tracks: List<Track>
) {
    val artworkUri: Uri? get() = tracks.firstOrNull()?.artworkUri
    val albumId: Long get() = tracks.firstOrNull()?.albumId ?: 0L
}

private const val UNKNOWN_ARTIST = "Unknown Artist"
private const val UNKNOWN_ALBUM = "Unknown Album"

/**
 * Groups tracks by artist, alphabetically and case-insensitively.
 *
 * Called from [com.glasswave.ui.LibraryState], which is built once per scan/query change —
 * not from inside a composable — so typing in search never re-groups on every frame.
 */
fun List<Track>.groupByArtist(): List<ArtistGroup> =
    groupBy { it.artist.trim().ifBlank { UNKNOWN_ARTIST } }
        .map { (name, tracks) ->
            ArtistGroup(
                name = name,
                tracks = tracks.sortedBy { it.title.lowercase() }
            )
        }
        .sortedBy { it.name.lowercase() }

/** Groups tracks into albums, keeping the first track's artwork as the cover. */
fun List<Track>.groupByAlbum(): List<AlbumGroup> =
    groupBy { track -> track.albumId.takeIf { it > 0L } ?: track.album.lowercase() }
        .map { (_, tracks) ->
            val first = tracks.first()
            AlbumGroup(
                name = first.album.trim().ifBlank { UNKNOWN_ALBUM },
                artist = first.artist.trim().ifBlank { UNKNOWN_ARTIST },
                tracks = tracks.sortedBy { it.title.lowercase() }
            )
        }
        .sortedWith(
            compareBy(
                { it.artist.lowercase() },
                { it.name.lowercase() }
            )
        )
