package com.example.achievements

import android.content.Context
import androidx.core.content.edit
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
    val rewardBoardSkinId: String? = null,
    val rewardPieceSkinId: String? = null,
    val rewardComboSkinId: String? = null,
    val rewardFrameId: String? = null,
    val rewardMusicTrackId: String? = null,
    val isSecretReward: Boolean =
        rewardBoardSkinId != null ||
            rewardPieceSkinId != null ||
            rewardComboSkinId != null ||
            rewardFrameId != null ||
            rewardMusicTrackId != null,
)

object AchievementCatalog {
    val all: List<AchievementDef> = listOf(
        // Roguelike (Crypt Run)
        AchievementDef(
            id = "first_crypt_clear",
            title = "First Descent",
            description = "Clear Floor 1 in Crypt Run.",
            category = AchievementCategory.ROGUELIKE,
        ),
        AchievementDef(
            id = "rogue_floor_3",
            title = "Relic Seeker",
            description = "Reach Floor 3 in Crypt Run.",
            category = AchievementCategory.ROGUELIKE,
        ),
        AchievementDef(
            id = "rogue_floor_5",
            title = "Sylvan Survivor",
            description = "Reach Floor 5 in Crypt Run. Unlocks a hidden animated Forest board skin.",
            category = AchievementCategory.ROGUELIKE,
            rewardBoardSkinId = "verdant_overgrowth",
        ),
        AchievementDef(
            id = "rogue_floor_8",
            title = "Crypt Sovereign",
            description = "Reach Floor 8 in Crypt Run.",
            category = AchievementCategory.ROGUELIKE,
        ),
        AchievementDef(
            id = "relic_hoarder",
            title = "Mythic Arbiter",
            description = "Clear a Crypt Run floor with 5 or more modifiers bound. Unlocks a hidden animated piece set.",
            category = AchievementCategory.ROGUELIKE,
            rewardPieceSkinId = "phoenix_heart",
        ),
        AchievementDef(
            id = "rogue_score_5000",
            title = "Ashborn Sovereign",
            description = "Score 5,000+ points in a single Crypt Run. Unlocks a hidden animated Volcanic board skin.",
            category = AchievementCategory.ROGUELIKE,
            rewardBoardSkinId = "ember_sanctuary",
        ),
        AchievementDef(
            id = "rogue_floor_25",
            title = "Dusk Breaker",
            description = "Clear Floor 25 in Crypt Run. Unlocks the Dusk Breaker account frame.",
            category = AchievementCategory.ROGUELIKE,
            rewardFrameId = "frame_dusk_breaker",
        ),
        AchievementDef(
            id = "rogue_floor_50",
            title = "Crypt Monarch",
            description = "Defeat the Floor 50 Boss and unlock Ascension tiers. Unlocks the Crypt Monarch frame.",
            category = AchievementCategory.ROGUELIKE,
            rewardFrameId = "frame_crypt_monarch",
        ),
        AchievementDef(
            id = "rogue_asc_1",
            title = "Risen Conqueror",
            description = "Clear Floor 55 inside Ascension I: Risen Sanctum.",
            category = AchievementCategory.ROGUELIKE,
        ),
        AchievementDef(
            id = "rogue_asc_2",
            title = "Eclipse Vanquisher",
            description = "Clear Floor 70 inside Ascension II: Eclipse Citadel. Unlocks the Eclipse Corona frame.",
            category = AchievementCategory.ROGUELIKE,
            rewardFrameId = "frame_eclipse_citadel",
        ),
        AchievementDef(
            id = "rogue_asc_3",
            title = "Abyssal Legend",
            description = "Clear Floor 85 inside Ascension III: Crimson Abyss. Unlocks the Abyssal Thorns frame.",
            category = AchievementCategory.ROGUELIKE,
            rewardFrameId = "frame_crimson_abyss",
        ),
        AchievementDef(
            id = "rogue_floor_100",
            title = "Eternity Sovereign",
            description = "Clear Floor 100 in the Paragon Eternity Throne. Unlocks the hidden Eternity Prism frame.",
            category = AchievementCategory.ROGUELIKE,
            rewardFrameId = "frame_eternity_prism",
        ),
        AchievementDef(
            id = "rogue_score_25000",
            title = "Phoenix Ascendant",
            description = "Score 25,000+ points in a single Crypt Run. Unlocks the hidden Phoenix Halo frame.",
            category = AchievementCategory.ROGUELIKE,
            rewardFrameId = "frame_phoenix_halo",
        ),
        AchievementDef(
            id = "rogue_score_100000",
            title = "Crown of Scores",
            description = "Score 100,000+ points in a single Crypt Run. Unlocks the Eternal Crown of Eternity disc.",
            category = AchievementCategory.ROGUELIKE,
            rewardMusicTrackId = "music_eternity_throne",
        ),
        AchievementDef(
            id = "synergy_master",
            title = "Resonance Sovereign",
            description = "Clear a Crypt Run floor with 3 or more active Modifier Synergies. Unlocks the Devoted Velvet frame.",
            category = AchievementCategory.ROGUELIKE,
            rewardFrameId = "frame_yandere_velvet",
        ),
        AchievementDef(
            id = "curse_pact_5",
            title = "Oath of Ruin",
            description = "Clear a Crypt Run floor with 5+ Curse stacks bound. Unlocks the Eternal Crimson Abyss board.",
            category = AchievementCategory.ROGUELIKE,
            rewardBoardSkinId = "crimson_abyss",
        ),
        AchievementDef(
            id = "capture_100_career",
            title = "Century Reaper",
            description = "Claim 100+ total enemy captures in a single Crypt Run. Unlocks the Ascendant Eclipse Citadel combo meter.",
            category = AchievementCategory.ROGUELIKE,
            rewardComboSkinId = "combo_eclipse_citadel",
        ),

        // Single Player vs Computer
        AchievementDef(
            id = "ai_easy_win",
            title = "First Blood",
            description = "Defeat the Novice Computer.",
            category = AchievementCategory.SINGLE_PLAYER,
        ),
        AchievementDef(
            id = "ai_medium_win",
            title = "Knight's Bane",
            description = "Defeat the Knight Computer.",
            category = AchievementCategory.SINGLE_PLAYER,
        ),
        AchievementDef(
            id = "ai_hard_win",
            title = "Stormbreaker",
            description = "Defeat the Inquisitor Computer. Unlocks a hidden animated Tempest board skin.",
            category = AchievementCategory.SINGLE_PLAYER,
            rewardBoardSkinId = "abyssal_tempest",
        ),
        AchievementDef(
            id = "ai_trifecta",
            title = "Automaton Slayer",
            description = "Defeat Novice, Knight, and Inquisitor Computer opponents. Unlocks animated pieces & the Storm Sovereign frame.",
            category = AchievementCategory.SINGLE_PLAYER,
            rewardPieceSkinId = "storm_leviathan",
            rewardFrameId = "frame_storm_sovereign",
        ),

        // Match Mastery
        AchievementDef(
            id = "capture_master",
            title = "Bramble Reaper",
            description = "Capture 10+ enemy pieces in a single match. Unlocks a hidden animated Forest piece set.",
            category = AchievementCategory.MASTERY,
            rewardPieceSkinId = "sylvan_amber",
        ),
        AchievementDef(
            id = "veteran_10",
            title = "Seasoned Tactician",
            description = "Win 10 matches across Crypt Run or vs Computer modes. Unlocks the Sovereign Laurel frame.",
            category = AchievementCategory.MASTERY,
            rewardFrameId = "frame_sovereign_laurel",
        ),
        AchievementDef(
            id = "combo_3_chain",
            title = "Storm Caller",
            description = "Reach a 3× consecutive capture combo in Crypt Run. Unlocks a hidden animated Tempest combo meter.",
            category = AchievementCategory.ROGUELIKE,
            rewardComboSkinId = "combo_abyssal_surge",
        ),
        AchievementDef(
            id = "combo_5_chain",
            title = "Chain Reaper",
            description = "Reach a 5× consecutive capture combo in Crypt Run. Unlocks a hidden animated Forest combo meter.",
            category = AchievementCategory.ROGUELIKE,
            rewardComboSkinId = "combo_verdant_bloom",
        ),
        AchievementDef(
            id = "combo_8_chain",
            title = "Ashen Cataclysm",
            description = "Reach an 8× consecutive capture combo in Crypt Run. Unlocks a hidden animated Volcanic combo meter.",
            category = AchievementCategory.ROGUELIKE,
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
 * Local persistent tracker for earned achievements and secret animated skin unlocks
 * stored directly on this device.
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
