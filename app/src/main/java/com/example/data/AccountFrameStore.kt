package com.example.data

import android.content.Context
import androidx.core.content.edit
import com.example.game.AccountFrameCatalog
import org.json.JSONArray
import org.json.JSONObject

data class AccountFrameState(
    val unlockedIds: Set<String> = setOf(DEFAULT_FRAME_ID),
    val equippedId: String = DEFAULT_FRAME_ID,
) {
    companion object {
        const val DEFAULT_FRAME_ID = AccountFrameCatalog.DEFAULT_FRAME_ID
    }
}

/**
 * Local persistent store for unlocked and equipped Account Frames per user.
 */
class AccountFrameStore(
    context: Context,
    private val userId: String,
) {
    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val storageKey = "account_frames_v1_$userId"

    fun load(): AccountFrameState {
        val raw = prefs.getString(storageKey, null) ?: return AccountFrameState()
        return runCatching {
            val obj = JSONObject(raw)
            val unlocked = mutableSetOf(AccountFrameState.DEFAULT_FRAME_ID)
            val arr = obj.optJSONArray("unlocked") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val id = arr.optString(i)
                if (id.isNotBlank()) unlocked += id
            }
            val equipped = obj.optString("equipped", AccountFrameState.DEFAULT_FRAME_ID)
                .ifBlank { AccountFrameState.DEFAULT_FRAME_ID }
            AccountFrameState(unlockedIds = unlocked, equippedId = equipped)
        }.getOrDefault(AccountFrameState())
    }

    fun save(state: AccountFrameState) {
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
        const val PREFS_NAME = "rogue_checkers_account_frames_v1"
    }
}
