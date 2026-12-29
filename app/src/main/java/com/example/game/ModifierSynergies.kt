package com.example.game

/**
 * Combined power-up unlocked automatically when matching roguelike modifiers are bound together.
 */
enum class SynergyResonance(
    val id: String,
    val title: String,
    val shortLabel: String,
    val description: String,
    val requirementText: String,
) {
    BLOODFORGED_BASTION(
        id = "syn_bloodforged_bastion",
        title = "Bloodforged Bastion",
        shortLabel = "BASTION",
        description = "Sacrificed pawns forge +2 bonus wards and +1 Thorn Mail onto your remaining rear-guard survivors!",
        requirementText = "Pawn Sacrifice + Back-Rank/Frontline Wards",
    ),
    INFERNAL_PYRE(
        id = "syn_infernal_pyre",
        title = "Infernal Pyre",
        shortLabel = "INFERNO",
        description = "Ember blasts hit +1 extra adjacent enemy and crack an extra ward layer on shielded targets.",
        requirementText = "All-Piece Pyre + Extra Pyre Range / Shatter Pyre",
    ),
    IMMORTAL_PHALANX(
        id = "syn_immortal_phalanx",
        title = "Immortal Phalanx",
        shortLabel = "PHALANX",
        description = "Your Chess Knights and Rooks start with +1 bonus ward charge and Ally Vault!",
        requirementText = "Chess Knight + Chess Rook",
    ),
    GLACIAL_EXECUTION(
        id = "syn_glacial_execution",
        title = "Glacial Execution",
        shortLabel = "GLACIAL",
        description = "Capturing any frozen enemy triggers an Ember blast on an adjacent foe!",
        requirementText = "Freeze on Capture + Rime Shatter / All-Piece Pyre",
    ),
    THORNSTORM_CITADEL(
        id = "syn_thornstorm_citadel",
        title = "Thornstorm Citadel",
        shortLabel = "BRAMBLE",
        description = "Whenever your Thorn Mail retaliates, it also blasts 1 adjacent enemy!",
        requirementText = "3+ Thorn Mail + Martyr Blast",
    ),
    SOVEREIGNS_DECREE(
        id = "syn_sovereigns_decree",
        title = "Sovereign's Decree",
        shortLabel = "DECREE",
        description = "Your starting Kings begin with +1 extra ward charge and every crown triggers +1 bonus smite!",
        requirementText = "2+ Starting Kings + Crown Ward / Paladin's Oath",
    ),
    PHANTOM_TEMPEST(
        id = "syn_phantom_tempest",
        title = "Phantom Tempest",
        shortLabel = "PHANTOM",
        description = "Completing a multi-jump continuation grants +1 ward and freezes 1 adjacent enemy!",
        requirementText = "Backstep + Flying King + Ally Vault",
    ),
    ECLIPSE_PIERCER(
        id = "syn_eclipse_piercer",
        title = "Eclipse Piercer",
        shortLabel = "ECLIPSE",
        description = "Piercing through an enemy ward also steals +1 ward and blasts 1 adjacent enemy!",
        requirementText = "Armor Piercer + Vampiric Fang",
    ),
    LEGION_RISING(
        id = "syn_legion_rising",
        title = "Legion Rising",
        shortLabel = "LEGION",
        description = "Every summoned or revived pawn spawns with +1 ward charge and Thorn Mail!",
        requirementText = "Spawn Pawn on Crown + Spawn Pawn on Capture",
    ),
    CURSED_ASCENDANCY(
        id = "syn_cursed_ascendancy",
        title = "Cursed Ascendancy",
        shortLabel = "ASCEND",
        description = "Binding 3+ Curse stacks grants +25% bonus Score & Coins and +1 free Revive every match!",
        requirementText = "3+ Active Curse Stacks",
    ),
    NIGHTBLADE_VANGUARD(
        id = "syn_nightblade_vanguard",
        title = "Nightblade Vanguard",
        shortLabel = "BLADE",
        description = "Your Backline Assassins deploy with +1 bonus ward, Thorn Mail, and trigger an Ember blast on every capture!",
        requirementText = "Backline Assassin + Knight / Rook / Pierce Ward",
    ),
}

enum class ConflictSeverity {
    CAUTION,
    COUNTER,
}

data class ModifierConflictWarning(
    val title: String,
    val message: String,
    val severity: ConflictSeverity = ConflictSeverity.COUNTER,
)

data class DraftChoiceAnalysis(
    val conflicts: List<ModifierConflictWarning>,
    val newlyUnlockedSynergies: List<SynergyResonance>,
    val activeSynergiesIfBound: Set<SynergyResonance>,
) {
    val hasConflicts: Boolean get() = conflicts.isNotEmpty()
    val hasNewSynergy: Boolean get() = newlyUnlockedSynergies.isNotEmpty()
}

object ModifierSynergies {

    const val CURSED_ASCENDANCY_BONUS_PCT = 25

    fun activeResonances(
        activeModifiers: Map<String, Int>,
        mods: AggregatedModifiers = AggregatedModifiers.from(activeModifiers),
    ): Set<SynergyResonance> {
        val curseStacks = RogueModifierCatalog.countCurseStacks(activeModifiers)
        return buildSet {
            if (mods.playerPawnSacrifice > 0 && (mods.backrankShields > 0 || mods.shieldFrontRow)) {
                add(SynergyResonance.BLOODFORGED_BASTION)
            }
            if (mods.emberForAllPieces && (mods.emberRange >= 2 || mods.emberOnShieldBreak)) {
                add(SynergyResonance.INFERNAL_PYRE)
            }
            if (mods.extraKnights > 0 && mods.extraRooks > 0) {
                add(SynergyResonance.IMMORTAL_PHALANX)
            }
            if (mods.freezeOnCapture > 0 && (mods.smiteOnFrozenCapture || mods.emberForAllPieces)) {
                add(SynergyResonance.GLACIAL_EXECUTION)
            }
            if (mods.thornTargets >= 3 && mods.martyrExplode) {
                add(SynergyResonance.THORNSTORM_CITADEL)
            }
            if (mods.startKings >= 2 && (mods.wardAllKingsOnCrown || mods.shieldOnCrown > 0)) {
                add(SynergyResonance.SOVEREIGNS_DECREE)
            }
            if (mods.grantBackstep && mods.grantFlyingKing && mods.grantLeapFriendly) {
                add(SynergyResonance.PHANTOM_TEMPEST)
            }
            if (mods.pierceShield && mods.vampireStealShield) {
                add(SynergyResonance.ECLIPSE_PIERCER)
            }
            if (mods.spawnPawnOnCrown > 0 && mods.spawnPawnOnCaptureEvery > 0) {
                add(SynergyResonance.LEGION_RISING)
            }
            if (curseStacks >= 3) {
                add(SynergyResonance.CURSED_ASCENDANCY)
            }
            if (mods.backlineAssassins > 0 && (mods.extraKnights > 0 || mods.extraRooks > 0 || mods.pierceShield)) {
                add(SynergyResonance.NIGHTBLADE_VANGUARD)
            }
        }
    }

    /**
     * Checks whether binding [candidate] on top of [activeModifiers] will counter,
     * weaken, or waste any already-bound modifier — and which Synergy Resonances it awakens!
     */
    fun analyzeDraftChoice(
        activeModifiers: Map<String, Int>,
        candidate: RogueModifier,
    ): DraftChoiceAnalysis {
        val currentMods = AggregatedModifiers.from(activeModifiers)
        val currentSynergies = activeResonances(activeModifiers, currentMods)

        val nextActive = activeModifiers.toMutableMap().apply {
            put(candidate.id, ((get(candidate.id) ?: 0) + 1).coerceAtMost(candidate.maxStacks))
        }
        val nextMods = AggregatedModifiers.from(nextActive)
        val nextSynergies = activeResonances(nextActive, nextMods)
        val newlyUnlocked = (nextSynergies - currentSynergies).toList()

        val warnings = mutableListOf<ModifierConflictWarning>()
        val e = candidate.effect

        // 1. Back-rank pawn sacrifice vs existing back-rank buffs
        if (e.playerPawnSacrifice > 0 &&
            (currentMods.backrankShields > 0 || currentMods.backRankThorns > 0 || currentMods.startBackRankKings > 0)
        ) {
            val keepsSynergy = nextSynergies.contains(SynergyResonance.BLOODFORGED_BASTION)
            warnings += ModifierConflictWarning(
                title = "Sacrifices Your Back Rank",
                message = if (keepsSynergy) {
                    "Removes ${e.playerPawnSacrifice} back-rank pawn before Turn 1. Your existing back-rank wards now automatically transfer to remaining rear-guard pieces — and awaken Bloodforged Bastion (+2 wards & +1 Thorn Mail)!"
                } else {
                    "Removes ${e.playerPawnSacrifice} back-rank pawn before Turn 1. Your back-rank buffs will transfer to your remaining rear-most pieces instead."
                },
                severity = if (keepsSynergy) ConflictSeverity.CAUTION else ConflictSeverity.COUNTER,
            )
        }

        // 2. Taking back-rank buffs while already sacrificing back-rank pawns
        if ((e.backrankShields > 0 || e.backRankThorns > 0 || e.startBackRankKings > 0) &&
            currentMods.playerPawnSacrifice > 0
        ) {
            warnings += ModifierConflictWarning(
                title = "Reduced Back Rank",
                message = "You already bound a pawn sacrifice, so back-rank buffs will automatically land on your surviving rear-most line.",
                severity = ConflictSeverity.CAUTION,
            )
        }

        // 3. Adding enemy shields/kings/thorns/pawns after investing in stripping or removing them
        if (e.enemyExtraShield > 0 && currentMods.enemyShieldStrip > 0) {
            warnings += ModifierConflictWarning(
                title = "Offsets Your Ward Strips",
                message = "Gives enemies +${e.enemyExtraShield} ward(s), partially countering your ${currentMods.enemyShieldStrip} bound enemy ward strip(s).",
                severity = ConflictSeverity.COUNTER,
            )
        }
        if (e.enemyExtraKing > 0 && currentMods.enemyKingDemote > 0) {
            warnings += ModifierConflictWarning(
                title = "Offsets Your King Demotions",
                message = "Promotes +${e.enemyExtraKing} enemy King(s), partially countering your ${currentMods.enemyKingDemote} enemy King demotion(s).",
                severity = ConflictSeverity.COUNTER,
            )
        }
        if (e.enemyExtraThorn > 0 && currentMods.enemyThornStrip > 0) {
            warnings += ModifierConflictWarning(
                title = "Offsets Your Thorn Strips",
                message = "Adds +${e.enemyExtraThorn} enemy Thorn Mail piece(s), countering your bound Thorn strip(s).",
                severity = ConflictSeverity.COUNTER,
            )
        }
        if (e.enemyExtraPawn > 0 && currentMods.enemyPawnRemove > 0) {
            warnings += ModifierConflictWarning(
                title = "Offsets Your Pawn Banishes",
                message = "Deploys +${e.enemyExtraPawn} extra enemy pawn(s), countering your starting enemy pawn removal(s).",
                severity = ConflictSeverity.COUNTER,
            )
        }

        // 4. Capture-interval modifiers (keep lower interval via minOf, plus bonus ward/pawn per extra stack!)
        if (e.shieldOnCaptureEvery > 0 && currentMods.shieldOnCaptureEvery in 1..e.shieldOnCaptureEvery) {
            warnings += ModifierConflictWarning(
                title = "Redundant Ward Interval",
                message = "You already gain a ward every ${currentMods.shieldOnCaptureEvery} captures, so this slower/equal ward-every-${e.shieldOnCaptureEvery} effect adds +1 bonus ward charge on trigger instead of faster speed.",
                severity = ConflictSeverity.CAUTION,
            )
        }
        if (e.spawnPawnOnCaptureEvery > 0 && currentMods.spawnPawnOnCaptureEvery in 1..e.spawnPawnOnCaptureEvery) {
            warnings += ModifierConflictWarning(
                title = "Redundant Summon Interval",
                message = "You already raise a pawn every ${currentMods.spawnPawnOnCaptureEvery} captures, so this slower/equal summon-every-${e.spawnPawnOnCaptureEvery} effect summons +1 extra pawn on trigger instead of faster speed.",
                severity = ConflictSeverity.CAUTION,
            )
        }

        // 5. Hard-capped stacking warnings so players don't accidentally waste a pick
        if (e.extraBoardColumns > 0 && currentMods.extraBoardColumns >= 5) {
            warnings += ModifierConflictWarning(
                title = "Board Already Max Size",
                message = "Your board is already 13×13 (max). You will still get the +${e.rewardBonusPct}% Score & Coin bonus.",
                severity = ConflictSeverity.CAUTION,
            )
        }
        if (e.startKings > 0 && currentMods.startKings >= 5 && e.extraShields == 0 && e.reviveCount == 0 && e.rewardBonusPct == 0) {
            warnings += ModifierConflictWarning(
                title = "Starting Kings Capped",
                message = "You already have the maximum of 5 starting Kings. Extra starting King bonuses won't add more.",
                severity = ConflictSeverity.COUNTER,
            )
        }
        if (e.extraKnights > 0 && currentMods.extraKnights >= 2 && e.chessPieceShields == 0) {
            warnings += ModifierConflictWarning(
                title = "Knights Capped at 2",
                message = "You already have the maximum of 2 starting Chess Knights.",
                severity = ConflictSeverity.COUNTER,
            )
        }
        if (e.extraRooks > 0 && currentMods.extraRooks >= 2 && e.backrankShields == 0) {
            warnings += ModifierConflictWarning(
                title = "Rooks Capped at 2",
                message = "You already have the maximum of 2 starting Chess Rooks.",
                severity = ConflictSeverity.COUNTER,
            )
        }
        if (e.extraPawns > 0 && currentMods.extraPawns >= 3 && e.extraShields == 0) {
            warnings += ModifierConflictWarning(
                title = "Bonus Pawns Capped",
                message = "You already deploy the maximum of 3 bonus forward pawns.",
                severity = ConflictSeverity.COUNTER,
            )
        }
        if (e.pawnPromotionRowShift > 0 && currentMods.pawnPromotionRowShift >= 2 && e.spawnPawnOnCrown == 0) {
            warnings += ModifierConflictWarning(
                title = "Promotion Row Capped",
                message = "Your pawns already promote 2 rows early (max shift).",
                severity = ConflictSeverity.COUNTER,
            )
        } else if (e.pawnPromotionRowShift > 0 && (currentMods.chainSmiteCount > 0 || currentMods.emberOnMultiJump || currentMods.fortifyOnMultiJump > 0 || currentMods.freezeOnMultiJump > 0)) {
            warnings += ModifierConflictWarning(
                title = "Ends Multi-Jump Chains Earlier",
                message = "Under checkers rules, crowning stops a multi-jump turn immediately — early promotion can cut chain-jump triggers short on upper rows.",
                severity = ConflictSeverity.CAUTION,
            )
        }
        if (e.backlineAssassins > 0 && currentMods.backlineAssassins >= 2 && e.eliteCaptureSmite == 0 && !e.pierceShield) {
            warnings += ModifierConflictWarning(
                title = "Assassins Capped at 2",
                message = "You already deploy the maximum of 2 starting Backline Assassins.",
                severity = ConflictSeverity.COUNTER,
            )
        }
        if (e.playerStartFrozen > 0) {
            warnings += ModifierConflictWarning(
                title = "Freezes Your Own Frontline",
                message = "${e.playerStartFrozen} of your frontline pawn(s) will start frozen for Turn 1.",
                severity = ConflictSeverity.CAUTION,
            )
        }
        if (e.grantEmberCapture && !e.emberForAllPieces && e.emberRange == 0 && !e.emberOnShieldBreak && currentMods.grantEmberCapture && currentMods.emberForAllPieces && !newlyUnlocked.contains(SynergyResonance.INFERNAL_PYRE)) {
            warnings += ModifierConflictWarning(
                title = "Already Covered",
                message = "All your pieces already deal Ember Blast on capture.",
                severity = ConflictSeverity.CAUTION,
            )
        }

        // 6. Boolean duplicates already owned via combo relics
        if (e.grantBackstep && !e.grantLeapFriendly && !e.grantFlyingKing && e.freezeOnCapture == 0 && currentMods.grantBackstep) {
            warnings += ModifierConflictWarning(
                title = "Already Owned",
                message = "Your pawns already have Backstep from another bound relic.",
                severity = ConflictSeverity.COUNTER,
            )
        }
        if (e.grantFlyingKing && !e.grantBackstep && e.kingShields == 0 && e.freezeOnCapture == 0 && currentMods.grantFlyingKing) {
            warnings += ModifierConflictWarning(
                title = "Already Owned",
                message = "Your Kings already glide across diagonals from another bound relic.",
                severity = ConflictSeverity.COUNTER,
            )
        }
        if (e.grantLeapFriendly && !e.grantBackstep && e.enemyShieldStrip == 0 && e.freezeOnCapture == 0 && currentMods.grantLeapFriendly) {
            warnings += ModifierConflictWarning(
                title = "Already Owned",
                message = "Your pieces can already vault over allies from another bound relic.",
                severity = ConflictSeverity.COUNTER,
            )
        }
        if (e.pierceShield && e.enemyExtraPawn == 0 && e.enemyExtraRook == 0 && currentMods.pierceShield) {
            warnings += ModifierConflictWarning(
                title = "Already Owned",
                message = "Your captures already pierce enemy wards from another bound relic.",
                severity = ConflictSeverity.COUNTER,
            )
        }

        return DraftChoiceAnalysis(
            conflicts = warnings,
            newlyUnlockedSynergies = newlyUnlocked,
            activeSynergiesIfBound = nextSynergies,
        )
    }
}
