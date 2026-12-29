package com.example.achievements

import android.content.Context
import androidx.core.content.edit
import com.example.game.GameMode
import com.example.game.RogueModifierCatalog
import com.example.game.SynergyResonance
import com.example.game.UpgradeRarity
import org.json.JSONArray
import org.json.JSONObject

enum class AchievementCategory(val label: String) {
    ROGUELIKE("Crypt Run"),
    SINGLE_PLAYER("Single Player"),
    LOCAL_PVP("Duel (2P)"),
    MASTERY("Mastery"),
    GACHA("Collection"),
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
    val isRelicModifier: Boolean = false,
    val isSynergyCombo: Boolean = false,
    val isHiddenUntilUnlocked: Boolean = false,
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
        // --- 10 Crazy-Hard Roguelike Feat Achievements (Frame Rewards) ---
        AchievementDef(
            id = "feat_triple_jump_turn",
            title = "Chain Dancer",
            description = "Land a 3+ capture multi-jump chain in a single turn during Crypt Run. Unlocks the Chain Dancer frame.",
            category = AchievementCategory.ROGUELIKE,
            rewardFrameId = "frame_chain_dancer",
        ),
        AchievementDef(
            id = "feat_pierce_shielded_king",
            title = "Regicide Breaker",
            description = "Pierce-break through a shielded enemy King in Crypt Run. Unlocks the Regicide Breaker frame.",
            category = AchievementCategory.ROGUELIKE,
            rewardFrameId = "frame_regicide_breaker",
        ),
        AchievementDef(
            id = "feat_triple_elim_move",
            title = "Cataclysm Spark",
            description = "Eliminate 3+ foes in one move via jumps, Pyre splash, or Chain Smite in Crypt Run. Unlocks the Cataclysm Spark frame.",
            category = AchievementCategory.ROGUELIKE,
            rewardFrameId = "frame_cataclysm_spark",
        ),
        AchievementDef(
            id = "feat_flawless_boss",
            title = "Untouchable",
            description = "Clear a Crypt Run Boss floor without losing a single piece. Unlocks the Untouchable frame.",
            category = AchievementCategory.ROGUELIKE,
            rewardFrameId = "frame_untouchable",
        ),
        AchievementDef(
            id = "feat_one_piece_win",
            title = "Last Stand",
            description = "Win a Crypt Run floor with only 1 piece left standing. Unlocks the Last Stand frame.",
            category = AchievementCategory.ROGUELIKE,
            rewardFrameId = "frame_last_stand",
        ),
        AchievementDef(
            id = "feat_combo_10_chain",
            title = "Combo Deity",
            description = "Reach a 10× consecutive capture combo in Crypt Run. Unlocks the Eternal Combo Deity frame.",
            category = AchievementCategory.ROGUELIKE,
            rewardFrameId = "frame_combo_deity",
        ),
        AchievementDef(
            id = "feat_curse_10_clear",
            title = "Curse Martyr",
            description = "Clear a Crypt Run floor with 10+ Curse stacks bound. Unlocks the Eternal Curse Martyr frame.",
            category = AchievementCategory.ROGUELIKE,
            rewardFrameId = "frame_curse_martyr",
        ),
        AchievementDef(
            id = "feat_inquisitor_floor_25",
            title = "Grand Inquisitor",
            description = "Clear Floor 25+ in Crypt Run while set to Inquisitor AI difficulty. Unlocks the Grand Inquisitor frame.",
            category = AchievementCategory.ROGUELIKE,
            rewardFrameId = "frame_inquisitor_crypt",
        ),
        AchievementDef(
            id = "feat_king_hunter_3",
            title = "Giant Slayer",
            description = "Capture 3+ enemy Kings in a single Crypt Run floor. Unlocks the Giant Slayer frame.",
            category = AchievementCategory.ROGUELIKE,
            rewardFrameId = "frame_giant_slayer",
        ),
        AchievementDef(
            id = "feat_grand_board_synergy",
            title = "Apex Architect",
            description = "Clear a 12×12 Crypt Run floor with 4+ active Modifier Synergies. Unlocks the Apex Architect frame.",
            category = AchievementCategory.ROGUELIKE,
            rewardFrameId = "frame_apex_architect",
        ),
        // --- 5 Single-Player Difficulty Achievements ---
        AchievementDef(
            id = "ai_easy_flawless",
            title = "Unscathed Initiate",
            description = "Defeat the Novice Computer without losing a single piece.",
            category = AchievementCategory.SINGLE_PLAYER,
        ),
        AchievementDef(
            id = "ai_medium_flawless",
            title = "Flawless Duelist",
            description = "Defeat the Knight Computer without losing a single piece.",
            category = AchievementCategory.SINGLE_PLAYER,
        ),
        AchievementDef(
            id = "ai_hard_flawless",
            title = "Grandmaster's Grace",
            description = "Defeat the Inquisitor Computer without losing a single piece.",
            category = AchievementCategory.SINGLE_PLAYER,
        ),
        AchievementDef(
            id = "ai_hard_streak_3",
            title = "Inquisitor Bane",
            description = "Claim 3 victories against the Inquisitor Computer.",
            category = AchievementCategory.SINGLE_PLAYER,
        ),
        AchievementDef(
            id = "ai_combo_4_sp",
            title = "Relentless Precision",
            description = "Reach a 4× capture combo against any Computer opponent.",
            category = AchievementCategory.SINGLE_PLAYER,
        ),
        // --- 3 Local 2P Duel Achievements ---
        AchievementDef(
            id = "pvp_first_match",
            title = "Rival's Pact",
            description = "Complete a local Duel (2P) match.",
            category = AchievementCategory.LOCAL_PVP,
        ),
        AchievementDef(
            id = "pvp_combo_3",
            title = "Tabletop Showdown",
            description = "Land a 3× capture combo by either player in Duel (2P).",
            category = AchievementCategory.LOCAL_PVP,
        ),
        AchievementDef(
            id = "pvp_capture_10",
            title = "Living Room Sweep",
            description = "Claim 10+ captures by the winner in a Duel (2P) match.",
            category = AchievementCategory.LOCAL_PVP,
        ),
        // --- 2 Cross-Mode Mastery Achievements ---
        AchievementDef(
            id = "rogue_clear_knight",
            title = "Tempered Descent",
            description = "Clear Floor 10 in Crypt Run on Knight or Inquisitor difficulty.",
            category = AchievementCategory.MASTERY,
        ),
        AchievementDef(
            id = "veteran_50",
            title = "Crypt Warlord",
            description = "Win 50 matches across Crypt Run or vs Computer modes.",
            category = AchievementCategory.MASTERY,
        ),
        // --- 16 Top-Tier Hard Play & Combo Achievements (Each Grants a New Unlock!) ---
        AchievementDef(
            id = "play_quad_jump_turn",
            title = "Phantom Quad",
            description = "Land a 4+ capture multi-jump chain in a single turn. Unlocks the Phantom Quad combo meter.",
            category = AchievementCategory.MASTERY,
            rewardComboSkinId = "combo_phantom_quad",
        ),
        AchievementDef(
            id = "play_penta_elim_move",
            title = "Board Breaker",
            description = "Eliminate 5+ enemies in a single move via jumps, Pyre splash, or smites. Unlocks the Supernova Prism board.",
            category = AchievementCategory.ROGUELIKE,
            rewardBoardSkinId = "supernova_prism",
        ),
        AchievementDef(
            id = "play_combo_12_chain",
            title = "Eternal Cascade",
            description = "Reach a 12× consecutive capture combo in Crypt Run. Unlocks the Astral Cascade piece set.",
            category = AchievementCategory.ROGUELIKE,
            rewardPieceSkinId = "astral_cascade",
        ),
        AchievementDef(
            id = "play_combo_15_chain",
            title = "Mythic Overdrive",
            description = "Reach a 15× consecutive capture combo in Crypt Run. Unlocks the Overdrive Symphony music disc.",
            category = AchievementCategory.ROGUELIKE,
            rewardMusicTrackId = "music_overdrive_symphony",
        ),
        AchievementDef(
            id = "play_combo_20_chain",
            title = "Godslayer Streak",
            description = "Reach a 20× consecutive capture combo in Crypt Run. Unlocks the Godslayer Halo account frame.",
            category = AchievementCategory.ROGUELIKE,
            rewardFrameId = "frame_godslayer_halo",
        ),
        AchievementDef(
            id = "play_flying_king_triple",
            title = "Skyward Reaper",
            description = "Land a 3+ jump chain in one turn with a Flying King on a 10×10+ board. Unlocks the Skyward Rift combo meter.",
            category = AchievementCategory.ROGUELIKE,
            rewardComboSkinId = "combo_skyward_rift",
        ),
        AchievementDef(
            id = "play_frost_shatter_combo",
            title = "Absolute Zero",
            description = "Capture a frozen enemy in Crypt Run. Unlocks the Cryo Sanctum animated board.",
            category = AchievementCategory.ROGUELIKE,
            rewardBoardSkinId = "cryo_sanctum",
        ),
        AchievementDef(
            id = "play_thorn_kill_king",
            title = "Iron Counter",
            description = "Slay an attacking foe via Thorn Mail retaliation. Unlocks the Iron Thorn animated piece set.",
            category = AchievementCategory.ROGUELIKE,
            rewardPieceSkinId = "iron_thorn",
        ),
        AchievementDef(
            id = "play_revive_and_win",
            title = "Back from the Ashes",
            description = "Have a fallen piece resurrect and still win the match. Unlocks the Ashes Requiem music disc.",
            category = AchievementCategory.ROGUELIKE,
            rewardMusicTrackId = "music_ashes_requiem",
        ),
        AchievementDef(
            id = "play_coronation_smite",
            title = "Crown Thunderbolt",
            description = "Trigger a Coronation Smite when promoting a pawn to King. Unlocks the Crown Thunderbolt frame.",
            category = AchievementCategory.ROGUELIKE,
            rewardFrameId = "frame_crown_bolt",
        ),
        AchievementDef(
            id = "play_chess_assassin",
            title = "Royal Checkmate",
            description = "Capture an enemy King or Chess piece using your own Chess Knight, Rook, or Backline Assassin. Unlocks the Obsidian Cavalier pieces.",
            category = AchievementCategory.ROGUELIKE,
            rewardPieceSkinId = "obsidian_cavalier",
        ),
        AchievementDef(
            id = "play_triple_crown_match",
            title = "Kingmaker",
            description = "Promote 3+ pawns into Kings during a single match. Unlocks the Kingmaker Diadem frame.",
            category = AchievementCategory.MASTERY,
            rewardFrameId = "frame_kingmaker_diadem",
        ),
        AchievementDef(
            id = "play_full_board_sweep",
            title = "Total Annihilation",
            description = "Win a match with 6+ captures while keeping 8+ of your pieces standing. Unlocks the Gilded Annihilation board.",
            category = AchievementCategory.MASTERY,
            rewardBoardSkinId = "gilded_annihilation",
        ),
        AchievementDef(
            id = "play_sp_combo_6",
            title = "Grandmaster Chain",
            description = "Reach a 6× capture combo against the Knight or Inquisitor Computer. Unlocks the Grandmaster Arc combo meter.",
            category = AchievementCategory.SINGLE_PLAYER,
            rewardComboSkinId = "combo_grandmaster_arc",
        ),
        AchievementDef(
            id = "play_pvp_combo_5",
            title = "Rivalry Unchained",
            description = "Reach a 5× capture combo in a local Duel (2P) match. Unlocks the Rivalry Spark frame.",
            category = AchievementCategory.LOCAL_PVP,
            rewardFrameId = "frame_rivalry_spark",
        ),
        AchievementDef(
            id = "play_back_from_brink",
            title = "Miracle Reversal",
            description = "Win a match after losing 8 or more of your own pieces. Unlocks the Miracle Dawn music disc.",
            category = AchievementCategory.MASTERY,
            rewardMusicTrackId = "music_miracle_dawn",
        ),
    ) + synergyAchievements + relicModifierAchievements + gachaAchievements

    private val synergyAchievements: List<AchievementDef>
        get() = SynergyResonance.entries.map { syn ->
            AchievementDef(
                id = "synergy_${syn.id}",
                title = "Synergy: ${syn.title}",
                description = "Awaken ${syn.title} in Crypt Run (${syn.requirementText}).",
                category = AchievementCategory.ROGUELIKE,
                isSynergyCombo = true,
            )
        }

    private val relicModifierAchievements: List<AchievementDef>
        get() = RogueModifierCatalog.all
            .filter { it.rarity == UpgradeRarity.RELIC }
            .map { mod ->
                AchievementDef(
                    id = "relic_mod_${mod.id}",
                    title = "Relic: ${mod.title}",
                    description = "Bind the top-tier Relic modifier ${mod.title} in Crypt Run (${mod.description}).",
                    category = AchievementCategory.ROGUELIKE,
                    isRelicModifier = true,
                )
            }

    private val gachaAchievements: List<AchievementDef>
        get() = listOf(
        AchievementDef(
            id = "gacha_first_summon",
            title = "First Invocation",
            description = "Perform your first Sovereign Maidens summon.",
            category = AchievementCategory.GACHA,
        ),
        AchievementDef(
            id = "gacha_ten_pull",
            title = "Grand Summoner",
            description = "Perform a discounted 10× Sovereign Maidens summon (90,000¢).",
            category = AchievementCategory.GACHA,
        ),
        AchievementDef(
            id = "gacha_equip_card",
            title = "Bound Patron",
            description = "Equip a Sovereign Maidens card from your binder for Roguelike runs.",
            category = AchievementCategory.GACHA,
        ),
        AchievementDef(
            id = "gacha_first_rare",
            title = "Emerald Scout",
            description = "Pull your first Rare card from Season 1.",
            category = AchievementCategory.GACHA,
        ),
        AchievementDef(
            id = "gacha_first_epic",
            title = "Velvet Courtier",
            description = "Pull your first Epic card from Season 1.",
            category = AchievementCategory.GACHA,
        ),
        AchievementDef(
            id = "gacha_first_legendary",
            title = "Starlight Blessed",
            description = "Pull your first Legendary card from Season 1.",
            category = AchievementCategory.GACHA,
        ),
        AchievementDef(
            id = "gacha_first_mythic",
            title = "Celestial Audience",
            description = "Pull your first Mythic card from Season 1.",
            category = AchievementCategory.GACHA,
        ),
        AchievementDef(
            id = "gacha_first_chase",
            title = "Against All Odds",
            description = "Pull any harder-rate Chase card from Season 1.",
            category = AchievementCategory.GACHA,
        ),
        AchievementDef(
            id = "gacha_binder_25",
            title = "Novice Archivist",
            description = "Collect 25 unique listed cards in the Season 1 binder.",
            category = AchievementCategory.GACHA,
        ),
        AchievementDef(
            id = "gacha_binder_50",
            title = "Gilded Collector",
            description = "Collect 50 unique listed cards in the Season 1 binder.",
            category = AchievementCategory.GACHA,
        ),
        AchievementDef(
            id = "gacha_binder_75",
            title = "Master Archivist",
            description = "Collect 75 unique listed cards in the Season 1 binder.",
            category = AchievementCategory.GACHA,
        ),
        AchievementDef(
            id = "gacha_season_1_complete",
            title = "Sovereign Completionist",
            description = "Collect all 100 listed cards in the Season 1 binder!",
            category = AchievementCategory.GACHA,
        ),
        AchievementDef(
            id = "gacha_fifty_pulls",
            title = "Devoted Patron",
            description = "Complete 50 total Sovereign Maidens summons.",
            category = AchievementCategory.GACHA,
        ),
        AchievementDef(
            id = "gacha_dup_coins_100k",
            title = "Alchemical Refund",
            description = "Convert 100,000+ Sovereigns worth of duplicate card pulls into coins.",
            category = AchievementCategory.GACHA,
        ),
        AchievementDef(
            id = "gacha_rogue_win_with_card",
            title = "Empowered Ascent",
            description = "Clear a Crypt Run floor with a Sovereign Maidens card equipped.",
            category = AchievementCategory.GACHA,
        ),
        AchievementDef(
            id = "gacha_rogue_boss_with_card",
            title = "Patron's Triumph",
            description = "Defeat a Crypt Run boss floor with a Sovereign Maidens card equipped.",
            category = AchievementCategory.GACHA,
        ),
        AchievementDef(
            id = "gacha_secret_relic_first",
            title = "Whisper of the Unlisted",
            description = "Discover a secret unlisted Relic Rare card in Season 1.",
            category = AchievementCategory.GACHA,
            isHiddenUntilUnlocked = true,
        ),
        AchievementDef(
            id = "gacha_secret_relic_all",
            title = "Keeper of Forbidden Relics",
            description = "Discover all 6 secret unlisted Relic Rare cards in Season 1!",
            category = AchievementCategory.GACHA,
            isHiddenUntilUnlocked = true,
        ),
    )

    fun getById(id: String): AchievementDef? = all.firstOrNull { it.id == id }
}

data class AchievementProgress(
    val unlockedIds: Set<String> = emptySet(),
    val beatenAiModes: Set<GameMode> = emptySet(),
    val hardAiWins: Int = 0,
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
            val hardAiWins = obj.optInt("hardAiWins", 0)
            AchievementProgress(unlockedIds = unlocked, beatenAiModes = aiModes, hardAiWins = hardAiWins)
        }.getOrDefault(AchievementProgress())
    }

    fun save(progress: AchievementProgress) {
        val obj = JSONObject().apply {
            put("unlocked", JSONArray(progress.unlockedIds.toList()))
            put("beatenAi", JSONArray(progress.beatenAiModes.map { it.apiKey }))
            put("hardAiWins", progress.hardAiWins)
        }
        prefs.edit(commit = true) { putString(storageKey, obj.toString()) }
    }

    fun clear() {
        prefs.edit(commit = true) { remove(storageKey) }
    }

    private companion object {
        const val PREFS_NAME = "rogue_checkers_achievements_v1"
    }
}
