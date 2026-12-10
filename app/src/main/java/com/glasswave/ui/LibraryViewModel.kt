package com.glasswave.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.glasswave.data.AlbumGroup
import com.glasswave.data.ArtistGroup
import com.glasswave.data.MusicRepository
import com.glasswave.data.Playlist
import com.glasswave.data.PlaylistStore
import com.glasswave.data.Track
import com.glasswave.data.groupByAlbum
import com.glasswave.data.groupByArtist
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class LibraryState(
    val loading: Boolean = false,
    val tracks: List<Track> = emptyList(),
    val query: String = "",
    val scanned: Boolean = false,
    val error: String? = null,
    val playlists: List<Playlist> = emptyList()
) {
    /**
     * Search results, computed once when the state is built.
     *
     * This used to be a `get()` that filtered the whole library on every read — and it was
     * read during composition, so every scroll frame and every player tick re-filtered
     * thousands of tracks. As a stored value it is computed only when the state changes.
     */
    val visibleTracks: List<Track> = run {
        val q = query.trim()
        if (q.isEmpty()) {
            tracks
        } else {
            tracks.filter {
                it.title.contains(q, true) ||
                    it.artist.contains(q, true) ||
                    it.album.contains(q, true)
            }
        }
    }

    /** Artist and album groupings for the library tabs, built from [visibleTracks]. */
    val artists: List<ArtistGroup> = visibleTracks.groupByArtist()
    val albums: List<AlbumGroup> = visibleTracks.groupByAlbum()

    /**
     * Playlists resolved to actual tracks.
     *
     * Empty playlists are kept on purpose: a playlist you just created has no songs yet, and
     * filtering those out made "New playlist" look broken because the new row never appeared.
     * Tracks that are no longer on the device are skipped.
     */
    val resolvedPlaylists: List<ResolvedPlaylist> = run {
        if (playlists.isEmpty()) return@run emptyList()
        val byId = tracks.associateBy { it.id }
        playlists.map { playlist ->
            ResolvedPlaylist(
                playlist = playlist,
                tracks = playlist.trackIds.mapNotNull { byId[it] }
            )
        }
    }
}

/** A playlist with its tracks looked up from the library. */
data class ResolvedPlaylist(
    val playlist: Playlist,
    val tracks: List<Track>
)

class LibraryViewModel(app: Application) : AndroidViewModel(app) {

    private val repository = MusicRepository(app)
    private val playlistStore = PlaylistStore(app)
    private val _state = MutableStateFlow(LibraryState())
    val state: StateFlow<LibraryState> = _state.asStateFlow()

    init {
        // Saved playlists should show up before any scan finishes.
        viewModelScope.launch {
            val stored = withContext(Dispatchers.IO) { playlistStore.load() }
            _state.value = _state.value.copy(playlists = stored)
        }
    }

    fun scan() {
        if (_state.value.loading) return
        _state.value = _state.value.copy(loading = true, error = null)
        viewModelScope.launch {
            val result = runCatching { repository.scan() }
            _state.value = _state.value.copy(
                loading = false,
                scanned = true,
                tracks = result.getOrDefault(emptyList()),
                error = result.exceptionOrNull()?.message
            )
        }
    }

    fun setQuery(query: String) {
        if (query == _state.value.query) return
        _state.value = _state.value.copy(query = query)
    }

    // ---- playlists -------------------------------------------------------

    fun createPlaylist(name: String): String? {
        val clean = name.trim()
        if (clean.isEmpty()) return null
        val playlist = Playlist(PlaylistStore.newId(), clean, emptyList())
        commit(_state.value.playlists + playlist)
        return playlist.id
    }

    fun addToPlaylist(playlistId: String, trackId: Long) {
        commit(
            _state.value.playlists.map { playlist ->
                if (playlist.id != playlistId || trackId in playlist.trackIds) {
                    playlist
                } else {
                    playlist.copy(trackIds = playlist.trackIds + trackId)
                }
            }
        )
    }

    fun removeFromPlaylist(playlistId: String, trackId: Long) {
        commit(
            _state.value.playlists.map { playlist ->
                if (playlist.id != playlistId) {
                    playlist
                } else {
                    playlist.copy(trackIds = playlist.trackIds - trackId)
                }
            }
        )
    }

    fun deletePlaylist(playlistId: String) {
        commit(_state.value.playlists.filterNot { it.id == playlistId })
    }

    /** Applies a change to the in-memory state immediately, then persists it off-thread. */
    private fun commit(playlists: List<Playlist>) {
        _state.value = _state.value.copy(playlists = playlists)
        viewModelScope.launch(Dispatchers.IO) { playlistStore.save(playlists) }
    }
}
