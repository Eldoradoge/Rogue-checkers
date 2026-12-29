package com.example

import com.example.game.AggregatedModifiers
import com.example.game.CheckerMove
import com.example.game.CheckerPiece
import com.example.game.CheckersAi
import com.example.game.CheckersEngine
import com.example.game.ChessPieceType
import com.example.game.ConflictSeverity
import com.example.game.GameMode
import com.example.game.ModifierSynergies
import com.example.game.Player
import com.example.game.RogueModifierCatalog
import com.example.game.SynergyResonance
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SynergyAndConflictTest {

    @Test
    fun backRankSacrifice_preservesBackRankShieldsAndAwakensBloodforgedBastion() {
        val active = mapOf(
            "aegis_ossuary" to 1,          // backrankShields = 4
            "curse_weeping_gargoyle" to 1, // playerPawnSacrifice = 1, extraShields = 4
        )
        val mods = AggregatedModifiers.from(active)
        val synergies = ModifierSynergies.activeResonances(active, mods)
        assertTrue(SynergyResonance.BLOODFORGED_BASTION in synergies)

        val board = CheckersEngine.createInitialBoard(GameMode.ROGUELIKE, floor = 2, mods = mods)
        val backRowRed = board.filter { it.owner == Player.RED && it.row == CheckersEngine.BOARD_SIZE - 1 }
        val totalBackRowShields = backRowRed.sumOf { it.shieldCharges }
        // Even with 1 pawn sacrificed, all 4 Ossuary wards + 2 Bloodforged Bastion bonus wards land on survivors
        assertTrue("Expected back-rank survivors to keep wards + bonus, got $totalBackRowShields", totalBackRowShields >= 6)
        assertTrue("Expected at least 1 rear-guard survivor to gain Thorn Mail", backRowRed.any { it.hasThornMail })
    }

    @Test
    fun backRankSacrifice_allFourSacrificed_fallsBackToRearmostRow() {
        val active = mapOf(
            "aegis_ossuary" to 1, // backrankShields = 4
            "curse_weeping_gargoyle" to 2, // 2 sacrifices
            "curse_ash_to_ash" to 1, // +1
            "curse_shattered_mirrors" to 1, // +1 (total 4 sacrifices)
        )
        val mods = AggregatedModifiers.from(active)
        val board = CheckersEngine.createInitialBoard(GameMode.ROGUELIKE, floor = 2, mods = mods)
        val redPieces = board.filter { it.owner == Player.RED }
        val maxRow = redPieces.maxOf { it.row }
        val rearGuard = redPieces.filter { it.row == maxRow }
        assertTrue("Rear-guard fallback row should inherit back-rank shields", rearGuard.any { it.shieldCharges > 0 })
    }

    @Test
    fun immortalPhalanx_andSovereignsDecree_buffStartingPieces() {
        val active = mapOf(
            "roy_chess_knight" to 1,
            "roy_chess_rook" to 1,
            "roy_obsidian_throne" to 2, // startKings = 2 (trimmed from 2/stack to 1/stack)
            "aegis_paladin_oath" to 1,  // wardAllKingsOnCrown = true
        )
        val mods = AggregatedModifiers.from(active)
        val synergies = ModifierSynergies.activeResonances(active, mods)
        assertTrue(SynergyResonance.IMMORTAL_PHALANX in synergies)
        assertTrue(SynergyResonance.SOVEREIGNS_DECREE in synergies)

        val board = CheckersEngine.createInitialBoard(GameMode.ROGUELIKE, floor = 5, mods = mods)
        val knights = board.filter { it.owner == Player.RED && it.chessType == ChessPieceType.KNIGHT }
        val rooks = board.filter { it.owner == Player.RED && it.chessType == ChessPieceType.ROOK }
        assertTrue(knights.isNotEmpty() && knights.all { it.shieldCharges >= 1 && it.hasLeapFriendly })
        assertTrue(rooks.isNotEmpty() && rooks.all { it.shieldCharges >= 1 && it.hasLeapFriendly })

        val redKings = board.filter { it.owner == Player.RED && it.isKing }
        assertTrue(redKings.size >= 2 && redKings.all { it.shieldCharges >= 1 })
    }

    @Test
    fun cursedAscendancy_grantsBonusRewardMultiplierAtThreeCurseStacks() {
        val twoCurses = mapOf("curse_grim_gambit" to 2)
        val threeCurses = mapOf("curse_grim_gambit" to 3)

        assertFalse(SynergyResonance.CURSED_ASCENDANCY in ModifierSynergies.activeResonances(twoCurses))
        assertTrue(SynergyResonance.CURSED_ASCENDANCY in ModifierSynergies.activeResonances(threeCurses))

        // 2 stacks: 1.0 + 2*0.25 = 1.50
        assertEquals(1.50, RogueModifierCatalog.totalRewardMultiplier(twoCurses, floor = 1), 0.001)
        // 3 stacks: 1.0 + 3*0.25 + 0.25 synergy = 2.00
        assertEquals(2.00, RogueModifierCatalog.totalRewardMultiplier(threeCurses, floor = 1), 0.001)
    }

    @Test
    fun combatSynergies_infernalEclipseGlacialThornstormPhantomLegion_trigger() {
        // Infernal Pyre: cracks 2 shields on adjacent target and hits +1 target
        val infernalMods = AggregatedModifiers(grantEmberCapture = true, emberForAllPieces = true, emberRange = 2)
        val redAttacker = CheckerPiece(id = 1, row = 4, col = 3, owner = Player.RED, hasEmberCapture = true)
        val darkVictim = CheckerPiece(id = 2, row = 3, col = 4, owner = Player.DARK)
        val darkAdj1 = CheckerPiece(id = 3, row = 1, col = 4, owner = Player.DARK, shieldCharges = 2)
        val darkAdj2 = CheckerPiece(id = 4, row = 1, col = 6, owner = Player.DARK, shieldCharges = 2)
        val infernalOut = CheckersEngine.applyMove(
            listOf(redAttacker, darkVictim, darkAdj1, darkAdj2),
            CheckerMove(1, 4, 3, 2, 5, 3, 4, 2),
            mods = infernalMods,
        )
        assertEquals(0, infernalOut.board.first { it.id == 3 }.shieldCharges)
        assertEquals(0, infernalOut.board.first { it.id == 4 }.shieldCharges)

        // Eclipse Piercer: piercing a ward blasts an adjacent enemy
        val eclipseMods = AggregatedModifiers(pierceShield = true, vampireStealShield = true)
        val eclipseOut = CheckersEngine.applyMove(
            listOf(
                CheckerPiece(id = 1, row = 4, col = 3, owner = Player.RED),
                CheckerPiece(id = 2, row = 3, col = 4, owner = Player.DARK, shieldCharges = 2),
                CheckerPiece(id = 3, row = 2, col = 3, owner = Player.DARK),
            ),
            CheckerMove(1, 4, 3, 2, 5, 3, 4, 2),
            mods = eclipseMods,
        )
        assertTrue("Eclipse Piercer should blast adjacent foe", eclipseOut.board.none { it.id == 3 })

        // Glacial Execution: capturing frozen foe blasts an adjacent enemy
        val glacialMods = AggregatedModifiers(freezeOnCapture = 1, smiteOnFrozenCapture = true)
        val glacialOut = CheckersEngine.applyMove(
            listOf(
                CheckerPiece(id = 1, row = 4, col = 3, owner = Player.RED),
                CheckerPiece(id = 2, row = 3, col = 4, owner = Player.DARK, frozenTurns = 1),
                CheckerPiece(id = 3, row = 2, col = 3, owner = Player.DARK),
            ),
            CheckerMove(1, 4, 3, 2, 5, 3, 4, 2),
            mods = glacialMods,
        )
        assertTrue("Glacial Execution should blast adjacent foe", glacialOut.board.none { it.id == 3 })

        // Thornstorm Citadel: RED Thorn Mail retaliation blasts an adjacent foe
        val thornMods = AggregatedModifiers(thornTargets = 3, martyrExplode = true)
        val thornOut = CheckersEngine.applyMove(
            listOf(
                CheckerPiece(id = 1, row = 2, col = 3, owner = Player.DARK),
                CheckerPiece(id = 2, row = 3, col = 4, owner = Player.RED, hasThornMail = true),
                CheckerPiece(id = 3, row = 3, col = 6, owner = Player.DARK),
            ),
            CheckerMove(1, 2, 3, 4, 5, 3, 4, 2),
            mods = thornMods,
        )
        assertTrue("Thornstorm Citadel should blast adjacent DARK piece", thornOut.board.none { it.id == 3 })

        // Phantom Tempest: multi-jump continuation grants +1 ward and freezes adjacent foe
        val phantomMods = AggregatedModifiers(grantBackstep = true, grantFlyingKing = true, grantLeapFriendly = true)
        val phantomOut = CheckersEngine.applyMove(
            listOf(
                CheckerPiece(id = 1, row = 4, col = 3, owner = Player.RED, shieldCharges = 0),
                CheckerPiece(id = 2, row = 3, col = 4, owner = Player.DARK),
                CheckerPiece(id = 3, row = 1, col = 4, owner = Player.DARK),
            ),
            CheckerMove(1, 4, 3, 2, 5, 3, 4, 2),
            mods = phantomMods,
            isMultiJumpContinuation = true,
        )
        assertEquals(1, phantomOut.board.first { it.id == 1 }.shieldCharges)
        assertEquals(1, phantomOut.board.first { it.id == 3 }.frozenTurns)

        // Legion Rising: crowning with spawnPawnOnCrown + spawnPawnOnCaptureEvery spawns a shielded Thorn Mail pawn
        val legionMods = AggregatedModifiers(spawnPawnOnCrown = 1, spawnPawnOnCaptureEvery = 3)
        val legionOut = CheckersEngine.applyMove(
            listOf(CheckerPiece(id = 1, row = 1, col = 0, owner = Player.RED)),
            CheckerMove(1, 1, 0, 0, 1),
            mods = legionMods,
        )
        val summoned = legionOut.board.firstOrNull { it.id != 1 && it.owner == Player.RED }
        assertNotNull("Expected Legion Rising pawn to be summoned", summoned)
        assertTrue(summoned!!.shieldCharges >= 1 && summoned.hasThornMail)
    }

    @Test
    fun analyzeDraftChoice_detectsConflictsAndNewlyUnlockedSynergies() {
        val ossuary = RogueModifierCatalog.getById("aegis_ossuary")!!
        val gargoyle = RogueModifierCatalog.getById("curse_weeping_gargoyle")!!
        val sacAnalysis = ModifierSynergies.analyzeDraftChoice(mapOf(ossuary.id to 1), gargoyle)
        assertTrue(sacAnalysis.hasConflicts)
        assertTrue(SynergyResonance.BLOODFORGED_BASTION in sacAnalysis.newlyUnlockedSynergies)
        assertEquals(ConflictSeverity.CAUTION, sacAnalysis.conflicts.first().severity)

        // Enemy shield buff vs bound enemy shield strip
        val blight = RogueModifierCatalog.getById("blade_blight_strike")!!
        val gambit = RogueModifierCatalog.getById("curse_grim_gambit")!!
        val offsetAnalysis = ModifierSynergies.analyzeDraftChoice(mapOf(blight.id to 1), gambit)
        assertTrue(offsetAnalysis.conflicts.any { it.title == "Offsets Your Ward Strips" && it.severity == ConflictSeverity.COUNTER })

        // Redundant capture interval: stoneform (every 3) after blood_sip (every 2)
        val bloodSip = RogueModifierCatalog.getById("aegis_blood_sip")!!
        val stoneform = RogueModifierCatalog.getById("aegis_stoneform")!!
        val intervalAnalysis = ModifierSynergies.analyzeDraftChoice(mapOf(bloodSip.id to 1), stoneform)
        assertTrue(intervalAnalysis.conflicts.any { it.title == "Redundant Ward Interval" })

        // Capped board columns (5)
        val grandBoard = RogueModifierCatalog.getById("arc_colossus_board")!!
        val capAnalysis = ModifierSynergies.analyzeDraftChoice(mapOf(grandBoard.id to 5), grandBoard)
        assertTrue(capAnalysis.conflicts.any { it.title == "Board Already Max Size" })

        // Capped starting kings (5)
        val royalDecree = RogueModifierCatalog.getById("core_crown")!!
        val kingCapAnalysis = ModifierSynergies.analyzeDraftChoice(mapOf(royalDecree.id to 5), royalDecree)
        assertTrue(kingCapAnalysis.conflicts.any { it.title == "Starting Kings Capped" })

        // Duplicate boolean already owned via combo relic
        val phantomCloak = RogueModifierCatalog.getById("shdw_phantom_cloak")!!
        val backstep = RogueModifierCatalog.getById("core_backstep")!!
        val dupAnalysis = ModifierSynergies.analyzeDraftChoice(mapOf(phantomCloak.id to 1), backstep)
        assertTrue(dupAnalysis.conflicts.any { it.title == "Already Owned" })

        // Early Ascension + multi-jump chain relic warns that crowning stops chains
        val chainLightning = RogueModifierCatalog.getById("blade_chain_lightning")!!
        val earlyAscension = RogueModifierCatalog.getById("roy_short_coronation")!!
        val chainAnalysis = ModifierSynergies.analyzeDraftChoice(mapOf(chainLightning.id to 1), earlyAscension)
        assertTrue(chainAnalysis.conflicts.any { it.title == "Ends Multi-Jump Chains Earlier" })
    }

    @Test
    fun modifierClashFixes_pierceShatterMartyrLevyFrontRowAndIntervalsWorkTogether() {
        // 1. Pierce + Shatter Blast now BOTH trigger instead of skipping Shatter Blast
        val pierceShatter = AggregatedModifiers(pierceShield = true, emberOnShieldBreak = true)
        val psOut = CheckersEngine.applyMove(
            listOf(
                CheckerPiece(id = 1, row = 4, col = 3, owner = Player.RED),
                CheckerPiece(id = 2, row = 3, col = 4, owner = Player.DARK, shieldCharges = 2),
                CheckerPiece(id = 3, row = 2, col = 3, owner = Player.DARK),
            ),
            CheckerMove(1, 4, 3, 2, 5, 3, 4, 2),
            mods = pierceShatter,
        )
        assertTrue("Pierced shielded target should be slain", psOut.board.none { it.id == 2 })
        assertTrue("Shatter Blast should also fire on pierced ward", psOut.board.none { it.id == 3 })

        // 2. Martyr's Banner triggers when a RED attacker dies to enemy Thorn Mail
        val martyrMods = AggregatedModifiers(martyrExplode = true)
        val mOut = CheckersEngine.applyMove(
            listOf(
                CheckerPiece(id = 1, row = 4, col = 3, owner = Player.RED, shieldCharges = 0),
                CheckerPiece(id = 2, row = 3, col = 4, owner = Player.DARK, hasThornMail = true),
                CheckerPiece(id = 3, row = 2, col = 4, owner = Player.DARK),
            ),
            CheckerMove(1, 4, 3, 2, 5, 3, 4, 2),
            mods = martyrMods,
        )
        assertTrue("RED attacker should die to thorns", mOut.board.none { it.id == 1 })
        assertTrue("Martyr blast should slay adjacent foe on thorn death", mOut.board.none { it.id == 3 })

        // 3. Royal Levy triggers crown buffs (shieldOnCrown, thornOnCrown, burnEnemyOnCrown)
        val levyMods = AggregatedModifiers(
            crownOnKingSlay = true,
            shieldOnCrown = 2,
            thornOnCrown = true,
            burnEnemyOnCrown = 1,
        )
        val lOut = CheckersEngine.applyMove(
            listOf(
                CheckerPiece(id = 1, row = 4, col = 3, owner = Player.RED, isKing = true),
                CheckerPiece(id = 2, row = 3, col = 4, owner = Player.DARK, isKing = true),
                CheckerPiece(id = 3, row = 2, col = 1, owner = Player.RED),
                CheckerPiece(id = 4, row = 1, col = 2, owner = Player.DARK),
            ),
            CheckerMove(1, 4, 3, 2, 5, 3, 4, 2),
            mods = levyMods,
        )
        val promoted = lOut.board.first { it.id == 3 }
        assertTrue("Royal Levy should crown pawn", promoted.isKing)
        assertEquals(2, promoted.shieldCharges)
        assertTrue(promoted.hasThornMail)
        assertTrue("Royal Levy should trigger burnEnemyOnCrown smite", lOut.crownSmiteCount >= 1)

        // 4. Sanctified Plate (shieldFrontRow) also shields extraPawns on row size - 4
        val frontMods = AggregatedModifiers(shieldFrontRow = true, extraPawns = 2)
        val frontBoard = CheckersEngine.createInitialBoard(GameMode.ROGUELIKE, floor = 2, mods = frontMods)
        val bonusFront = frontBoard.filter { it.owner == Player.RED && it.row == CheckersEngine.BOARD_SIZE - 4 }
        assertEquals(2, bonusFront.size)
        assertTrue("Extra forward pawns should also receive Sanctified Plate", bonusFront.all { it.shieldCharges >= 1 })

        // 5. Stacking capture-interval modifiers grants bonus ward / bonus summoned pawn instead of wasting the pick
        val intervalMods = AggregatedModifiers.from(
            mapOf("aegis_blood_sip" to 1, "aegis_stoneform" to 1, "arc_necromancy" to 1, "arc_dark_legion" to 1),
        )
        assertEquals(2, intervalMods.shieldOnCaptureEvery)
        assertEquals(1, intervalMods.extraShieldIntervalStacks)
        assertEquals(2, intervalMods.spawnPawnOnCaptureEvery)
        assertEquals(1, intervalMods.extraSummonIntervalStacks)
    }

    @Test
    fun backlineAssassin_spawnsInEnemyBacklineCapturesAcrossColorsAndAwakensNightblade() {
        val active = mapOf(
            "shdw_backline_assassin" to 1,
            "roy_chess_knight" to 1,
            "blade_shadow_gambit" to 1,
        )
        val mods = AggregatedModifiers.from(active)
        val synergies = ModifierSynergies.activeResonances(active, mods)
        assertTrue(SynergyResonance.NIGHTBLADE_VANGUARD in synergies)

        val board = CheckersEngine.createInitialBoard(GameMode.ROGUELIKE, floor = 10, mods = mods)
        val assassins = board.filter { it.owner == Player.RED && it.chessType == ChessPieceType.ASSASSIN }
        assertEquals(2, assassins.size)
        assertTrue("Assassins must spawn in enemy backline rows 0..1 on light squares", assassins.all { it.row in 0..1 && !CheckersEngine.isDarkSquare(it.row, it.col) })
        assertTrue("Nightblade Assassins must start shielded, thorned, and unfrozen", assassins.all { it.shieldCharges >= 2 && it.hasThornMail && it.frozenTurns == 0 })

        // Verify no square overlap
        val coords = board.map { it.row to it.col }
        assertEquals(coords.size, coords.toSet().size)

        // Verify AI safely handles Assassins on board
        val aiMove = CheckersAi.chooseMove(board, Player.DARK, GameMode.ROGUELIKE, floor = 10, mods = mods)
        assertNotNull("AI should produce a legal move with Assassins present", aiMove)

        // Verify Assassin can ambush-jump an adjacent dark-square enemy across colors & trigger Nightblade Vanguard blast
        val assassin = CheckerPiece(id = 1, row = 0, col = 2, owner = Player.RED, chessType = ChessPieceType.ASSASSIN, shieldCharges = 2)
        val darkVictim = CheckerPiece(id = 2, row = 1, col = 2, owner = Player.DARK)
        val darkAdj = CheckerPiece(id = 3, row = 2, col = 3, owner = Player.DARK)
        val legal = CheckersEngine.getLegalMoves(listOf(assassin, darkVictim, darkAdj), Player.RED)
        val jump = legal.firstOrNull { it.capturedPieceId == 2 }
        assertNotNull("Assassin should jump orthogonal dark-square enemy", jump)

        val out = CheckersEngine.applyMove(listOf(assassin, darkVictim, darkAdj), jump!!, mods = mods)
        assertTrue(out.board.none { it.id == 2 })
        assertTrue("Nightblade Vanguard should blast adjacent foe", out.board.none { it.id == 3 })
        assertTrue("Crimson Ambush eliteCaptureSmite should trigger", out.crownSmiteCount >= 1)
    }
}
