package com.example.data

import android.content.Context
import androidx.core.content.edit
import org.json.JSONArray
import org.json.JSONObject

data class ComboSkinState(
    val unlockedIds: Set<String> = setOf(DEFAULT_COMBO_SKIN_ID),
    val equippedId: String = DEFAULT_COMBO_SKIN_ID,
) {
    companion object {
        const val DEFAULT_COMBO_SKIN_ID = "combo_obsidian"
    }
}

/**
 * Local persistent store for unlocked and equipped Combo Meter skins per signed-in account.
 * Included in Android Auto Backup and wiped cleanly on in-app account deletion.
 */
class ComboSkinStore(
    context: Context,
    private val userId: String,
) {
    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val storageKey = "combo_skins_v1_$userId"

    fun load(): ComboSkinState {
        val raw = prefs.getString(storageKey, null) ?: return ComboSkinState()
        return runCatching {
            val obj = JSONObject(raw)
            val unlocked = mutableSetOf(ComboSkinState.DEFAULT_COMBO_SKIN_ID)
            val arr = obj.optJSONArray("unlocked") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val id = arr.optString(i)
                if (id.isNotBlank()) unlocked += id
            }
            val equipped = obj.optString("equipped", ComboSkinState.DEFAULT_COMBO_SKIN_ID)
                .ifBlank { ComboSkinState.DEFAULT_COMBO_SKIN_ID }
            ComboSkinState(unlockedIds = unlocked, equippedId = equipped)
        }.getOrDefault(ComboSkinState())
    }

    fun save(state: ComboSkinState) {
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
        const val PREFS_NAME = "rogue_checkers_combo_skins_v1"
    }
}
