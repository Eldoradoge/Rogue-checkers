package com.example.data

import android.content.Context
import androidx.core.content.edit
import com.example.game.WaifuCard
import com.example.game.WaifuCardCatalog
import org.json.JSONArray
import org.json.JSONObject

data class WaifuGachaState(
    val ownedIds: Set<String> = emptySet(),
    val equippedCardId: String? = null,
    val totalPulls: Int = 0,
    val pityCounter: Int = 0,
    val duplicateCoinsConverted: Long = 0L,
) {
    val uniqueOwnedCount: Int
        get() = WaifuCardCatalog.season1Cards.count { it.id in ownedIds }
    val secretRelicsOwnedCount: Int
        get() = WaifuCardCatalog.secretRelicCards.count { it.id in ownedIds }
    val equippedCard: WaifuCard? get() = WaifuCardCatalog.getById(equippedCardId)
}

/**
 * Local persistent store for the Season 1 Sovereign Maidens binder,
 * equipped Roguelike card boost, pull pity counter, and converted coins total.
 */
class WaifuGachaStore(
    context: Context,
    private val userId: String,
) {
    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val storageKey = "waifu_gacha_v1_$userId"

    fun load(): WaifuGachaState {
        val raw = prefs.getString(storageKey, null) ?: return WaifuGachaState()
        return runCatching {
            val obj = JSONObject(raw)
            val owned = mutableSetOf<String>()
            val arr = obj.optJSONArray("owned") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val id = arr.optString(i)
                if (id.isNotBlank() && WaifuCardCatalog.getById(id) != null) {
                    owned += id
                }
            }
            val equipped = obj.optString("equipped", "").ifBlank { null }
                ?.takeIf { it in owned }
            WaifuGachaState(
                ownedIds = owned,
                equippedCardId = equipped,
                totalPulls = obj.optInt("total_pulls", 0).coerceAtLeast(0),
                pityCounter = obj.optInt("pity_counter", 0).coerceIn(0, WaifuCardCatalog.PITY_LIMIT),
                duplicateCoinsConverted = obj.optLong("dup_coins", 0L).coerceAtLeast(0L),
            )
        }.getOrDefault(WaifuGachaState())
    }

    fun save(state: WaifuGachaState) {
        val obj = JSONObject().apply {
            put("owned", JSONArray(state.ownedIds.sorted()))
            put("equipped", state.equippedCardId ?: "")
            put("total_pulls", state.totalPulls)
            put("pity_counter", state.pityCounter)
            put("dup_coins", state.duplicateCoinsConverted)
        }
        prefs.edit(commit = true) { putString(storageKey, obj.toString()) }
    }

    fun clear() {
        prefs.edit(commit = true) { remove(storageKey) }
    }

    private companion object {
        const val PREFS_NAME = "rogue_checkers_waifu_gacha_v1"
    }
}
