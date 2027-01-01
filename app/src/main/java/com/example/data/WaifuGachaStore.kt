package com.example.data

import android.content.Context
import androidx.core.content.edit
import com.example.game.WaifuCard
import com.example.game.WaifuCardCatalog
import org.json.JSONArray
import org.json.JSONObject

data class WaifuGachaState(
    val ownedIds: Set<String> = emptySet(),
    val ownedCounts: Map<String, Int> = emptyMap(),
    val equippedCardId: String? = null,
    val totalPulls: Int = 0,
    val pityCounter: Int = 0,
    val pityCounterS2: Int = 0,
    val duplicateCoinsConverted: Long = 0L,
    val lastSavedAtMillis: Long = 0L,
) {
    /** Returns how many total copies of [cardId] have been pulled (at least 1 if owned). */
    fun countFor(cardId: String): Int {
        val explicit = ownedCounts[cardId] ?: 0
        return when {
            explicit > 0 -> explicit
            cardId in ownedIds -> 1
            else -> 0
        }
    }

    fun pityFor(season: Int): Int = when (season) {
        WaifuCardCatalog.SEASON_2_NUMBER -> pityCounterS2
        else -> pityCounter
    }

    fun uniqueOwnedCountFor(season: Int): Int =
        WaifuCardCatalog.listedCardsFor(season).count { it.id in ownedIds }

    fun secretRelicsOwnedCountFor(season: Int): Int =
        WaifuCardCatalog.secretRelicsFor(season).count { it.id in ownedIds }

    val totalUniqueListedOwnedCount: Int
        get() = WaifuCardCatalog.SUPPORTED_SEASONS.sumOf { uniqueOwnedCountFor(it) }

    val totalListedCardCount: Int
        get() = WaifuCardCatalog.SUPPORTED_SEASONS.sumOf { WaifuCardCatalog.listedCardsFor(it).size }

    val totalSecretRelicsOwnedCount: Int
        get() = WaifuCardCatalog.SUPPORTED_SEASONS.sumOf { secretRelicsOwnedCountFor(it) }

    val uniqueOwnedCount: Int
        get() = uniqueOwnedCountFor(WaifuCardCatalog.SEASON_NUMBER)

    val totalCopiesOwned: Int
        get() = ownedIds.sumOf { countFor(it) }

    val secretRelicsOwnedCount: Int
        get() = secretRelicsOwnedCountFor(WaifuCardCatalog.SEASON_NUMBER)

    val equippedCard: WaifuCard? get() = WaifuCardCatalog.getById(equippedCardId)
}

/**
 * Local persistent store for the Sovereign Maidens & Grandmaster Court binders,
 * per-card pull counts, equipped Roguelike card boost, per-season pull pity counters,
 * and converted coins total.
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
            val counts = mutableMapOf<String, Int>()
            val arr = obj.optJSONArray("owned") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val id = arr.optString(i)
                if (id.isNotBlank() && WaifuCardCatalog.getById(id) != null) {
                    owned += id
                    counts[id] = maxOf(counts[id] ?: 0, 1)
                }
            }
            val countsObj = obj.optJSONObject("owned_counts")
            if (countsObj != null) {
                val keys = countsObj.keys()
                while (keys.hasNext()) {
                    val id = keys.next()
                    val count = countsObj.optInt(id, 0)
                    if (id.isNotBlank() && count > 0 && WaifuCardCatalog.getById(id) != null) {
                        owned += id
                        counts[id] = maxOf(counts[id] ?: 0, count)
                    }
                }
            }
            val equipped = obj.optString("equipped", "").ifBlank { null }
                ?.takeIf { it in owned }
            WaifuGachaState(
                ownedIds = owned,
                ownedCounts = counts,
                equippedCardId = equipped,
                totalPulls = obj.optInt("total_pulls", 0).coerceAtLeast(0),
                pityCounter = obj.optInt("pity_counter", 0).coerceIn(0, WaifuCardCatalog.PITY_LIMIT),
                pityCounterS2 = obj.optInt("pity_counter_s2", 0).coerceIn(0, WaifuCardCatalog.PITY_LIMIT),
                duplicateCoinsConverted = obj.optLong("dup_coins", 0L).coerceAtLeast(0L),
                lastSavedAtMillis = obj.optLong("last_saved_ms", 0L).coerceAtLeast(0L),
            )
        }.getOrDefault(WaifuGachaState())
    }

    /**
     * Synchronously commits the binder state to SharedPreferences and returns the save timestamp.
     */
    fun save(state: WaifuGachaState): Long {
        val savedAt = System.currentTimeMillis()
        val normalizedOwned = (state.ownedIds + state.ownedCounts.filterValues { it > 0 }.keys)
            .filter { WaifuCardCatalog.getById(it) != null }
            .toSet()
        val countsObj = JSONObject()
        normalizedOwned.sorted().forEach { id ->
            val count = maxOf(state.ownedCounts[id] ?: 0, 1)
            countsObj.put(id, count)
        }
        val obj = JSONObject().apply {
            put("owned", JSONArray(normalizedOwned.sorted()))
            put("owned_counts", countsObj)
            put("equipped", state.equippedCardId?.takeIf { it in normalizedOwned } ?: "")
            put("total_pulls", state.totalPulls.coerceAtLeast(0))
            put("pity_counter", state.pityCounter.coerceIn(0, WaifuCardCatalog.PITY_LIMIT))
            put("pity_counter_s2", state.pityCounterS2.coerceIn(0, WaifuCardCatalog.PITY_LIMIT))
            put("dup_coins", state.duplicateCoinsConverted.coerceAtLeast(0L))
            put("last_saved_ms", savedAt)
        }
        prefs.edit(commit = true) { putString(storageKey, obj.toString()) }
        return savedAt
    }

    fun clear() {
        prefs.edit(commit = true) { remove(storageKey) }
    }

    companion object {
        const val PREFS_NAME = "rogue_checkers_waifu_gacha_v1"
    }
}
