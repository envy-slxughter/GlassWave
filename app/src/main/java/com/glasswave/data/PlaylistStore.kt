package com.glasswave.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/** A user-made playlist, stored on the device and referencing tracks by id. */
data class Playlist(
    val id: String,
    val name: String,
    val trackIds: List<Long>
) {
    val size: Int get() = trackIds.size
}

/**
 * Tiny persistence layer for playlists.
 *
 * Playlists are a handful of names and id lists, so a single JSON blob in
 * SharedPreferences is plenty and avoids pulling in a database or a serialization library.
 * Everything is written synchronously on a background dispatcher by the view model.
 */
class PlaylistStore(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences("glasswave_playlists", Context.MODE_PRIVATE)

    fun load(): List<Playlist> {
        val raw = prefs.getString(KEY, null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            (0 until array.length()).mapNotNull { index ->
                val item = array.optJSONObject(index) ?: return@mapNotNull null
                val id = item.optString("id").takeIf { it.isNotBlank() } ?: return@mapNotNull null
                val name = item.optString("name").takeIf { it.isNotBlank() } ?: return@mapNotNull null
                val ids = item.optJSONArray("trackIds")
                val trackIds = buildList {
                    if (ids != null) {
                        for (i in 0 until ids.length()) add(ids.optLong(i))
                    }
                }
                Playlist(id = id, name = name, trackIds = trackIds)
            }
        }.getOrDefault(emptyList())
    }

    fun save(playlists: List<Playlist>) {
        val array = JSONArray()
        playlists.forEach { playlist ->
            array.put(
                JSONObject().apply {
                    put("id", playlist.id)
                    put("name", playlist.name)
                    put("trackIds", JSONArray(playlist.trackIds))
                }
            )
        }
        prefs.edit().putString(KEY, array.toString()).apply()
    }

    companion object {
        private const val KEY = "playlists"

        fun newId(): String = UUID.randomUUID().toString()
    }
}
