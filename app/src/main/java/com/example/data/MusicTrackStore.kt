package com.example.data

import android.content.Context
import androidx.core.content.edit
import org.json.JSONArray
import org.json.JSONObject

data class MusicTrackState(
    val unlockedIds: Set<String> = setOf(DEFAULT_TRACK_ID),
    val equippedId: String = DEFAULT_TRACK_ID,
) {
    companion object {
        const val DEFAULT_TRACK_ID = "music_cathedral_crypt"
    }
}

/**
 * Local persistent store for unlocked and equipped 16-bit background music CDs per account/profile.
 */
class MusicTrackStore(
    context: Context,
    private val userId: String,
) {
    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val storageKey = "music_tracks_v1_$userId"

    fun load(): MusicTrackState {
        val raw = prefs.getString(storageKey, null) ?: return MusicTrackState()
        return runCatching {
            val obj = JSONObject(raw)
            val unlocked = mutableSetOf(MusicTrackState.DEFAULT_TRACK_ID)
            val arr = obj.optJSONArray("unlocked") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val id = arr.optString(i)
                if (id.isNotBlank()) unlocked += id
            }
            val equipped = obj.optString("equipped", MusicTrackState.DEFAULT_TRACK_ID)
                .ifBlank { MusicTrackState.DEFAULT_TRACK_ID }
            MusicTrackState(unlockedIds = unlocked, equippedId = equipped)
        }.getOrDefault(MusicTrackState())
    }

    fun save(state: MusicTrackState) {
        val obj = JSONObject().apply {
            put("unlocked", JSONArray(state.unlockedIds.toList()))
            put("equipped", state.equippedId)
        }
        prefs.edit(commit = true) { putString(storageKey, obj.toString()) }
    }

    fun clear() {
        prefs.edit(commit = true) { remove(storageKey) }
    }

    private companion object {
        const val PREFS_NAME = "rogue_checkers_music_tracks_v1"
    }
}
