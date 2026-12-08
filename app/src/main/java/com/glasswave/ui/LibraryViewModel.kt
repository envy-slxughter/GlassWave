package com.glasswave.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.glasswave.data.MusicRepository
import com.glasswave.data.Track
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class LibraryState(
    val loading: Boolean = false,
    val tracks: List<Track> = emptyList(),
    val query: String = "",
    val scanned: Boolean = false,
    val error: String? = null
) {
    val visibleTracks: List<Track>
        get() {
            if (query.isBlank()) return tracks
            val q = query.trim()
            return tracks.filter {
                it.title.contains(q, true) ||
                    it.artist.contains(q, true) ||
                    it.album.contains(q, true)
            }
        }
}

class LibraryViewModel(app: Application) : AndroidViewModel(app) {

    private val repository = MusicRepository(app)
    private val _state = MutableStateFlow(LibraryState())
    val state: StateFlow<LibraryState> = _state.asStateFlow()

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
        _state.value = _state.value.copy(query = query)
    }
}
