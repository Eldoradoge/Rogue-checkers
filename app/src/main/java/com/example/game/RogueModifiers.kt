package com.example.game

/**
 * Complete Grimoire of 112 Roguelike Modifiers (8 core relics + 104 Gothic expansion modifiers)
 * across 6 categories: Blade, Aegis, Royalty, Shadow, Greed, and Curse.
 */
object RogueModifierCatalog {

    val all: List<RogueModifier> = listOf(
        // ============================================================
        // CORE FOUNDATIONS (8)
        // ============================================================
        RogueModifier("core_aegis", "Aegis Plating", "AEGIS", "Grant 1 shield charge to 3 frontline pieces. Blocks the first capture attempt.", ModifierCategory.AEGIS, UpgradeRarity.COMMON, 4, ModifierEffect(extraShields = 3)),
        RogueModifier("core_backstep", "Vanguard Stride", "VANG", "All pawns may step and capture backward before crowning.", ModifierCategory.SHADOW, UpgradeRarity.RARE, 1, ModifierEffect(grantBackstep = true)),
        RogueModifier("core_crown", "Royal Decree", "KING", "Crown 1 additional frontline piece as a King at match start.", ModifierCategory.ROYALTY, UpgradeRarity.RARE, 4, ModifierEffect(startKings = 1)),
        RogueModifier("core_lancer", "Lancer Crown", "GLIDE", "Kings glide any distance along open diagonals to move and jump.", ModifierCategory.SHADOW, UpgradeRarity.EPIC, 1, ModifierEffect(grantFlyingKing = true)),
        RogueModifier("core_ember", "Ember Capture", "PYRE", "Whenever your Kings capture, blast 1 adjacent enemy piece.", ModifierCategory.BLADE, UpgradeRarity.EPIC, 1, ModifierEffect(grantEmberCapture = true)),
        RogueModifier("core_thorn", "Thorn Mail", "THORN", "Equip 3 frontline pieces with thorns that strike their captor.", ModifierCategory.AEGIS, UpgradeRarity.RARE, 4, ModifierEffect(thornTargets = 3)),
        RogueModifier("core_reinforce", "Reinforcements", "+PAWN", "Deploy 1 bonus pawn on an open forward square each battle.", ModifierCategory.ROYALTY, UpgradeRarity.COMMON, 3, ModifierEffect(extraPawns = 1)),
        RogueModifier("core_midas", "Golden Bounty", "GOLD", "+250 capture score and +20% Sovereigns earned.", ModifierCategory.GREED, UpgradeRarity.COMMON, 4, ModifierEffect(captureScoreFlat = 250, coinBonusPct = 20)),

        // ============================================================
        // BLADE — Offense & Captures (18 new)
        // ============================================================
        RogueModifier("blade_guillotine", "Guillotine", "GUILL", "+450 bonus score when capturing an enemy King.", ModifierCategory.BLADE, UpgradeRarity.RARE, 3, ModifierEffect(kingCaptureBonus = 450)),
        RogueModifier("blade_crimson_harvest", "Crimson Harvest", "HARV", "Every capture grants +160 flat score and +10% capture multiplier.", ModifierCategory.BLADE, UpgradeRarity.COMMON, 4, ModifierEffect(captureScoreFlat = 160, captureScorePct = 10)),
        RogueModifier("blade_blood_tithe", "Blood Tithe", "TITHE", "+22% score on every capture and +20 flat win Sovereigns.", ModifierCategory.BLADE, UpgradeRarity.RARE, 3, ModifierEffect(captureScorePct = 22, winCoinFlat = 20)),
        RogueModifier("blade_exec_edge", "Executioner's Edge", "EXEC", "King captures unleash +1 extra Ember blast target.", ModifierCategory.BLADE, UpgradeRarity.EPIC, 2, ModifierEffect(grantEmberCapture = true, emberRange = 1)),
        RogueModifier("blade_twin_fang", "Twin Fang", "FANG", "Multi-jump chain captures grant +350 extra score per jump.", ModifierCategory.BLADE, UpgradeRarity.RARE, 3, ModifierEffect(multiJumpBonus = 350)),
        RogueModifier("blade_reaper_toll", "Reaper's Toll", "REAP", "Banish 1 enemy frontline pawn at the start of every battle.", ModifierCategory.BLADE, UpgradeRarity.RELIC, 2, ModifierEffect(enemyPawnRemove = 1)),
        RogueModifier("blade_bone_crusher", "Bone Crusher", "CRUSH", "Cracking an enemy shield awards +180 score and breaks 1 enemy shield at start.", ModifierCategory.BLADE, UpgradeRarity.COMMON, 3, ModifierEffect(shieldBreakScore = 180, enemyShieldStrip = 1)),
        RogueModifier("blade_sanguine_surge", "Sanguine Surge", "SURGE", "All pawns gain Ember Blast on capture, not only Kings!", ModifierCategory.BLADE, UpgradeRarity.RELIC, 1, ModifierEffect(grantEmberCapture = true, emberForAllPieces = true)),
        RogueModifier("blade_chain_cleave", "Chain Cleave", "CLEAV", "Multi-jump captures award +500 bonus score and restore 1 shield every 3 captures.", ModifierCategory.BLADE, UpgradeRarity.EPIC, 2, ModifierEffect(multiJumpBonus = 500, shieldOnCaptureEvery = 3)),
        RogueModifier("blade_butcher_hook", "Butcher's Hook", "HOOK", "+120 capture score and strip 1 enemy Thorn Mail piece at match start.", ModifierCategory.BLADE, UpgradeRarity.COMMON, 3, ModifierEffect(captureScoreFlat = 120, enemyThornStrip = 1)),
        RogueModifier("blade_lacerate", "Lacerate", "LACER", "Equip 2 frontline pieces with Thorn Mail and gain +100 capture score.", ModifierCategory.BLADE, UpgradeRarity.COMMON, 3, ModifierEffect(thornTargets = 2, captureScoreFlat = 100)),
        RogueModifier("blade_vampiric_lash", "Vampiric Lash", "VAMP", "Every 2nd capture grants +1 shield charge to your capturing piece.", ModifierCategory.BLADE, UpgradeRarity.EPIC, 1, ModifierEffect(shieldOnCaptureEvery = 2)),
        RogueModifier("blade_decapitate", "Decapitate", "DECAP", "Demote 1 starting enemy King back into a pawn and +200 King capture score.", ModifierCategory.BLADE, UpgradeRarity.EPIC, 2, ModifierEffect(enemyKingDemote = 1, kingCaptureBonus = 200)),
        RogueModifier("blade_blight_strike", "Blight Strike", "BLIGT", "Strip 2 enemy starting shields before Turn 1.", ModifierCategory.BLADE, UpgradeRarity.RARE, 3, ModifierEffect(enemyShieldStrip = 2)),
        RogueModifier("blade_dread_reckoning", "Dread Reckoning", "RECKN", "+35% capture score multiplier across all pieces.", ModifierCategory.BLADE, UpgradeRarity.EPIC, 3, ModifierEffect(captureScorePct = 35)),
        RogueModifier("blade_nightfall", "Nightfall Strike", "NFALL", "+180 capture score and +150 shield-break score.", ModifierCategory.BLADE, UpgradeRarity.COMMON, 3, ModifierEffect(captureScoreFlat = 180, shieldBreakScore = 150)),
        RogueModifier("blade_frenzy_leap", "Frenzy Leap", "FRENZ", "+260 multi-jump bonus and +12% capture score.", ModifierCategory.BLADE, UpgradeRarity.COMMON, 3, ModifierEffect(multiJumpBonus = 260, captureScorePct = 12)),
        RogueModifier("blade_ashen_ruin", "Ashen Ruin", "RUIN", "Ember Capture strikes up to +1 additional nearby enemy and +150 capture score.", ModifierCategory.BLADE, UpgradeRarity.EPIC, 2, ModifierEffect(grantEmberCapture = true, emberRange = 1, captureScoreFlat = 150)),

        // ============================================================
        // AEGIS — Defense & Survival (18 new)
        // ============================================================
        RogueModifier("aegis_sanctified", "Sanctified Plate", "SANCT", "All 4 frontline pieces start with a protective shield.", ModifierCategory.AEGIS, UpgradeRarity.RARE, 1, ModifierEffect(shieldFrontRow = true)),
        RogueModifier("aegis_iron_bastion", "Iron Bastion", "BASTN", "Grant 1 shield charge to 2 back-rank guardians.", ModifierCategory.AEGIS, UpgradeRarity.COMMON, 3, ModifierEffect(backrankShields = 2)),
        RogueModifier("aegis_gargoyle", "Gargoyle Skin", "GARG", "Add 2 shield charges and 1 Thorn Mail to your frontline.", ModifierCategory.AEGIS, UpgradeRarity.RARE, 3, ModifierEffect(extraShields = 2, thornTargets = 1)),
        RogueModifier("aegis_crypt_ward", "Crypt Ward", "WARD", "Every King starts each match with +1 shield charge.", ModifierCategory.AEGIS, UpgradeRarity.COMMON, 3, ModifierEffect(kingShields = 1)),
        RogueModifier("aegis_last_stand", "Last Stand", "STAND", "Your first fallen piece each match resurrects on an open back square.", ModifierCategory.AEGIS, UpgradeRarity.EPIC, 3, ModifierEffect(reviveCount = 1)),
        RogueModifier("aegis_martyr_vow", "Martyr's Vow", "MARTY", "Equip 2 pieces with Thorn Mail and resurrect 1 fallen piece.", ModifierCategory.AEGIS, UpgradeRarity.EPIC, 2, ModifierEffect(thornTargets = 2, reviveCount = 1)),
        RogueModifier("aegis_reliquary", "Reliquary Shell", "RELIQ", "Grant 4 total shield charges spread across your frontline.", ModifierCategory.AEGIS, UpgradeRarity.EPIC, 2, ModifierEffect(extraShields = 4)),
        RogueModifier("aegis_ossuary", "Ossuary Wall", "OSSUA", "All 4 back-rank pieces begin shielded.", ModifierCategory.AEGIS, UpgradeRarity.RARE, 2, ModifierEffect(backrankShields = 4)),
        RogueModifier("aegis_bulwark", "Bulwark Oath", "BULWK", "+1 shield charge and +80 score for every surviving piece at victory.", ModifierCategory.AEGIS, UpgradeRarity.COMMON, 3, ModifierEffect(extraShields = 1, scorePerSurviving = 80)),
        RogueModifier("aegis_wrought_iron", "Wrought Iron", "IRON", "Equip 4 frontline pieces with Thorn Mail spikes.", ModifierCategory.AEGIS, UpgradeRarity.RARE, 2, ModifierEffect(thornTargets = 4)),
        RogueModifier("aegis_saints_grace", "Saints' Grace", "GRACE", "Crowning grants the newly minted King +1 shield charge.", ModifierCategory.AEGIS, UpgradeRarity.COMMON, 3, ModifierEffect(shieldOnCrown = 1)),
        RogueModifier("aegis_stoneform", "Stoneform", "STONE", "Every 3rd capture restores 1 shield charge to your capturing piece.", ModifierCategory.AEGIS, UpgradeRarity.RARE, 1, ModifierEffect(shieldOnCaptureEvery = 3)),
        RogueModifier("aegis_vigilant", "Vigilant Guard", "VIGIL", "Back-rank shields +1 and enemy Thorn Mail stripped -1.", ModifierCategory.AEGIS, UpgradeRarity.COMMON, 3, ModifierEffect(backrankShields = 1, enemyThornStrip = 1)),
        RogueModifier("aegis_blood_aegis", "Blood Aegis", "BAEG", "Grant 2 shields and +120 shield-break score.", ModifierCategory.AEGIS, UpgradeRarity.COMMON, 3, ModifierEffect(extraShields = 2, shieldBreakScore = 120)),
        RogueModifier("aegis_chalice", "Chalice Barrier", "CHAL", "Stalemate draws count as victories, plus +2 shields.", ModifierCategory.AEGIS, UpgradeRarity.RARE, 1, ModifierEffect(drawCountsAsWin = true, extraShields = 2)),
        RogueModifier("aegis_bone_mail", "Bone Mail", "BMAIL", "Crowning automatically grants Thorn Mail to the new King.", ModifierCategory.AEGIS, UpgradeRarity.RARE, 1, ModifierEffect(thornOnCrown = true, thornTargets = 1)),
        RogueModifier("aegis_cathedral", "Cathedral Vault", "VAULT", "Add 2 back-rank shields and +60 score per surviving piece.", ModifierCategory.AEGIS, UpgradeRarity.COMMON, 3, ModifierEffect(backrankShields = 2, scorePerSurviving = 60)),
        RogueModifier("aegis_soul_anchor", "Soul Anchor", "ANCHR", "Resurrect up to 2 fallen pieces each battle!", ModifierCategory.AEGIS, UpgradeRarity.RELIC, 1, ModifierEffect(reviveCount = 2)),

        // ============================================================
        // ROYALTY — Crowning & Kings (18 new)
        // ============================================================
        RogueModifier("roy_dark_coronation", "Dark Coronation", "CORON", "Crowning strikes 1 enemy piece (breaks shield or destroys it!).", ModifierCategory.ROYALTY, UpgradeRarity.EPIC, 2, ModifierEffect(burnEnemyOnCrown = 1)),
        RogueModifier("roy_usurper", "Usurper's Right", "USURP", "Start with 1 extra King and +300 King capture bonus.", ModifierCategory.ROYALTY, UpgradeRarity.EPIC, 2, ModifierEffect(startKings = 1, kingCaptureBonus = 300)),
        RogueModifier("roy_sovereign_wrath", "Sovereign's Wrath", "WRATH", "Crowning awards +400 score and blasts 1 enemy piece.", ModifierCategory.ROYALTY, UpgradeRarity.RELIC, 1, ModifierEffect(crownScoreFlat = 400, burnEnemyOnCrown = 1)),
        RogueModifier("roy_iron_scepter", "Iron Scepter", "SCEPT", "+250 score on crowning and +1 shield on all starting Kings.", ModifierCategory.ROYALTY, UpgradeRarity.COMMON, 3, ModifierEffect(crownScoreFlat = 250, kingShields = 1)),
        RogueModifier("roy_obsidian_throne", "Obsidian Throne", "THRON", "Start with 2 additional pieces crowned as Kings!", ModifierCategory.ROYALTY, UpgradeRarity.RELIC, 1, ModifierEffect(startKings = 2)),
        RogueModifier("roy_gilded_mandate", "Gilded Mandate", "MANDT", "+300 victory score per surviving King.", ModifierCategory.ROYALTY, UpgradeRarity.COMMON, 4, ModifierEffect(scorePerKingAtWin = 300)),
        RogueModifier("roy_hollow_crown", "Hollow Crown", "HOLLW", "Crowning grants +1 shield and +200 crown score.", ModifierCategory.ROYALTY, UpgradeRarity.COMMON, 3, ModifierEffect(shieldOnCrown = 1, crownScoreFlat = 200)),
        RogueModifier("roy_prince_ashes", "Prince of Ashes", "PRNCE", "Deploy 1 bonus pawn already protected by 1 shield.", ModifierCategory.ROYALTY, UpgradeRarity.RARE, 2, ModifierEffect(extraPawns = 1, extraShields = 1)),
        RogueModifier("roy_regent_stride", "Regent's Stride", "REGNT", "Your Kings glide across diagonals and gain +1 shield.", ModifierCategory.ROYALTY, UpgradeRarity.EPIC, 1, ModifierEffect(grantFlyingKing = true, kingShields = 1)),
        RogueModifier("roy_diadem_thorns", "Diadem of Thorns", "DIADM", "Kings gain Thorn Mail on crowning and +150 crown score.", ModifierCategory.ROYALTY, UpgradeRarity.RARE, 2, ModifierEffect(thornOnCrown = true, crownScoreFlat = 150)),
        RogueModifier("roy_emperor_decree", "Emperor's Decree", "EMPR", "Win with +25 Sovereigns per surviving King.", ModifierCategory.ROYALTY, UpgradeRarity.RARE, 3, ModifierEffect(coinPerKingAtWin = 25)),
        RogueModifier("roy_grave_monarch", "Graveyard Monarch", "GMON", "Start with 1 King and resurrect 1 fallen piece per match.", ModifierCategory.ROYALTY, UpgradeRarity.RELIC, 1, ModifierEffect(startKings = 1, reviveCount = 1)),
        RogueModifier("roy_scarlet_mantle", "Scarlet Mantle", "MANTL", "Crowning triggers +350 score and +15% capture score.", ModifierCategory.ROYALTY, UpgradeRarity.RARE, 2, ModifierEffect(crownScoreFlat = 350, captureScorePct = 15)),
        RogueModifier("roy_pale_sovereign", "Pale Sovereign", "PALE", "Demote 1 starting enemy King to a regular pawn.", ModifierCategory.ROYALTY, UpgradeRarity.RARE, 2, ModifierEffect(enemyKingDemote = 1)),
        RogueModifier("roy_cursed_lineage", "Cursed Lineage", "LINEG", "Deploy 2 extra pawns at match start!", ModifierCategory.ROYALTY, UpgradeRarity.EPIC, 1, ModifierEffect(extraPawns = 2)),
        RogueModifier("roy_bloodline_heir", "Bloodline Heir", "HEIR", "+180 score per surviving King and +10 Sovereigns per King.", ModifierCategory.ROYALTY, UpgradeRarity.COMMON, 3, ModifierEffect(scorePerKingAtWin = 180, coinPerKingAtWin = 10)),
        RogueModifier("roy_crownbreaker", "Crownbreaker", "CBRK", "+600 bonus score for capturing enemy Kings and demote 1 King.", ModifierCategory.ROYALTY, UpgradeRarity.EPIC, 1, ModifierEffect(kingCaptureBonus = 600, enemyKingDemote = 1)),
        RogueModifier("roy_eternal_reign", "Eternal Reign", "REIGN", "Win bonus +600 score and +2 shield charges on Kings.", ModifierCategory.ROYALTY, UpgradeRarity.EPIC, 2, ModifierEffect(winScoreFlat = 600, kingShields = 2)),

        // ============================================================
        // SHADOW — Movement & Tactics (17 new)
        // ============================================================
        RogueModifier("shdw_phantom_step", "Phantom Step", "PHNTM", "Earn +20 score every time you make a tactical move.", ModifierCategory.SHADOW, UpgradeRarity.COMMON, 4, ModifierEffect(moveScoreFlat = 20)),
        RogueModifier("shdw_mistwalk", "Mistwalk", "MIST", "All pawns gain backward movement and +15 move score.", ModifierCategory.SHADOW, UpgradeRarity.RARE, 1, ModifierEffect(grantBackstep = true, moveScoreFlat = 15)),
        RogueModifier("shdw_gloom_stride", "Gloom Stride", "GLOOM", "Flying Kings enabled and +250 multi-jump bonus.", ModifierCategory.SHADOW, UpgradeRarity.EPIC, 1, ModifierEffect(grantFlyingKing = true, multiJumpBonus = 250)),
        RogueModifier("shdw_wraith_glide", "Wraith Glide", "WRAIH", "Kings glide diagonals and +200 crown score.", ModifierCategory.SHADOW, UpgradeRarity.EPIC, 1, ModifierEffect(grantFlyingKing = true, crownScoreFlat = 200)),
        RogueModifier("shdw_dusk_ambush", "Dusk Ambush", "AMBSH", "Strip 1 enemy shield and gain +200 capture score.", ModifierCategory.SHADOW, UpgradeRarity.COMMON, 3, ModifierEffect(enemyShieldStrip = 1, captureScoreFlat = 200)),
        RogueModifier("shdw_grave_leap", "Grave Leap", "GLEAP", "+320 bonus score on multi-jumps and +1 draft reroll.", ModifierCategory.SHADOW, UpgradeRarity.RARE, 2, ModifierEffect(multiJumpBonus = 320, draftRerolls = 1)),
        RogueModifier("shdw_catacomb", "Catacomb Tunnel", "TUNNL", "+1 extra pawn on the forward rank and +15 move score.", ModifierCategory.SHADOW, UpgradeRarity.COMMON, 2, ModifierEffect(extraPawns = 1, moveScoreFlat = 15)),
        RogueModifier("shdw_veil_ash", "Veil of Ash", "VEIL", "Remove 1 enemy Thorn Mail piece and grant 1 shield.", ModifierCategory.SHADOW, UpgradeRarity.COMMON, 3, ModifierEffect(enemyThornStrip = 1, extraShields = 1)),
        RogueModifier("shdw_silent_stalker", "Silent Stalker", "STALK", "+35 move score per step and +10% capture score.", ModifierCategory.SHADOW, UpgradeRarity.RARE, 2, ModifierEffect(moveScoreFlat = 35, captureScorePct = 10)),
        RogueModifier("shdw_nightwing", "Nightwing", "NWING", "Pawns move backward and earn +200 multi-jump bonus.", ModifierCategory.SHADOW, UpgradeRarity.RARE, 1, ModifierEffect(grantBackstep = true, multiJumpBonus = 200)),
        RogueModifier("shdw_ravens_path", "Ravens' Path", "RAVEN", "Gain +2 free Rerolls in every future Upgrade Draft.", ModifierCategory.SHADOW, UpgradeRarity.COMMON, 2, ModifierEffect(draftRerolls = 2)),
        RogueModifier("shdw_umbral_dash", "Umbral Dash", "UMBR", "+150 capture score and +180 shield-break score.", ModifierCategory.SHADOW, UpgradeRarity.COMMON, 3, ModifierEffect(captureScoreFlat = 150, shieldBreakScore = 180)),
        RogueModifier("shdw_coffin_flank", "Coffin Flank", "FLANK", "Remove 1 enemy shield and grant 1 bonus pawn.", ModifierCategory.SHADOW, UpgradeRarity.RARE, 2, ModifierEffect(enemyShieldStrip = 1, extraPawns = 1)),
        RogueModifier("shdw_vesper_drift", "Vesper Drift", "VESPR", "Stalemate draws count as wins and +250 victory score.", ModifierCategory.SHADOW, UpgradeRarity.COMMON, 1, ModifierEffect(drawCountsAsWin = true, winScoreFlat = 250)),
        RogueModifier("shdw_shroud_step", "Shroud Step", "SHRD", "Grant 1 shield to 1 back-rank piece and +25 move score.", ModifierCategory.SHADOW, UpgradeRarity.COMMON, 3, ModifierEffect(backrankShields = 1, moveScoreFlat = 25)),
        RogueModifier("shdw_ebon_passage", "Ebon Passage", "EBON", "Strip 2 enemy Thorn Mail pieces and +100 victory score.", ModifierCategory.SHADOW, UpgradeRarity.RARE, 2, ModifierEffect(enemyThornStrip = 2, winScoreFlat = 100)),
        RogueModifier("shdw_ghost_return", "Ghostly Return", "GHOST", "Resurrect 1 fallen piece and gain +1 draft reroll.", ModifierCategory.SHADOW, UpgradeRarity.EPIC, 2, ModifierEffect(reviveCount = 1, draftRerolls = 1)),

        // ============================================================
        // GREED — Score, Coins & Economy (17 new)
        // ============================================================
        RogueModifier("greed_tithe_collector", "Tithe Collector", "TCOL", "+30% Gold Sovereigns earned from every battle.", ModifierCategory.GREED, UpgradeRarity.COMMON, 4, ModifierEffect(coinBonusPct = 30)),
        RogueModifier("greed_alms_blood", "Alms of Blood", "ALMS", "+300 capture score and +15% Sovereigns.", ModifierCategory.GREED, UpgradeRarity.COMMON, 3, ModifierEffect(captureScoreFlat = 300, coinBonusPct = 15)),
        RogueModifier("greed_gilded_coffin", "Gilded Coffin", "COFFN", "+60 flat Gold Sovereigns on every victory.", ModifierCategory.GREED, UpgradeRarity.COMMON, 4, ModifierEffect(winCoinFlat = 60)),
        RogueModifier("greed_miser_seal", "Miser's Seal", "MISER", "+12 Sovereigns for every surviving piece at victory.", ModifierCategory.GREED, UpgradeRarity.RARE, 3, ModifierEffect(coinPerSurviving = 12)),
        RogueModifier("greed_cursed_coin", "Cursed Coin", "CCOIN", "+50% Sovereigns earned and +400 win score.", ModifierCategory.GREED, UpgradeRarity.EPIC, 2, ModifierEffect(coinBonusPct = 50, winScoreFlat = 400)),
        RogueModifier("greed_tax_ravens", "Tax of Ravens", "TAX", "+180 score and +150 win score per victory.", ModifierCategory.GREED, UpgradeRarity.COMMON, 3, ModifierEffect(captureScoreFlat = 180, winScoreFlat = 150)),
        RogueModifier("greed_plundered", "Plundered Relics", "PLUND", "+1000 bonus score on victory!", ModifierCategory.GREED, UpgradeRarity.EPIC, 3, ModifierEffect(winScoreFlat = 1000)),
        RogueModifier("greed_treasury_key", "Treasury Key", "TKEY", "+45 win Sovereigns and +1 free draft reroll.", ModifierCategory.GREED, UpgradeRarity.COMMON, 3, ModifierEffect(winCoinFlat = 45, draftRerolls = 1)),
        RogueModifier("greed_tollbooth", "Tollbooth", "TOLL", "+150 score per surviving piece on win.", ModifierCategory.GREED, UpgradeRarity.RARE, 3, ModifierEffect(scorePerSurviving = 150)),
        RogueModifier("greed_hoard_brass", "Hoard of Brass", "HOARD", "+20% Sovereigns and +20% capture score.", ModifierCategory.GREED, UpgradeRarity.RARE, 3, ModifierEffect(coinBonusPct = 20, captureScorePct = 20)),
        RogueModifier("greed_merchant_pact", "Merchant's Pact", "MPACT", "+100 win Sovereigns on every floor cleared.", ModifierCategory.GREED, UpgradeRarity.EPIC, 2, ModifierEffect(winCoinFlat = 100)),
        RogueModifier("greed_golden_chalice", "Golden Chalice", "GCHAL", "+200 crown score and +25% Sovereigns.", ModifierCategory.GREED, UpgradeRarity.RARE, 2, ModifierEffect(crownScoreFlat = 200, coinBonusPct = 25)),
        RogueModifier("greed_sexton_pay", "Sexton's Pay", "SEXTON", "+35 win Sovereigns and +250 win score.", ModifierCategory.GREED, UpgradeRarity.COMMON, 3, ModifierEffect(winCoinFlat = 35, winScoreFlat = 250)),
        RogueModifier("greed_indulgence", "Indulgence", "INDLG", "+250 shield-break score and +20% Sovereigns.", ModifierCategory.GREED, UpgradeRarity.COMMON, 3, ModifierEffect(shieldBreakScore = 250, coinBonusPct = 20)),
        RogueModifier("greed_bounty_ledger", "Bounty Ledger", "LEDGR", "+350 King capture score and +30 win Sovereigns.", ModifierCategory.GREED, UpgradeRarity.RARE, 2, ModifierEffect(kingCaptureBonus = 350, winCoinFlat = 30)),
        RogueModifier("greed_obsidian_ingot", "Obsidian Ingot", "INGOT", "+500 win score and +8 Sovereigns per surviving piece.", ModifierCategory.GREED, UpgradeRarity.COMMON, 3, ModifierEffect(winScoreFlat = 500, coinPerSurviving = 8)),
        RogueModifier("greed_crown_jewels", "Crown Jewels", "JEWEL", "+400 score & +30 Sovereigns per surviving King!", ModifierCategory.GREED, UpgradeRarity.RELIC, 1, ModifierEffect(scorePerKingAtWin = 400, coinPerKingAtWin = 30)),

        // ============================================================
        // CURSE — High-Risk Gothic Pacts (16 new)
        // ============================================================
        RogueModifier("curse_hex_rot", "Hex of Rot", "ROT", "Pact: Enemy gains 1 shield, you earn +60% capture score!", ModifierCategory.CURSE, UpgradeRarity.RARE, 2, ModifierEffect(enemyExtraShield = 1, captureScorePct = 60)),
        RogueModifier("curse_bane_kings", "Bane of Kings", "BANE", "Pact: Enemy gains 1 King, you gain +1200 victory score!", ModifierCategory.CURSE, UpgradeRarity.EPIC, 2, ModifierEffect(enemyExtraKing = 1, winScoreFlat = 1200)),
        RogueModifier("curse_shattered_mirrors", "Shattered Mirrors", "MIRR", "Pact: Sacrifice 1 pawn, gain 2 starting Kings!", ModifierCategory.CURSE, UpgradeRarity.RELIC, 1, ModifierEffect(playerPawnSacrifice = 1, startKings = 2)),
        RogueModifier("curse_toll_bell", "Toll the Bell", "BELL", "Pact: Enemy gains 1 shield, all pieces deal Ember Blast!", ModifierCategory.CURSE, UpgradeRarity.RELIC, 1, ModifierEffect(enemyExtraShield = 1, grantEmberCapture = true, emberForAllPieces = true)),
        RogueModifier("curse_weeping_gargoyle", "Weeping Gargoyle", "WEEP", "Pact: Sacrifice 1 pawn, gain 4 shield charges.", ModifierCategory.CURSE, UpgradeRarity.EPIC, 2, ModifierEffect(playerPawnSacrifice = 1, extraShields = 4)),
        RogueModifier("curse_ash_to_ash", "Ash to Ash", "ASH", "Pact: Sacrifice 1 pawn, banish 2 enemy pawns!", ModifierCategory.CURSE, UpgradeRarity.RELIC, 1, ModifierEffect(playerPawnSacrifice = 1, enemyPawnRemove = 2)),
        RogueModifier("curse_plague_wind", "Plague Wind", "PLAG", "Pact: Enemy gains 2 shields, you gain +80% Sovereigns.", ModifierCategory.CURSE, UpgradeRarity.EPIC, 2, ModifierEffect(enemyExtraShield = 2, coinBonusPct = 80)),
        RogueModifier("curse_dread_silence", "Dread Silence", "SILNC", "Pact: Sacrifice 1 pawn, enable Flying Kings + Backstep!", ModifierCategory.CURSE, UpgradeRarity.RELIC, 1, ModifierEffect(playerPawnSacrifice = 1, grantFlyingKing = true, grantBackstep = true)),
        RogueModifier("curse_soul_debt", "Soul Debt", "DEBT", "Pact: Enemy gains 1 shield, earn +150 win Sovereigns.", ModifierCategory.CURSE, UpgradeRarity.RARE, 2, ModifierEffect(enemyExtraShield = 1, winCoinFlat = 150)),
        RogueModifier("curse_glass_cannon", "Glass Cannon", "GLASS", "Pact: Enemy gains 1 King, gain +80% capture score!", ModifierCategory.CURSE, UpgradeRarity.RELIC, 2, ModifierEffect(enemyExtraKing = 1, captureScorePct = 80)),
        RogueModifier("curse_blood_moon", "Blood Moon", "BMOON", "Pact: Enemy gains 1 shield, +500 capture score!", ModifierCategory.CURSE, UpgradeRarity.EPIC, 2, ModifierEffect(enemyExtraShield = 1, captureScoreFlat = 500)),
        RogueModifier("curse_black_candle", "Black Candle", "CNDL", "Pact: Enemy gains 1 shield, resurrect 2 fallen pieces!", ModifierCategory.CURSE, UpgradeRarity.EPIC, 1, ModifierEffect(enemyExtraShield = 1, reviveCount = 2)),
        RogueModifier("curse_forbidden_tome", "Forbidden Tome", "TOME", "Pact: Sacrifice 1 pawn, +3 free draft rerolls & +700 win score.", ModifierCategory.CURSE, UpgradeRarity.RARE, 1, ModifierEffect(playerPawnSacrifice = 1, draftRerolls = 3, winScoreFlat = 700)),
        RogueModifier("curse_broken_vow", "Broken Vow", "BVOW", "Pact: Enemy gains 1 King, +2 starting Kings & Ember Capture!", ModifierCategory.CURSE, UpgradeRarity.RELIC, 1, ModifierEffect(enemyExtraKing = 1, startKings = 2, grantEmberCapture = true)),
        RogueModifier("curse_grim_harvest", "Grim Harvest", "GRIM", "Pact: Enemy gains 1 shield, +100% win coins & +250 capture score.", ModifierCategory.CURSE, UpgradeRarity.RELIC, 1, ModifierEffect(enemyExtraShield = 1, coinBonusPct = 100, captureScoreFlat = 250)),
        RogueModifier("curse_twilight_pact", "Twilight Pact", "TWILT", "Pact: Enemy gains 1 King, earn +1000 win score & +100 win coins.", ModifierCategory.CURSE, UpgradeRarity.EPIC, 2, ModifierEffect(enemyExtraKing = 1, winScoreFlat = 1000, winCoinFlat = 100)),
    )

    private val byId: Map<String, RogueModifier> = all.associateBy { it.id }

    fun getById(id: String): RogueModifier? = byId[id]

    fun count(): Int = all.size

    fun draftChoices(
        activeModifiers: Map<String, Int>,
        floor: Int,
        count: Int = 3,
    ): List<RogueModifier> {
        val eligible = all.filter { mod ->
            (activeModifiers[mod.id] ?: 0) < mod.maxStacks
        }.ifEmpty { all }

        val result = mutableListOf<RogueModifier>()
        val pool = eligible.toMutableList()

        repeat(count) {
            if (pool.isEmpty()) return@repeat
            val weighted = pool.map { mod ->
                val floorBoost = when (mod.rarity) {
                    UpgradeRarity.COMMON -> 0
                    UpgradeRarity.RARE -> floor * 3
                    UpgradeRarity.EPIC -> (floor * 4).coerceAtLeast(2)
                    UpgradeRarity.RELIC -> if (floor >= 2) floor * 3 else 2
                }
                mod to (mod.rarity.weight + floorBoost)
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
