package com.example.game

/**
 * Grimoire of pure-gameplay Roguelike Modifiers across 6 categories:
 * Blade, Aegis, Royalty, Shadow, Arcana, and Curse.
 *
 * Score and Sovereign bonuses come from capture combos, consecutive match wins,
 * and the active Curse Multiplier (+25% winnings per Curse stack).
 */
object RogueModifierCatalog {

    const val CURSE_MULTIPLIER_PER_STACK = 0.25

    val all: List<RogueModifier> = listOf(
        // ============================================================
        // BLADE — Offense, Pierce, Pyre & Enemy Breaking (17)
        // ============================================================
        RogueModifier("core_ember", "Ember Capture", "PYRE", "Whenever your Kings capture, blast 1 adjacent enemy piece.", ModifierCategory.BLADE, UpgradeRarity.EPIC, 1, ModifierEffect(grantEmberCapture = true)),
        RogueModifier("blade_exec_edge", "Executioner's Edge", "EXEC", "King captures unleash +1 extra Ember blast target.", ModifierCategory.BLADE, UpgradeRarity.EPIC, 2, ModifierEffect(grantEmberCapture = true, emberRange = 1)),
        RogueModifier("blade_sanguine_surge", "Sanguine Surge", "SURGE", "All pawns gain Ember Blast on capture, not only Kings!", ModifierCategory.BLADE, UpgradeRarity.RELIC, 1, ModifierEffect(grantEmberCapture = true, emberForAllPieces = true)),
        RogueModifier("blade_reaper_toll", "Reaper's Toll", "REAP", "Banish 1 enemy frontline pawn at the start of every battle.", ModifierCategory.BLADE, UpgradeRarity.RELIC, 1, ModifierEffect(enemyPawnRemove = 1)),
        RogueModifier("blade_armor_piercer", "Armor Piercer", "PIERC", "Your captures shatter ALL enemy wards and slay the target outright!", ModifierCategory.BLADE, UpgradeRarity.RELIC, 1, ModifierEffect(pierceShield = true)),
        RogueModifier("blade_chain_lightning", "Chain Lightning", "ZAP", "Every multi-jump continuation smites 1 enemy anywhere on the board.", ModifierCategory.BLADE, UpgradeRarity.EPIC, 2, ModifierEffect(chainSmiteCount = 1)),
        RogueModifier("blade_shatter_blast", "Shatter Blast", "SHATR", "Cracking an enemy shield triggers an Ember blast on an adjacent foe.", ModifierCategory.BLADE, UpgradeRarity.RARE, 1, ModifierEffect(emberOnShieldBreak = true)),
        RogueModifier("blade_vampiric_fang", "Vampiric Fang", "VAMP", "Capturing or cracking a shielded foe steals +1 shield for your attacker.", ModifierCategory.BLADE, UpgradeRarity.EPIC, 1, ModifierEffect(vampireStealShield = true)),
        RogueModifier("blade_decapitate", "Decapitate", "DECAP", "Demote 1 starting enemy King back into a regular pawn.", ModifierCategory.BLADE, UpgradeRarity.EPIC, 1, ModifierEffect(enemyKingDemote = 1)),
        RogueModifier("blade_blight_strike", "Blight Strike", "BLIGT", "Strip 2 enemy starting shields before Turn 1.", ModifierCategory.BLADE, UpgradeRarity.RARE, 2, ModifierEffect(enemyShieldStrip = 2)),
        RogueModifier("blade_bone_crusher", "Bone Crusher", "CRUSH", "Strip 1 enemy starting shield and equip 1 Thorn Mail.", ModifierCategory.BLADE, UpgradeRarity.COMMON, 3, ModifierEffect(enemyShieldStrip = 1, thornTargets = 1)),
        RogueModifier("blade_butcher_hook", "Butcher's Hook", "HOOK", "Strip 1 enemy Thorn Mail piece and 1 shield at match start.", ModifierCategory.BLADE, UpgradeRarity.COMMON, 3, ModifierEffect(enemyThornStrip = 1, enemyShieldStrip = 1)),
        RogueModifier("blade_opening_salvo", "Opening Salvo", "SALVO", "Fire 1 smite bolt at the enemy before Turn 1 begins.", ModifierCategory.BLADE, UpgradeRarity.RARE, 2, ModifierEffect(smiteOnStart = 1)),
        RogueModifier("blade_storm_barrage", "Storm Barrage", "STORM", "Fire 1 smite bolt and strip 1 enemy shield as battle starts!", ModifierCategory.BLADE, UpgradeRarity.RELIC, 1, ModifierEffect(smiteOnStart = 1, enemyShieldStrip = 1)),
        RogueModifier("blade_cinder_wave", "Cinder Wave", "CINDR", "Ember blasts hit +1 extra adjacent enemy and trigger on shield breaks.", ModifierCategory.BLADE, UpgradeRarity.EPIC, 1, ModifierEffect(grantEmberCapture = true, emberRange = 1, emberOnShieldBreak = true)),
        RogueModifier("blade_crimson_spite", "Crimson Spite", "SPITE", "When an enemy slays your piece, it detonates and hits 1 adjacent foe!", ModifierCategory.BLADE, UpgradeRarity.RARE, 1, ModifierEffect(martyrExplode = true)),
        RogueModifier("blade_momentum_spikes", "Momentum Spikes", "SPIKE", "Completing a multi-jump equips your jumping piece with Thorn Mail.", ModifierCategory.BLADE, UpgradeRarity.COMMON, 1, ModifierEffect(thornOnMultiJump = true)),
        RogueModifier("blade_solar_lance", "Solar Lance", "LANCE", "Whenever your Kings capture, smite 1 enemy anywhere on the board.", ModifierCategory.BLADE, UpgradeRarity.EPIC, 1, ModifierEffect(kingCaptureSmite = 1)),
        RogueModifier("blade_shockwave_leap", "Shockwave Leap", "SHOCK", "Multi-jump continuations blast 1 adjacent enemy around your landing square.", ModifierCategory.BLADE, UpgradeRarity.RELIC, 1, ModifierEffect(emberOnMultiJump = true)),
        RogueModifier("blade_giant_slayer", "Giant Slayer", "SLAY", "Slaying an enemy King or Chess piece blasts 1 adjacent foe and grants +1 ward.", ModifierCategory.BLADE, UpgradeRarity.RARE, 2, ModifierEffect(slayEliteBlast = true)),
        RogueModifier("blade_siege_breaker", "Siege Breaker", "SIEGE", "Strip 2 enemy starting shields and 1 enemy Thorn Mail before Turn 1.", ModifierCategory.BLADE, UpgradeRarity.EPIC, 2, ModifierEffect(enemyShieldStrip = 2, enemyThornStrip = 1)),
        RogueModifier("blade_shadow_gambit", "Crimson Ambush", "AMBSH", "Deploy 1 Backline Assassin with Thorn Mail (vanishes in smoke after a capture). Any Chess/Assassin capture fires 1 smite bolt!", ModifierCategory.BLADE, UpgradeRarity.RELIC, 1, ModifierEffect(backlineAssassins = 1, chessPieceThorns = true, eliteCaptureSmite = 1)),

        // ============================================================
        // AEGIS — Defense, Wards, Thorns & Survival (18)
        // ============================================================
        RogueModifier("core_aegis", "Aegis Plating", "AEGIS", "Grant 1 shield charge to 2 frontline pieces. Blocks the first capture.", ModifierCategory.AEGIS, UpgradeRarity.COMMON, 3, ModifierEffect(extraShields = 2)),
        RogueModifier("core_thorn", "Thorn Mail", "THORN", "Equip 2 frontline pieces with thorns that strike their captor.", ModifierCategory.AEGIS, UpgradeRarity.RARE, 3, ModifierEffect(thornTargets = 2)),
        RogueModifier("aegis_sanctified", "Sanctified Plate", "SANCT", "All 4 frontline pieces start with a protective shield.", ModifierCategory.AEGIS, UpgradeRarity.RARE, 1, ModifierEffect(shieldFrontRow = true)),
        RogueModifier("aegis_iron_bastion", "Iron Bastion", "BASTN", "Grant 1 shield charge to 2 back-rank guardians.", ModifierCategory.AEGIS, UpgradeRarity.COMMON, 3, ModifierEffect(backrankShields = 2)),
        RogueModifier("aegis_gargoyle", "Gargoyle Skin", "GARG", "Add 2 shield charges and 1 Thorn Mail to your frontline.", ModifierCategory.AEGIS, UpgradeRarity.RARE, 3, ModifierEffect(extraShields = 2, thornTargets = 1)),
        RogueModifier("aegis_crypt_ward", "Crypt Ward", "WARD", "Every starting King begins each match with +1 shield charge.", ModifierCategory.AEGIS, UpgradeRarity.COMMON, 3, ModifierEffect(kingShields = 1)),
        RogueModifier("aegis_last_stand", "Last Stand", "STAND", "Your first fallen piece each match resurrects on an open back square.", ModifierCategory.AEGIS, UpgradeRarity.EPIC, 2, ModifierEffect(reviveCount = 1)),
        RogueModifier("aegis_martyr_vow", "Martyr's Vow", "MARTY", "Equip 2 pieces with Thorn Mail and resurrect 1 fallen piece.", ModifierCategory.AEGIS, UpgradeRarity.EPIC, 2, ModifierEffect(thornTargets = 2, reviveCount = 1)),
        RogueModifier("aegis_reliquary", "Reliquary Shell", "RELIQ", "Grant 3 total shield charges spread across your frontline.", ModifierCategory.AEGIS, UpgradeRarity.EPIC, 2, ModifierEffect(extraShields = 3)),
        RogueModifier("aegis_ossuary", "Ossuary Wall", "OSSUA", "All 4 back-rank pieces begin shielded.", ModifierCategory.AEGIS, UpgradeRarity.RARE, 2, ModifierEffect(backrankShields = 4)),
        RogueModifier("aegis_wrought_iron", "Wrought Iron", "IRON", "Equip 4 frontline pieces with Thorn Mail spikes.", ModifierCategory.AEGIS, UpgradeRarity.RARE, 2, ModifierEffect(thornTargets = 4)),
        RogueModifier("aegis_bramble_gate", "Bramble Gate", "BRAMB", "Equip 2 back-rank guardians with Thorn Mail spikes.", ModifierCategory.AEGIS, UpgradeRarity.COMMON, 2, ModifierEffect(backRankThorns = 2)),
        RogueModifier("aegis_saints_grace", "Saints' Grace", "GRACE", "Crowning grants the newly minted King +1 shield charge.", ModifierCategory.AEGIS, UpgradeRarity.COMMON, 3, ModifierEffect(shieldOnCrown = 1)),
        RogueModifier("aegis_stoneform", "Stoneform", "STONE", "Every 3rd capture restores 1 shield charge to your capturing piece.", ModifierCategory.AEGIS, UpgradeRarity.RARE, 1, ModifierEffect(shieldOnCaptureEvery = 3)),
        RogueModifier("aegis_blood_sip", "Sanguine Ward", "SWARD", "Every 2nd capture grants +1 shield charge to your capturing piece.", ModifierCategory.AEGIS, UpgradeRarity.EPIC, 1, ModifierEffect(shieldOnCaptureEvery = 2)),
        RogueModifier("aegis_frost_ward", "Glacial Ward", "FWARD", "Whenever your shield blocks an attack, freeze the attacker for 1 turn!", ModifierCategory.AEGIS, UpgradeRarity.RARE, 1, ModifierEffect(freezeOnShieldBreak = true)),
        RogueModifier("aegis_chain_fortify", "Battle Hymn", "HYMN", "Multi-jump continuations grant +1 shield charge to your jumper.", ModifierCategory.AEGIS, UpgradeRarity.RARE, 2, ModifierEffect(fortifyOnMultiJump = 1)),
        RogueModifier("aegis_soul_anchor", "Soul Anchor", "ANCHR", "Resurrect 1 fallen piece each battle and grant +2 frontline wards!", ModifierCategory.AEGIS, UpgradeRarity.RELIC, 1, ModifierEffect(reviveCount = 1, extraShields = 2)),
        RogueModifier("aegis_paladin_oath", "Paladin's Oath", "OATH", "Whenever you crown a piece, ALL your Kings gain +1 shield charge.", ModifierCategory.AEGIS, UpgradeRarity.EPIC, 2, ModifierEffect(wardAllKingsOnCrown = true)),
        RogueModifier("aegis_mirror_spikes", "Mirror Spikes", "MIRSP", "Equip 2 back-rank guardians with Thorn Mail AND +1 shield charge each.", ModifierCategory.AEGIS, UpgradeRarity.RARE, 2, ModifierEffect(backRankThorns = 2, backrankShields = 2)),
        RogueModifier("aegis_tempest_shield", "Tempest Shield", "TMPS", "Whenever your ward absorbs an attack, blast 1 adjacent enemy!", ModifierCategory.AEGIS, UpgradeRarity.RELIC, 1, ModifierEffect(emberOnDefendBlock = true)),
        RogueModifier("aegis_phalanx", "Steel Phalanx", "PHLNX", "Every starting Chess Knight, Rook, and Assassin begins with +2 shield charges.", ModifierCategory.AEGIS, UpgradeRarity.EPIC, 2, ModifierEffect(chessPieceShields = 2)),
        RogueModifier("aegis_eternal_ward", "Aegis Overcharge", "OVER", "Grant +3 frontline wards, ward all Kings on crown, and fortify +1 on multi-jumps!", ModifierCategory.AEGIS, UpgradeRarity.EPIC, 2, ModifierEffect(extraShields = 3, wardAllKingsOnCrown = true, fortifyOnMultiJump = 1)),

        // ============================================================
        // ROYALTY — Crowning, Kings & Army Growth (18)
        // ============================================================
        RogueModifier("roy_chess_knight", "Warhorse", "KNGHT", "Adds 1 Chess Knight per stack. Jumps in an L-shape and captures any enemy along its path when the landing square is empty.", ModifierCategory.ROYALTY, UpgradeRarity.RARE, 2, ModifierEffect(extraKnights = 1)),
        RogueModifier("roy_chess_rook", "Citadel Rook", "ROOK", "Adds 1 Chess Rook per stack. Slides horizontally or vertically and captures the first enemy in line onto any empty square beyond it.", ModifierCategory.ROYALTY, UpgradeRarity.RARE, 2, ModifierEffect(extraRooks = 1)),
        RogueModifier("core_crown", "Royal Decree", "KING", "Crown 1 additional frontline piece as a King at match start.", ModifierCategory.ROYALTY, UpgradeRarity.RARE, 3, ModifierEffect(startKings = 1)),
        RogueModifier("core_reinforce", "Reinforcements", "+PAWN", "Deploy 1 bonus pawn on an open forward square each battle.", ModifierCategory.ROYALTY, UpgradeRarity.COMMON, 2, ModifierEffect(extraPawns = 1)),
        RogueModifier("roy_dark_coronation", "Dark Coronation", "CORON", "Crowning strikes 1 enemy piece (breaks shield or destroys it!).", ModifierCategory.ROYALTY, UpgradeRarity.EPIC, 2, ModifierEffect(burnEnemyOnCrown = 1)),
        RogueModifier("roy_sovereign_wrath", "Sovereign's Wrath", "WRATH", "Crowning blasts 2 enemy pieces anywhere on the board!", ModifierCategory.ROYALTY, UpgradeRarity.RELIC, 1, ModifierEffect(burnEnemyOnCrown = 2)),
        RogueModifier("roy_obsidian_throne", "Obsidian Throne", "THRON", "Start with 1 additional frontline King and +1 shield on all starting Kings!", ModifierCategory.ROYALTY, UpgradeRarity.RELIC, 1, ModifierEffect(startKings = 1, kingShields = 1)),
        RogueModifier("roy_citadel_regent", "Citadel Regent", "CITAD", "Crown 1 back-rank guardian as a King at match start.", ModifierCategory.ROYALTY, UpgradeRarity.RARE, 3, ModifierEffect(startBackRankKings = 1)),
        RogueModifier("roy_prince_ashes", "Prince of Ashes", "PRNCE", "Deploy 1 bonus pawn and grant 1 frontline shield.", ModifierCategory.ROYALTY, UpgradeRarity.RARE, 2, ModifierEffect(extraPawns = 1, extraShields = 1)),
        RogueModifier("roy_cursed_lineage", "Cursed Lineage", "LINEG", "Deploy 1 extra forward pawn and grant 1 frontline shield!", ModifierCategory.ROYALTY, UpgradeRarity.EPIC, 1, ModifierEffect(extraPawns = 1, extraShields = 1)),
        RogueModifier("roy_regent_stride", "Regent's Stride", "REGNT", "Your Kings glide across diagonals and start with +1 shield.", ModifierCategory.ROYALTY, UpgradeRarity.EPIC, 1, ModifierEffect(grantFlyingKing = true, kingShields = 1)),
        RogueModifier("roy_bone_mail", "Diadem of Thorns", "DIADM", "Crowning automatically grants Thorn Mail to the new King.", ModifierCategory.ROYALTY, UpgradeRarity.RARE, 1, ModifierEffect(thornOnCrown = true, thornTargets = 1)),
        RogueModifier("roy_royal_summons", "Royal Summons", "SUMMN", "Whenever a pawn is crowned, summon 1 fresh pawn on your back rank.", ModifierCategory.ROYALTY, UpgradeRarity.EPIC, 1, ModifierEffect(spawnPawnOnCrown = 1)),
        RogueModifier("roy_short_coronation", "Early Ascension", "ASCEN", "Your pawns crown 1 row closer to home! (Stacks up to 2 rows.)", ModifierCategory.ROYALTY, UpgradeRarity.RELIC, 2, ModifierEffect(pawnPromotionRowShift = 1)),
        RogueModifier("roy_grave_monarch", "Graveyard Monarch", "GMON", "Start with 1 extra King and resurrect 1 fallen piece per match.", ModifierCategory.ROYALTY, UpgradeRarity.RELIC, 1, ModifierEffect(startKings = 1, reviveCount = 1)),
        RogueModifier("roy_regicide_grace", "Regicide Grace", "REGIC", "Slaying an enemy King immediately resurrects 1 fallen pawn!", ModifierCategory.ROYALTY, UpgradeRarity.EPIC, 1, ModifierEffect(kingCaptureRevive = true)),
        RogueModifier("roy_pale_sovereign", "Pale Sovereign", "PALE", "Demote 1 starting enemy King and grant your Kings +1 shield.", ModifierCategory.ROYALTY, UpgradeRarity.RARE, 2, ModifierEffect(enemyKingDemote = 1, kingShields = 1)),
        RogueModifier("roy_iron_guard", "Iron Guard", "IGURD", "Add 1 starting King and 2 back-rank shield wards.", ModifierCategory.ROYALTY, UpgradeRarity.COMMON, 2, ModifierEffect(startKings = 1, backrankShields = 2)),
        RogueModifier("roy_knight_vanguard", "Lancer Cohort", "LNCER", "Adds 1 Chess Knight outfitted with +1 shield and Thorn Mail.", ModifierCategory.ROYALTY, UpgradeRarity.EPIC, 2, ModifierEffect(extraKnights = 1, chessPieceShields = 1, chessPieceThorns = true)),
        RogueModifier("roy_rook_bastion", "Fortress Bastion", "FORT", "Adds 1 Chess Rook and fortifies your back rank with +2 shields.", ModifierCategory.ROYALTY, UpgradeRarity.EPIC, 2, ModifierEffect(extraRooks = 1, backrankShields = 2)),
        RogueModifier("roy_regent_command", "Regent's Command", "CMND", "Your Chess Knights & Rooks gain Thorn Mail and ALL pieces deal Ember Blast!", ModifierCategory.ROYALTY, UpgradeRarity.RELIC, 1, ModifierEffect(chessPieceThorns = true, grantEmberCapture = true, emberForAllPieces = true)),
        RogueModifier("roy_royal_levy", "Royal Levy", "LEVY", "Slaying an enemy King immediately crowns your furthest-forward pawn with all crown buffs!", ModifierCategory.ROYALTY, UpgradeRarity.RARE, 2, ModifierEffect(crownOnKingSlay = true)),
        RogueModifier("roy_sovereign_command", "Grand Conclave", "CONCL", "Late-game apex: +1 Knight, +1 Rook, +2 wards on Chess/Assassins, and +1 Crown Smite!", ModifierCategory.ROYALTY, UpgradeRarity.RELIC, 2, ModifierEffect(extraKnights = 1, extraRooks = 1, chessPieceShields = 2, burnEnemyOnCrown = 1)),

        // ============================================================
        // SHADOW — Mobility, Vaulting & Frostbite Control (15)
        // ============================================================
        RogueModifier("core_backstep", "Vanguard Stride", "VANG", "All pawns may step and capture backward before crowning.", ModifierCategory.SHADOW, UpgradeRarity.RARE, 1, ModifierEffect(grantBackstep = true)),
        RogueModifier("core_lancer", "Lancer Crown", "GLIDE", "Kings glide any distance along open diagonals to move and jump.", ModifierCategory.SHADOW, UpgradeRarity.EPIC, 1, ModifierEffect(grantFlyingKing = true)),
        RogueModifier("shdw_vault_step", "Acrobat's Vault", "VAULT", "Your pieces may leap over adjacent allies onto empty dark squares.", ModifierCategory.SHADOW, UpgradeRarity.RARE, 1, ModifierEffect(grantLeapFriendly = true)),
        RogueModifier("shdw_frost_touch", "Frostbite Touch", "FROST", "Captures freeze 1 adjacent enemy piece for 1 turn.", ModifierCategory.SHADOW, UpgradeRarity.EPIC, 1, ModifierEffect(freezeOnCapture = 1)),
        RogueModifier("shdw_flash_freeze", "Winter Ambush", "CHILL", "Start every battle with 1 frontline enemy frozen for 1 turn.", ModifierCategory.SHADOW, UpgradeRarity.COMMON, 2, ModifierEffect(freezeOnStart = 1)),
        RogueModifier("shdw_blizzard_veil", "Blizzard Veil", "BLIZZ", "Freeze 2 frontline enemies at start and enable Frost Ward!", ModifierCategory.SHADOW, UpgradeRarity.EPIC, 1, ModifierEffect(freezeOnStart = 2, freezeOnShieldBreak = true)),
        RogueModifier("shdw_veil_ash", "Veil of Ash", "VEIL", "Strip 1 enemy Thorn Mail piece and grant 1 frontline shield.", ModifierCategory.SHADOW, UpgradeRarity.COMMON, 3, ModifierEffect(enemyThornStrip = 1, extraShields = 1)),
        RogueModifier("shdw_coffin_flank", "Coffin Flank", "FLANK", "Strip 1 enemy shield and deploy 1 bonus forward pawn.", ModifierCategory.SHADOW, UpgradeRarity.RARE, 2, ModifierEffect(enemyShieldStrip = 1, extraPawns = 1)),
        RogueModifier("shdw_ebon_passage", "Ebon Passage", "EBON", "Strip 2 enemy Thorn Mail pieces before Turn 1.", ModifierCategory.SHADOW, UpgradeRarity.RARE, 2, ModifierEffect(enemyThornStrip = 2)),
        RogueModifier("shdw_phantom_cloak", "Phantom Cloak", "CLOAK", "Gain Backstep pawns and leap over allies in one fluid relic!", ModifierCategory.SHADOW, UpgradeRarity.EPIC, 1, ModifierEffect(grantBackstep = true, grantLeapFriendly = true)),
        RogueModifier("shdw_mist_step", "Mist Step", "MIST", "Vault over allies and strip 1 enemy starting shield.", ModifierCategory.SHADOW, UpgradeRarity.COMMON, 2, ModifierEffect(grantLeapFriendly = true, enemyShieldStrip = 1)),
        RogueModifier("shdw_glacial_chains", "Glacial Chains", "GCHIN", "Every capture freezes 1 adjacent enemy; multi-jumps fortify +1 shield.", ModifierCategory.SHADOW, UpgradeRarity.RELIC, 1, ModifierEffect(freezeOnCapture = 1, fortifyOnMultiJump = 1)),
        RogueModifier("shdw_dispel_sigil", "Dispel Sigil", "DISPL", "Cracking an enemy King's shield demotes it back to a pawn!", ModifierCategory.SHADOW, UpgradeRarity.RARE, 1, ModifierEffect(demoteOnShieldBreak = true)),
        RogueModifier("shdw_night_stalker", "Night Stalker", "STALK", "Demote 1 enemy King and strip 1 enemy Thorn Mail piece.", ModifierCategory.SHADOW, UpgradeRarity.EPIC, 1, ModifierEffect(enemyKingDemote = 1, enemyThornStrip = 1)),
        RogueModifier("shdw_ghost_return", "Ghostly Return", "GHOST", "Resurrect 1 fallen piece and gain +1 free Altar reroll.", ModifierCategory.SHADOW, UpgradeRarity.EPIC, 2, ModifierEffect(reviveCount = 1, draftRerolls = 1)),
        RogueModifier("shdw_shadow_step", "Shadow Ambush", "AMBS", "Freeze 1 enemy King (or frontline foe) for 2 turns at battle start.", ModifierCategory.SHADOW, UpgradeRarity.EPIC, 2, ModifierEffect(freezeOnStart = 1, freezeKingFirst = true)),
        RogueModifier("shdw_rime_shatter", "Rime Shatter", "RIME", "Capturing a frozen enemy triggers a smite bolt against another foe!", ModifierCategory.SHADOW, UpgradeRarity.RELIC, 1, ModifierEffect(smiteOnFrozenCapture = true)),
        RogueModifier("shdw_silent_blade", "Silent Blade", "SILNT", "Demote 1 enemy King, freeze 1 frontline foe, and strip 1 Thorn Mail.", ModifierCategory.SHADOW, UpgradeRarity.RARE, 2, ModifierEffect(enemyKingDemote = 1, freezeOnStart = 1, enemyThornStrip = 1)),
        RogueModifier("shdw_wraith_stride", "Wraith Stride", "WRTHS", "Gain Backstep pawns, Ally Vault, and freeze 1 adjacent foe on every capture.", ModifierCategory.SHADOW, UpgradeRarity.EPIC, 1, ModifierEffect(grantBackstep = true, grantLeapFriendly = true, freezeOnCapture = 1)),
        RogueModifier("shdw_backline_assassin", "Nightblade Assassin", "ASSN", "Deploys 1 Shadow Assassin behind enemy lines (row 0–1 light square) with +1 ward. Moves 1 step any direction; vanishes in a puff of smoke after taking a piece!", ModifierCategory.SHADOW, UpgradeRarity.RELIC, 2, ModifierEffect(backlineAssassins = 1)),

        // ============================================================
        // ARCANA — Altar Mastery, Fate & Summoning (15)
        // ============================================================
        RogueModifier("arc_colossus_board", "Grand Board", "SIZE+", "Expand the board by +1 column & row per stack (up to 13×13). Each stack grants +25% Score & Coins!", ModifierCategory.ARCANA, UpgradeRarity.RARE, 5, ModifierEffect(extraBoardColumns = 1, rewardBonusPct = 25)),
        RogueModifier("arc_ravens_path", "Ravens' Path", "RAVEN", "Gain +2 free Rerolls in every future Altar draft.", ModifierCategory.ARCANA, UpgradeRarity.COMMON, 2, ModifierEffect(draftRerolls = 2)),
        RogueModifier("arc_question_card", "Expanded Altar", "ALTAR", "Reveal +1 extra modifier choice in every future Altar draft!", ModifierCategory.ARCANA, UpgradeRarity.RARE, 2, ModifierEffect(altarExtraChoices = 1)),
        RogueModifier("arc_merchant_seal", "Merchant's Seal", "MSEAL", "Paid Altar refreshes cost 15 fewer Sovereigns (min 5).", ModifierCategory.ARCANA, UpgradeRarity.COMMON, 3, ModifierEffect(rerollCostDiscount = 15)),
        RogueModifier("arc_chalice_fate", "Chalice of Fate", "CHAL", "Stalemate draws count as victories, plus +2 frontline shields.", ModifierCategory.ARCANA, UpgradeRarity.RARE, 1, ModifierEffect(drawCountsAsWin = true, extraShields = 2)),
        RogueModifier("arc_necromancy", "Rite of Bones", "NECRO", "Every 3rd capture raises a fresh pawn on your back rank!", ModifierCategory.ARCANA, UpgradeRarity.EPIC, 1, ModifierEffect(spawnPawnOnCaptureEvery = 3)),
        RogueModifier("arc_dark_legion", "Endless Legion", "LEGIO", "Every 2nd capture raises a fresh pawn on your back rank!", ModifierCategory.ARCANA, UpgradeRarity.RELIC, 1, ModifierEffect(spawnPawnOnCaptureEvery = 2)),
        RogueModifier("arc_vesper_pact", "Vesper Pact", "VESPR", "Stalemate draws count as wins and give +1 free Altar reroll.", ModifierCategory.ARCANA, UpgradeRarity.COMMON, 1, ModifierEffect(drawCountsAsWin = true, draftRerolls = 1)),
        RogueModifier("arc_mirror_ward", "Shattered Ward", "SWARD", "Cracking an enemy shield both blasts an adjacent foe and dispels Kings!", ModifierCategory.ARCANA, UpgradeRarity.EPIC, 1, ModifierEffect(emberOnShieldBreak = true, demoteOnShieldBreak = true)),
        RogueModifier("arc_lightning_spire", "Lightning Spire", "SPIRE", "Chain jumps smite 1 foe and opening turns fire 1 smite bolt.", ModifierCategory.ARCANA, UpgradeRarity.EPIC, 1, ModifierEffect(chainSmiteCount = 1, smiteOnStart = 1)),
        RogueModifier("arc_astral_dice", "Astral Dice", "DICE", "Gain +1 free Altar reroll and +1 extra choice every future draft.", ModifierCategory.ARCANA, UpgradeRarity.EPIC, 1, ModifierEffect(draftRerolls = 1, altarExtraChoices = 1)),
        RogueModifier("arc_martyr_banner", "Martyr's Banner", "BANNR", "Fallen allies detonate on death and 1 resurrects each battle.", ModifierCategory.ARCANA, UpgradeRarity.EPIC, 1, ModifierEffect(martyrExplode = true, reviveCount = 1)),
        RogueModifier("arc_crown_forge", "Crown Forge", "FORGE", "Crowning grants +1 shield, Thorn Mail, and spawns 1 pawn.", ModifierCategory.ARCANA, UpgradeRarity.RELIC, 1, ModifierEffect(shieldOnCrown = 1, thornOnCrown = true, spawnPawnOnCrown = 1)),
        RogueModifier("arc_reaper_scythe", "Reaper's Scythe", "SCYTH", "Slaying an enemy King revives 1 pawn and strips 1 enemy ward.", ModifierCategory.ARCANA, UpgradeRarity.RARE, 1, ModifierEffect(kingCaptureRevive = true, enemyShieldStrip = 1)),
        RogueModifier("arc_vigilant_eye", "Vigilant Eye", "VIGIL", "Freeze 1 foe on start, strip 1 enemy ward, and +1 back ward.", ModifierCategory.ARCANA, UpgradeRarity.COMMON, 2, ModifierEffect(freezeOnStart = 1, enemyShieldStrip = 1, backrankShields = 1)),
        RogueModifier("arc_twin_sigil", "Twin Sigil", "TWINS", "Reveal +1 extra Altar choice, +2 free rerolls, and -20¢ refresh cost.", ModifierCategory.ARCANA, UpgradeRarity.RELIC, 1, ModifierEffect(altarExtraChoices = 1, draftRerolls = 2, rerollCostDiscount = 20)),
        RogueModifier("arc_blood_tithe", "Phoenix Tithe", "PHNX", "Every 4th capture raises a back-rank pawn AND grants your captor +1 ward.", ModifierCategory.ARCANA, UpgradeRarity.RELIC, 1, ModifierEffect(spawnPawnOnCaptureEvery = 4, shieldOnCaptureEvery = 4)),
        RogueModifier("arc_chronos_bell", "Chronos Bell", "CHRN", "Multi-jump continuations freeze 1 adjacent enemy and unleash a Chain Smite.", ModifierCategory.ARCANA, UpgradeRarity.EPIC, 2, ModifierEffect(freezeOnMultiJump = 1, chainSmiteCount = 1)),
        RogueModifier("arc_ascendant_seal", "Ascendant Seal", "ASCND", "Apex relic: +1 King, +1 ward, and +10% Score & Coins!", ModifierCategory.ARCANA, UpgradeRarity.RELIC, 3, ModifierEffect(startKings = 1, extraShields = 1, rewardBonusPct = 10)),
        RogueModifier("arc_apex_conduit", "Apex Conduit", "CNDT", "Multi-jumps chain smite 1 foe, crowning blasts 1 foe, every 2nd capture raises a pawn, and +10% rewards!", ModifierCategory.ARCANA, UpgradeRarity.RELIC, 1, ModifierEffect(chainSmiteCount = 1, burnEnemyOnCrown = 1, spawnPawnOnCaptureEvery = 2, rewardBonusPct = 10)),

        // ============================================================
        // CURSE — High-Risk Pacts (+25% Score & Coin Multiplier each!) (16)
        // ============================================================
        RogueModifier("curse_shattered_mirrors", "Shattered Mirrors", "MIRR", "Curse (+25% mult): Sacrifice 1 pawn, gain 2 starting Kings!", ModifierCategory.CURSE, UpgradeRarity.RELIC, 1, ModifierEffect(playerPawnSacrifice = 1, startKings = 2)),
        RogueModifier("curse_toll_bell", "Toll the Bell", "BELL", "Curse (+25% mult): Foe gains 1 ward, ALL your pieces deal Ember Blast!", ModifierCategory.CURSE, UpgradeRarity.RELIC, 1, ModifierEffect(enemyExtraShield = 1, grantEmberCapture = true, emberForAllPieces = true)),
        RogueModifier("curse_weeping_gargoyle", "Weeping Gargoyle", "WEEP", "Curse (+25% mult): Sacrifice 1 pawn, gain 4 shield charges.", ModifierCategory.CURSE, UpgradeRarity.EPIC, 2, ModifierEffect(playerPawnSacrifice = 1, extraShields = 4)),
        RogueModifier("curse_ash_to_ash", "Ash to Ash", "ASH", "Curse (+25% mult): Sacrifice 1 pawn, banish 2 enemy pawns!", ModifierCategory.CURSE, UpgradeRarity.RELIC, 1, ModifierEffect(playerPawnSacrifice = 1, enemyPawnRemove = 2)),
        RogueModifier("curse_dread_silence", "Dread Silence", "SILNC", "Curse (+25% mult): Sacrifice 1 pawn, unlock Flying Kings + Backstep!", ModifierCategory.CURSE, UpgradeRarity.RELIC, 1, ModifierEffect(playerPawnSacrifice = 1, grantFlyingKing = true, grantBackstep = true)),
        RogueModifier("curse_black_candle", "Black Candle", "CNDL", "Curse (+25% mult): Foe gains 1 ward, resurrect 1 fallen piece & +2 wards!", ModifierCategory.CURSE, UpgradeRarity.EPIC, 1, ModifierEffect(enemyExtraShield = 1, reviveCount = 1, extraShields = 2)),
        RogueModifier("curse_broken_vow", "Broken Vow", "BVOW", "Curse (+25% mult): Foe gains 1 King, gain +2 Kings & Ember Capture!", ModifierCategory.CURSE, UpgradeRarity.RELIC, 1, ModifierEffect(enemyExtraKing = 1, startKings = 2, grantEmberCapture = true)),
        RogueModifier("curse_blood_chalice", "Blood Chalice", "BCHAL", "Curse (+25% mult): Foe gains 1 extra pawn, your captures pierce ALL wards!", ModifierCategory.CURSE, UpgradeRarity.RELIC, 1, ModifierEffect(enemyExtraPawn = 1, pierceShield = true)),
        RogueModifier("curse_forbidden_tome", "Forbidden Tome", "TOME", "Curse (+25% mult): Sacrifice 1 pawn, +2 Altar rerolls & +1 choice!", ModifierCategory.CURSE, UpgradeRarity.RARE, 1, ModifierEffect(playerPawnSacrifice = 1, draftRerolls = 2, altarExtraChoices = 1)),
        RogueModifier("curse_iron_maiden", "Iron Maiden", "MAIDN", "Curse (+25% mult): Foe gains 1 Thorn Mail, you gain 3 Thorn Mail & Martyr!", ModifierCategory.CURSE, UpgradeRarity.RARE, 2, ModifierEffect(enemyExtraThorn = 1, thornTargets = 3, martyrExplode = true)),
        RogueModifier("curse_pale_waltz", "Pale Waltz", "WALTZ", "Curse (+25% mult): Foe pawns gain Backstep; your pieces Vault + Backstep!", ModifierCategory.CURSE, UpgradeRarity.RARE, 1, ModifierEffect(enemyBackstepCurse = true, grantLeapFriendly = true, grantBackstep = true)),
        RogueModifier("curse_eclipse_wings", "Eclipse Wings", "ECLPS", "Curse (+25% mult): Foe Kings glide; yours glide + freeze on capture!", ModifierCategory.CURSE, UpgradeRarity.EPIC, 1, ModifierEffect(enemyFlyingCurse = true, grantFlyingKing = true, freezeOnCapture = 1)),
        RogueModifier("curse_ashen_oath", "Ashen Oath", "AOATH", "Curse (+25% mult): Foe Kings deal Pyre; fire 2 opening smites!", ModifierCategory.CURSE, UpgradeRarity.EPIC, 1, ModifierEffect(enemyEmberCurse = true, smiteOnStart = 2)),
        RogueModifier("curse_crimson_debt", "Crimson Debt", "CDEBT", "Curse (+25% mult): Foe gains 2 wards, steal shields & chain smite!", ModifierCategory.CURSE, UpgradeRarity.EPIC, 2, ModifierEffect(enemyExtraShield = 2, vampireStealShield = true, chainSmiteCount = 1)),
        RogueModifier("curse_throne_of_thorns", "Throne of Thorns", "TTHRN", "Curse (+25% mult): Foe gains 1 King & 1 Thorn; early crown + spawn!", ModifierCategory.CURSE, UpgradeRarity.RELIC, 1, ModifierEffect(enemyExtraKing = 1, enemyExtraThorn = 1, pawnPromotionRowShift = 1, spawnPawnOnCrown = 1)),
        RogueModifier("curse_grim_gambit", "Grim Gambit", "GAMBT", "Curse (+25% mult): Foe gains 1 extra pawn & 1 ward (pure multiplier pact!).", ModifierCategory.CURSE, UpgradeRarity.COMMON, 5, ModifierEffect(enemyExtraPawn = 1, enemyExtraShield = 1)),
        RogueModifier("curse_obsidian_crown", "Obsidian Crown", "OCRN", "Curse (+25% mult): Foe gains 1 Knight & 1 ward; gain 1 Knight & +2 Kings!", ModifierCategory.CURSE, UpgradeRarity.RELIC, 2, ModifierEffect(enemyExtraKnight = 1, enemyExtraShield = 1, extraKnights = 1, startKings = 2)),
        RogueModifier("curse_citadel_siege", "Citadel Siege", "CSGE", "Curse (+25% mult): Foe gains 1 Rook & 1 King; gain 1 Rook & Pierce Ward!", ModifierCategory.CURSE, UpgradeRarity.RELIC, 2, ModifierEffect(enemyExtraRook = 1, enemyExtraKing = 1, extraRooks = 1, pierceShield = true)),
        RogueModifier("curse_frost_reckoning", "Frost Reckoning", "FRECK", "Curse (+25% mult): 1 own pawn starts frozen; freeze 2 foes & fire 1 smite!", ModifierCategory.CURSE, UpgradeRarity.EPIC, 2, ModifierEffect(playerStartFrozen = 1, freezeOnStart = 2, smiteOnStart = 1)),
        RogueModifier("curse_abyssal_pact", "Abyssal Pact", "ABYSS", "Curse (+25% mult): Foe gains +1 Pawn, +1 King, +2 Wards; All-Piece Pyre, Pierce & +1 Revive!", ModifierCategory.CURSE, UpgradeRarity.RELIC, 5, ModifierEffect(enemyExtraPawn = 1, enemyExtraKing = 1, enemyExtraShield = 2, grantEmberCapture = true, emberForAllPieces = true, pierceShield = true, reviveCount = 1)),
        RogueModifier("curse_assassin_pact", "Dagger Pact", "DPACT", "Curse (+25% mult): Foe gains +1 Knight & +1 Ward; deploy 1 single-strike Backline Assassin with Pierce Ward & All-Piece Pyre (vanishes in smoke after capture)!", ModifierCategory.CURSE, UpgradeRarity.RELIC, 2, ModifierEffect(enemyExtraKnight = 1, enemyExtraShield = 1, backlineAssassins = 1, pierceShield = true, grantEmberCapture = true, emberForAllPieces = true)),
    )

    /**
     * Enemy-NPC-exclusive modifiers that ONLY appear on Boss and post-50 Ascended Elite rolls.
     * Never offered in the player's Altar draft pool.
     */
    val enemyOnlyModifiers: List<RogueModifier> = listOf(
        RogueModifier("boss_dread_bulwark", "Dread Bulwark", "BULWK", "NPC Boss: +3 wards & shields every front-row foe.", ModifierCategory.AEGIS, UpgradeRarity.EPIC, 2, ModifierEffect(extraShields = 3, shieldFrontRow = true)),
        RogueModifier("boss_blood_phalanx", "Blood Phalanx", "PHLNX", "NPC Boss: +2 extra pawns & armored back rank.", ModifierCategory.AEGIS, UpgradeRarity.EPIC, 2, ModifierEffect(extraPawns = 2, backrankShields = 1)),
        RogueModifier("boss_obsidian_vanguard", "Obsidian Vanguard", "VNGD", "NPC Boss: +1 Rook, +1 Knight & shielded chess pieces.", ModifierCategory.ROYALTY, UpgradeRarity.RELIC, 2, ModifierEffect(extraRooks = 1, extraKnights = 1, chessPieceShields = 1)),
        RogueModifier("boss_iron_inquisition", "Iron Inquisition", "INQS", "NPC Boss: +2 Kings, +2 king wards & Thorn Mail chess pieces.", ModifierCategory.ROYALTY, UpgradeRarity.RELIC, 2, ModifierEffect(startKings = 2, kingShields = 2, chessPieceThorns = true)),
        RogueModifier("boss_glacial_tyrant", "Glacial Tyrant", "GTYR", "NPC Boss: +1 King & Frost Touch on King captures.", ModifierCategory.ARCANA, UpgradeRarity.EPIC, 2, ModifierEffect(startKings = 1, freezeOnCapture = 1)),
        RogueModifier("boss_pyre_monarch", "Pyre Monarch", "PMON", "NPC Boss: All enemy pieces unleash Ember splash blasts!", ModifierCategory.BLADE, UpgradeRarity.RELIC, 2, ModifierEffect(grantEmberCapture = true, emberForAllPieces = true)),
        RogueModifier("boss_bramble_choir", "Bramble Choir", "BCHOR", "NPC Boss: +3 Thorn Mail targets & +2 back-rank Thorns.", ModifierCategory.AEGIS, UpgradeRarity.RARE, 3, ModifierEffect(thornTargets = 3, backRankThorns = 2)),
        RogueModifier("boss_sovereign_legion", "Sovereign Legion", "SLGN", "NPC Boss: Foes vault allies, backstep & gain +1 pawn.", ModifierCategory.SHADOW, UpgradeRarity.RELIC, 2, ModifierEffect(grantLeapFriendly = true, grantBackstep = true, extraPawns = 1)),
        RogueModifier("boss_eclipse_wardens", "Eclipse Wardens", "EWARD", "NPC Boss: Flying Kings, +2 Kings & +2 king wards.", ModifierCategory.SHADOW, UpgradeRarity.RELIC, 2, ModifierEffect(grantFlyingKing = true, startKings = 2, kingShields = 2)),
        RogueModifier("boss_crimson_tithe", "Crimson Tithe", "CTITH", "NPC Boss: Enemy attacker regenerates +1 ward every 2 captures.", ModifierCategory.AEGIS, UpgradeRarity.EPIC, 2, ModifierEffect(bossWardOnCaptureEvery = 2)),
        RogueModifier("boss_soul_reaper", "Soul Reaper", "SREAP", "NPC Boss: Chills 1 of your starting pawns on floor entry.", ModifierCategory.ARCANA, UpgradeRarity.RELIC, 2, ModifierEffect(bossFreezeOnPlayerStart = 1)),
        RogueModifier("boss_abyssal_levy", "Abyssal Levy", "ALEVY", "NPC Boss: Summons a fresh enemy pawn every 3 captures.", ModifierCategory.ROYALTY, UpgradeRarity.EPIC, 2, ModifierEffect(bossSpawnPawnOnCaptureEvery = 3)),
    )

    private val byId: Map<String, RogueModifier> = (all + enemyOnlyModifiers).associateBy { it.id }

    private val enemyOnlyIds: Set<String> = enemyOnlyModifiers.map { it.id }.toSet()

    fun getById(id: String): RogueModifier? = byId[id]

    fun isEnemyOnly(id: String): Boolean = id in enemyOnlyIds

    fun count(): Int = all.size

    fun enemyOnlyCount(): Int = enemyOnlyModifiers.size

    fun countCurseStacks(activeModifiers: Map<String, Int>): Int =
        activeModifiers.entries.sumOf { (id, stacks) ->
            if (stacks > 0 && byId[id]?.category == ModifierCategory.CURSE) stacks else 0
        }

    fun curseMultiplier(activeModifiers: Map<String, Int>): Double =
        1.0 + countCurseStacks(activeModifiers) * CURSE_MULTIPLIER_PER_STACK

    fun boardSizeFor(activeModifiers: Map<String, Int>): Int =
        (CheckersEngine.BOARD_SIZE + AggregatedModifiers.from(activeModifiers).extraBoardColumns)
            .coerceIn(CheckersEngine.BOARD_SIZE, CheckersEngine.MAX_BOARD_SIZE)

    fun totalRewardMultiplier(activeModifiers: Map<String, Int>, floor: Int = 1): Double {
        val curseBonus = countCurseStacks(activeModifiers) * CURSE_MULTIPLIER_PER_STACK
        val boardBonus = AggregatedModifiers.from(activeModifiers).rewardBonusPct / 100.0
        val ascensionBonus = RoguelikeScaling.ascensionRewardBonusPct(floor) / 100.0
        val synergyBonus = if (countCurseStacks(activeModifiers) >= 3) {
            ModifierSynergies.CURSED_ASCENDANCY_BONUS_PCT / 100.0
        } else {
            0.0
        }
        return 1.0 + curseBonus + boardBonus + ascensionBonus + synergyBonus
    }

    /**
     * Number of modifiers rolled by the Boss (or post-50 Ascended Elite) NPC on a floor.
     */
    fun bossModifierCountFor(floor: Int): Int =
        RoguelikeScaling.forFloor(floor).enemyAffixCount

    /**
     * Filters modifiers whose effects cleanly translate to an opposing Boss or Ascended army,
     * plus all dedicated enemy-NPC-only boss affixes (never offered in player drafts).
     */
    private val bossEligible: List<RogueModifier> by lazy {
        val shared = all.filter { mod ->
            val e = mod.effect
            mod.category != ModifierCategory.CURSE &&
                mod.category != ModifierCategory.ARCANA &&
                (
                    e.extraShields > 0 ||
                        e.shieldFrontRow ||
                        e.backrankShields > 0 ||
                        e.kingShields > 0 ||
                        e.startKings > 0 ||
                        e.startBackRankKings > 0 ||
                        e.extraPawns > 0 ||
                        e.extraKnights > 0 ||
                        e.extraRooks > 0 ||
                        e.thornTargets > 0 ||
                        e.backRankThorns > 0 ||
                        e.grantBackstep ||
                        e.grantFlyingKing ||
                        e.grantLeapFriendly ||
                        e.grantEmberCapture ||
                        e.emberForAllPieces ||
                        e.chessPieceShields > 0 ||
                        e.chessPieceThorns ||
                        e.freezeOnCapture > 0
                    )
        }
        shared + enemyOnlyModifiers
    }

    /**
     * Rolls a set of NPC modifiers for a Boss floor OR post-50 Ascended floor fight.
     * Supports stacking modifier ranks on deep Ascension III / Paragon floors!
     */
    fun rollBossModifiers(floor: Int): Map<String, Int> {
        val diff = RoguelikeScaling.forFloor(floor)
        val totalSlots = diff.enemyAffixCount
        if (totalSlots <= 0 || bossEligible.isEmpty()) return emptyMap()
        val maxStack = diff.maxAffixStack
        val rolled = linkedMapOf<String, Int>()
        repeat(totalSlots) {
            val candidates = bossEligible.filter { mod ->
                val cur = rolled[mod.id] ?: 0
                val isStackable = mod.maxStacks > 1 || mod.effect.extraShields > 0 || mod.effect.thornTargets > 0 || mod.effect.startKings > 0 || mod.effect.extraPawns > 0 || mod.effect.extraKnights > 0 || mod.effect.extraRooks > 0 || mod.effect.freezeOnCapture > 0 || mod.effect.bossFreezeOnPlayerStart > 0
                cur == 0 || (isStackable && cur < maxStack)
            }
            if (candidates.isEmpty()) return@repeat
            val weighted = candidates.map { mod ->
                val tierBoost = when (mod.rarity) {
                    UpgradeRarity.COMMON -> 0
                    UpgradeRarity.RARE -> (floor / 5) * 3
                    UpgradeRarity.EPIC -> (floor / 5) * 4
                    UpgradeRarity.RELIC -> if (floor >= 10) (floor / 5) * 3 else 2
                }
                val bossExclusiveBoost = if (mod.id in enemyOnlyIds) 14 else 0
                val alreadyPickedPenalty = if ((rolled[mod.id] ?: 0) > 0) 0.55 else 1.0
                mod to ((mod.rarity.weight + tierBoost + bossExclusiveBoost) * alreadyPickedPenalty).toInt().coerceAtLeast(1)
            }
            val totalWeight = weighted.sumOf { it.second }.coerceAtLeast(1)
            var pick = (0 until totalWeight).random()
            var chosen = weighted.first().first
            for ((m, w) in weighted) {
                pick -= w
                if (pick < 0) {
                    chosen = m
                    break
                }
            }
            rolled[chosen.id] = (rolled[chosen.id] ?: 0) + 1
        }
        return rolled
    }

    /**
     * Drafts are granted every 2nd cleared floor plus every Boss floor (5, 10, 15, ...).
     * Milestone floors (10, 20, 30, ...) grant the draft only after clearing Wave 2.
     */
    fun shouldOfferDraft(floor: Int): Boolean =
        floor > 0 && (floor % 2 == 0 || CheckersEngine.isBossFloor(floor))

    fun nextDraftFloorAfter(floor: Int): Int {
        var candidate = (floor + 1).coerceAtLeast(1)
        while (!shouldOfferDraft(candidate)) {
            candidate++
        }
        return candidate
    }

    fun draftChoices(
        activeModifiers: Map<String, Int>,
        floor: Int,
        count: Int = 3,
        excludeIds: Set<String> = emptySet(),
        isBossDraftBoosted: Boolean = false,
    ): List<RogueModifier> {
        val unmaxed = all.filter { mod ->
            (activeModifiers[mod.id] ?: 0) < mod.maxStacks
        }
        // When every modifier is maxed (very deep post-50 runs), never offer dead 1-stack booleans!
        val eligible = unmaxed.ifEmpty {
            all.filter { mod ->
                mod.maxStacks > 1 ||
                    mod.effect.extraShields > 0 ||
                    mod.effect.reviveCount > 0 ||
                    mod.effect.rewardBonusPct > 0 ||
                    mod.category == ModifierCategory.CURSE
            }.ifEmpty { all }
        }

        // Prefer fresh choices when rerolling if enough eligible modifiers exist.
        val preferredPool = eligible.filterNot { it.id in excludeIds }
        val pool = (if (preferredPool.size >= count) preferredPool else eligible).toMutableList()
        val result = mutableListOf<RogueModifier>()

        repeat(count) {
            if (pool.isEmpty()) return@repeat
            val weighted = pool.map { mod ->
                val floorBoost = if (isBossDraftBoosted) {
                    when (mod.rarity) {
                        UpgradeRarity.COMMON -> 0
                        UpgradeRarity.RARE -> floor * 3
                        UpgradeRarity.EPIC -> (floor * 4 + 14).coerceAtLeast(14)
                        UpgradeRarity.RELIC -> (floor * 3 + 10).coerceAtLeast(10)
                    }
                } else {
                    when (mod.rarity) {
                        UpgradeRarity.COMMON -> 0
                        UpgradeRarity.RARE -> ((floor * 3) / 2).coerceAtLeast(1)
                        UpgradeRarity.EPIC -> (floor * 2).coerceAtLeast(1)
                        UpgradeRarity.RELIC -> if (floor >= 4) floor else 1
                    }
                }
                val cursePost40Boost = if (floor >= 40 && mod.category == ModifierCategory.CURSE) 16 else 0
                val apexPost50Boost = if (floor >= 50 && mod.maxStacks >= 3) 12 else 0
                mod to (mod.rarity.weight + floorBoost + cursePost40Boost + apexPost50Boost)
            }
            val totalWeight = weighted.sumOf { it.second }.coerceAtLeast(1)
            var pick = (0 until totalWeight).random()
            var chosen = weighted.first().first
            for ((m, w) in weighted) {
                pick -= w
                if (pick < 0) {
                    chosen = m
                    break
                }
            }
            result += chosen
            pool.remove(chosen)
        }
        return result
    }
}
