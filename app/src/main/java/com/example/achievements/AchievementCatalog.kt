package com.example.achievements

import android.content.Context
import androidx.annotation.StringRes
import androidx.core.content.edit
import com.example.R
import com.example.game.GameMode
import org.json.JSONArray
import org.json.JSONObject

enum class AchievementCategory(val label: String) {
    ROGUELIKE("Crypt Run"),
    SINGLE_PLAYER("Single Player"),
    MASTERY("Mastery"),
}

data class AchievementDef(
    val id: String,
    val title: String,
    val description: String,
    val category: AchievementCategory,
    @StringRes val playGamesIdRes: Int,
    val rewardBoardSkinId: String? = null,
    val rewardPieceSkinId: String? = null,
    val rewardComboSkinId: String? = null,
    val isSecretReward: Boolean = rewardBoardSkinId != null || rewardPieceSkinId != null || rewardComboSkinId != null,
)

object AchievementCatalog {
    val all: List<AchievementDef> = listOf(
        // Roguelike (Crypt Run)
        AchievementDef(
            id = "first_crypt_clear",
            title = "First Descent",
            description = "Clear Floor 1 in Crypt Run.",
            category = AchievementCategory.ROGUELIKE,
            playGamesIdRes = R.string.achievement_first_crypt_clear,
        ),
        AchievementDef(
            id = "rogue_floor_3",
            title = "Relic Seeker",
            description = "Reach Floor 3 in Crypt Run.",
            category = AchievementCategory.ROGUELIKE,
            playGamesIdRes = R.string.achievement_rogue_floor_3,
        ),
        AchievementDef(
            id = "rogue_floor_5",
            title = "Sylvan Survivor",
            description = "Reach Floor 5 in Crypt Run. Unlocks a hidden animated Forest board skin.",
            category = AchievementCategory.ROGUELIKE,
            playGamesIdRes = R.string.achievement_rogue_floor_5,
            rewardBoardSkinId = "verdant_overgrowth",
        ),
        AchievementDef(
            id = "rogue_floor_8",
            title = "Crypt Sovereign",
            description = "Reach Floor 8 in Crypt Run.",
            category = AchievementCategory.ROGUELIKE,
            playGamesIdRes = R.string.achievement_rogue_floor_8,
        ),
        AchievementDef(
            id = "relic_hoarder",
            title = "Mythic Arbiter",
            description = "Clear a Crypt Run floor with 5 or more modifiers bound. Unlocks a hidden animated piece set.",
            category = AchievementCategory.ROGUELIKE,
            playGamesIdRes = R.string.achievement_relic_hoarder,
            rewardPieceSkinId = "phoenix_heart",
        ),
        AchievementDef(
            id = "rogue_score_5000",
            title = "Ashborn Sovereign",
            description = "Score 5,000+ points in a single Crypt Run. Unlocks a hidden animated Volcanic board skin.",
            category = AchievementCategory.ROGUELIKE,
            playGamesIdRes = R.string.achievement_rogue_score_5000,
            rewardBoardSkinId = "ember_sanctuary",
        ),

        // Single Player vs AI
        AchievementDef(
            id = "ai_easy_win",
            title = "First Blood",
            description = "Defeat the Novice AI.",
            category = AchievementCategory.SINGLE_PLAYER,
            playGamesIdRes = R.string.achievement_ai_easy_win,
        ),
        AchievementDef(
            id = "ai_medium_win",
            title = "Knight's Bane",
            description = "Defeat the Knight AI.",
            category = AchievementCategory.SINGLE_PLAYER,
            playGamesIdRes = R.string.achievement_ai_medium_win,
        ),
        AchievementDef(
            id = "ai_hard_win",
            title = "Stormbreaker",
            description = "Defeat the Inquisitor AI. Unlocks a hidden animated Tempest board skin.",
            category = AchievementCategory.SINGLE_PLAYER,
            playGamesIdRes = R.string.achievement_ai_hard_win,
            rewardBoardSkinId = "abyssal_tempest",
        ),
        AchievementDef(
            id = "ai_trifecta",
            title = "Automaton Slayer",
            description = "Defeat Novice, Knight, and Inquisitor AI. Unlocks a hidden animated piece set.",
            category = AchievementCategory.SINGLE_PLAYER,
            playGamesIdRes = R.string.achievement_ai_trifecta,
            rewardPieceSkinId = "storm_leviathan",
        ),

        // Match Mastery
        AchievementDef(
            id = "capture_master",
            title = "Bramble Reaper",
            description = "Capture 10+ enemy pieces in a single match. Unlocks a hidden animated Forest piece set.",
            category = AchievementCategory.MASTERY,
            playGamesIdRes = R.string.achievement_capture_master,
            rewardPieceSkinId = "sylvan_amber",
        ),
        AchievementDef(
            id = "veteran_10",
            title = "Seasoned Tactician",
            description = "Win 10 ranked matches across Crypt Run or AI modes.",
            category = AchievementCategory.MASTERY,
            playGamesIdRes = R.string.achievement_veteran_10,
        ),
        AchievementDef(
            id = "combo_3_chain",
            title = "Storm Caller",
            description = "Reach a 3× consecutive capture combo in Crypt Run. Unlocks a hidden animated Tempest combo meter.",
            category = AchievementCategory.ROGUELIKE,
            playGamesIdRes = R.string.achievement_combo_3_chain,
            rewardComboSkinId = "combo_abyssal_surge",
        ),
        AchievementDef(
            id = "combo_5_chain",
            title = "Chain Reaper",
            description = "Reach a 5× consecutive capture combo in Crypt Run. Unlocks a hidden animated Forest combo meter.",
            category = AchievementCategory.ROGUELIKE,
            playGamesIdRes = R.string.achievement_combo_5_chain,
            rewardComboSkinId = "combo_verdant_bloom",
        ),
        AchievementDef(
            id = "combo_8_chain",
            title = "Ashen Cataclysm",
            description = "Reach an 8× consecutive capture combo in Crypt Run. Unlocks a hidden animated Volcanic combo meter.",
            category = AchievementCategory.ROGUELIKE,
            playGamesIdRes = R.string.achievement_combo_8_chain,
            rewardComboSkinId = "combo_phoenix_inferno",
        ),
    )

    fun getById(id: String): AchievementDef? = all.firstOrNull { it.id == id }
}

data class AchievementProgress(
    val unlockedIds: Set<String> = emptySet(),
    val beatenAiModes: Set<GameMode> = emptySet(),
)

/**
 * Local persistent tracker for earned achievements per signed-in user.
 * Syncs outward to Google Play Games Services when linked, and ensures
 * hidden achievement skins unlock reliably even before Play Console is linked.
 */
class AchievementStore(
    context: Context,
    private val userId: String,
) {
    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val storageKey = "ach_v1_$userId"

    fun load(): AchievementProgress {
        val raw = prefs.getString(storageKey, null) ?: return AchievementProgress()
        return runCatching {
            val obj = JSONObject(raw)
            val unlocked = mutableSetOf<String>()
            val uArr = obj.optJSONArray("unlocked") ?: JSONArray()
            for (i in 0 until uArr.length()) {
                val id = uArr.optString(i)
                if (id.isNotBlank()) unlocked += id
            }
            val aiModes = mutableSetOf<GameMode>()
            val mArr = obj.optJSONArray("beatenAi") ?: JSONArray()
            for (i in 0 until mArr.length()) {
                val key = mArr.optString(i)
                GameMode.entries.firstOrNull { it.apiKey == key }?.let { aiModes += it }
            }
            AchievementProgress(unlockedIds = unlocked, beatenAiModes = aiModes)
        }.getOrDefault(AchievementProgress())
    }

    fun save(progress: AchievementProgress) {
        val obj = JSONObject().apply {
            put("unlocked", JSONArray(progress.unlockedIds.toList()))
            put("beatenAi", JSONArray(progress.beatenAiModes.map { it.apiKey }))
        }
        prefs.edit { putString(storageKey, obj.toString()) }
    }

    fun clear() {
        prefs.edit { remove(storageKey) }
    }

    private companion object {
        const val PREFS_NAME = "rogue_checkers_achievements_v1"
    }
}
