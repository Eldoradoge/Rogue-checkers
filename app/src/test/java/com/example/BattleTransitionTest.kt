package com.example

import com.example.game.AggregatedModifiers
import com.example.game.BattleTransitionFactory
import com.example.game.BattleTransitionKind
import com.example.game.CheckerMove
import com.example.game.CheckerPiece
import com.example.game.CheckersEngine
import com.example.game.ChessPieceType
import com.example.game.Player
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BattleTransitionTest {

    @Test
    fun captureTransitions_classifyPlayerAndEnemyCaptures() {
        val red = CheckerPiece(id = 1, row = 4, col = 3, owner = Player.RED, chessType = ChessPieceType.KNIGHT)
        val dark = CheckerPiece(id = 2, row = 3, col = 4, owner = Player.DARK)
        val playerOut = CheckersEngine.applyMove(
            listOf(red, dark),
            CheckerMove(1, 4, 3, 2, 5, 3, 4, 2),
        )
        val playerEvt = BattleTransitionFactory.fromMoveOutcome(
            attacker = red,
            defender = dark,
            outcome = playerOut,
            floor = 5,
            comboCount = 1,
            isMultiJumpContinuation = false,
        )
        assertNotNull(playerEvt)
        assertEquals(BattleTransitionKind.PLAYER_CAPTURE, playerEvt!!.kind)
        assertEquals("LANCER STRIKE!", playerEvt.headline)

        val darkAtt = CheckerPiece(id = 10, row = 2, col = 3, owner = Player.DARK, isKing = true)
        val redDef = CheckerPiece(id = 11, row = 3, col = 4, owner = Player.RED, isKing = true)
        val enemyOut = CheckersEngine.applyMove(
            listOf(darkAtt, redDef),
            CheckerMove(10, 2, 3, 4, 5, 3, 4, 11),
        )
        val enemyEvt = BattleTransitionFactory.fromMoveOutcome(
            attacker = darkAtt,
            defender = redDef,
            outcome = enemyOut,
            floor = 10,
            comboCount = 0,
            isMultiJumpContinuation = false,
        )
        assertNotNull(enemyEvt)
        assertEquals(BattleTransitionKind.ENEMY_CAPTURE, enemyEvt!!.kind)
        assertTrue(enemyEvt.isBossFloor)
    }

    @Test
    fun defendedTransitions_coverPlayerWardHoldAndEnemyCarapace() {
        // Player defended with Frost Ward
        val darkAtt = CheckerPiece(id = 1, row = 2, col = 3, owner = Player.DARK)
        val redShielded = CheckerPiece(id = 2, row = 3, col = 4, owner = Player.RED, shieldCharges = 2)
        val frostDefOut = CheckersEngine.applyMove(
            listOf(darkAtt, redShielded),
            CheckerMove(1, 2, 3, 4, 5, 3, 4, 2),
            mods = AggregatedModifiers(freezeOnShieldBreak = true),
        )
        val frostEvt = BattleTransitionFactory.fromMoveOutcome(
            attacker = darkAtt,
            defender = redShielded,
            outcome = frostDefOut,
            floor = 4,
            comboCount = 0,
            isMultiJumpContinuation = false,
        )
        assertNotNull(frostEvt)
        assertEquals(BattleTransitionKind.PLAYER_DEFENDED, frostEvt!!.kind)
        assertEquals("GLACIAL WARD!", frostEvt.headline)
        assertEquals(2, frostEvt.defenderShieldsBefore)
        assertEquals(1, frostEvt.defenderShieldsAfter)
        assertTrue(frostEvt.isDefendedBattle)

        // Enemy Carapace resists Pierce by losing 2 wards
        val redAtt = CheckerPiece(id = 3, row = 4, col = 3, owner = Player.RED, isKing = true)
        val bossKing = CheckerPiece(id = 4, row = 3, col = 4, owner = Player.DARK, isKing = true, shieldCharges = 3)
        val carapaceOut = CheckersEngine.applyMove(
            listOf(redAtt, bossKing),
            CheckerMove(3, 4, 3, 2, 5, 3, 4, 4),
            mods = AggregatedModifiers(pierceShield = true),
            floor = 55,
        )
        val carapaceEvt = BattleTransitionFactory.fromMoveOutcome(
            attacker = redAtt,
            defender = bossKing,
            outcome = carapaceOut,
            floor = 55,
            comboCount = 1,
            isMultiJumpContinuation = false,
        )
        assertNotNull(carapaceEvt)
        assertEquals(BattleTransitionKind.ENEMY_DEFENDED, carapaceEvt!!.kind)
        assertEquals("CARAPACE -2!", carapaceEvt.headline)
        assertEquals(1, carapaceEvt.defenderShieldsAfter)
    }

    @Test
    fun pierceBreakAndThornCounter_triggerDistinctTransitions() {
        // Pierce Break with Eclipse synergy
        val red = CheckerPiece(id = 1, row = 4, col = 3, owner = Player.RED)
        val shieldedDark = CheckerPiece(id = 2, row = 3, col = 4, owner = Player.DARK, shieldCharges = 2)
        val adjDark = CheckerPiece(id = 3, row = 2, col = 3, owner = Player.DARK)
        val pierceOut = CheckersEngine.applyMove(
            listOf(red, shieldedDark, adjDark),
            CheckerMove(1, 4, 3, 2, 5, 3, 4, 2),
            mods = AggregatedModifiers(pierceShield = true, vampireStealShield = true),
        )
        val pierceEvt = BattleTransitionFactory.fromMoveOutcome(
            attacker = red,
            defender = shieldedDark,
            outcome = pierceOut,
            floor = 8,
            comboCount = 2,
            isMultiJumpContinuation = false,
        )
        assertNotNull(pierceEvt)
        assertEquals(BattleTransitionKind.PIERCE_BREAK, pierceEvt!!.kind)
        assertEquals("PIERCE BREAK!", pierceEvt.headline)
        assertEquals("ECLIPSE!", pierceEvt.synergyCallout)

        // Thorn Mail Counter-Strike
        val dark = CheckerPiece(id = 10, row = 2, col = 3, owner = Player.DARK)
        val thornRed = CheckerPiece(id = 11, row = 3, col = 4, owner = Player.RED, hasThornMail = true)
        val thornOut = CheckersEngine.applyMove(
            listOf(dark, thornRed),
            CheckerMove(10, 2, 3, 4, 5, 3, 4, 11),
        )
        val thornEvt = BattleTransitionFactory.fromMoveOutcome(
            attacker = dark,
            defender = thornRed,
            outcome = thornOut,
            floor = 6,
            comboCount = 0,
            isMultiJumpContinuation = false,
        )
        assertNotNull(thornEvt)
        assertEquals(BattleTransitionKind.THORN_COUNTER, thornEvt!!.kind)
        assertEquals("THORN COUNTER!", thornEvt.headline)
    }

    @Test
    fun nonCombatMove_returnsNullTransition() {
        val red = CheckerPiece(id = 1, row = 5, col = 2, owner = Player.RED)
        val dark = CheckerPiece(id = 2, row = 2, col = 5, owner = Player.DARK)
        val stepOut = CheckersEngine.applyMove(
            listOf(red, dark),
            CheckerMove(1, 5, 2, 4, 3),
        )
        assertNull(
            BattleTransitionFactory.fromMoveOutcome(
                attacker = red,
                defender = dark,
                outcome = stepOut,
                floor = 1,
                comboCount = 0,
                isMultiJumpContinuation = false,
            ),
        )
    }
}
