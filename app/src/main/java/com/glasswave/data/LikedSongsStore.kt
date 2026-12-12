package com.glasswave.data

import android.content.Context

/**
 * Persists the set of liked song ids.
 *
 * SharedPreferences is enough for a single small set and keeps the app dependency-free;
 * writes are applied asynchronously so toggling from the player never blocks a frame.
 */
class LikedSongsStore(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun load(): Set<Long> =
        prefs.getStringSet(KEY_IDS, emptySet())
            .orEmpty()
            .mapNotNull { it.toLongOrNull() }
            .toSet()

    fun save(ids: Set<Long>) {
        prefs.edit()
            .putStringSet(KEY_IDS, ids.map { it.toString() }.toSet())
            .apply()
    }

    private companion object {
        const val PREFS = "liked_songs"
        const val KEY_IDS = "liked_song_ids"
    }
}
