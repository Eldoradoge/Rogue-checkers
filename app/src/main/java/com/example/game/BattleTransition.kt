package com.example.game

/**
 * High-impact anime RPG battle transition archetypes triggered during Roguelike captures,
 * ward-defended clashes, armor-pierce breakthroughs, and Thorn Mail retaliations.
 */
enum class BattleTransitionKind(val badge: String) {
    PLAYER_CAPTURE("CAPTURE"),
    ENEMY_CAPTURE("AMBUSH"),
    PLAYER_DEFENDED("WARD HELD"),
    ENEMY_DEFENDED("BLOCKED"),
    PIERCE_BREAK("PIERCE BREAK"),
    THORN_COUNTER("THORN COUNTER"),
}

data class BattleTransitionEvent(
    val kind: BattleTransitionKind,
    val headline: String,
    val subline: String,
    val attackerOwner: Player,
    val attackerIsKing: Boolean,
    val attackerChessType: ChessPieceType,
    val defenderIsKing: Boolean,
    val defenderChessType: ChessPieceType,
    val defenderShieldsBefore: Int,
    val defenderShieldsAfter: Int,
    val defenderHasThorn: Boolean,
    val comboCount: Int = 0,
    val synergyCallout: String? = null,
    val banterLine: String? = null,
    val floor: Int = 1,
    val isBossFloor: Boolean = false,
    val durationMs: Long = 740L,
    val id: Long = System.nanoTime(),
) {
    val isPlayerAttacking: Boolean get() = attackerOwner == Player.RED
    val isDefendedBattle: Boolean
        get() = kind == BattleTransitionKind.PLAYER_DEFENDED || kind == BattleTransitionKind.ENEMY_DEFENDED
}

object BattleTransitionFactory {

    private val synergyLabels = listOf(
        "ECLIPSE!",
        "GLACIAL!",
        "INFERNO!",
        "BRAMBLE!",
        "PHANTOM!",
        "TEMPEST!",
        "DISPEL!",
        "CARAPACE -2!",
        "FROZEN!",
        "STOLEN!",
        "NIGHTBLADE!",
        "SHATTER!",
        "AMBUSH!",
    )

    fun pieceTitle(isKing: Boolean, chessType: ChessPieceType): String = when (chessType) {
        ChessPieceType.KNIGHT -> "Knight"
        ChessPieceType.ROOK -> "Rook"
        ChessPieceType.ASSASSIN -> "Assassin"
        ChessPieceType.NONE -> if (isKing) "Regent" else "Pawn"
    }

    /**
     * Builds a dramatic anime battle transition event for a Roguelike capture or defended clash,
     * or returns null when the move was a quiet non-combat step.
     */
    fun fromMoveOutcome(
        attacker: CheckerPiece,
        defender: CheckerPiece,
        outcome: MoveOutcome,
        floor: Int,
        comboCount: Int,
        isMultiJumpContinuation: Boolean,
        banterLine: String? = null,
    ): BattleTransitionEvent? {
        if (!outcome.wasCapture && !outcome.shieldBlocked && !outcome.thornTriggered) {
            return null
        }

        val effectLabels = outcome.effects.mapNotNull { it.label }
        val pierceBypassed = effectLabels.contains("PIERCE!")
        val carapaceCracked = effectLabels.contains("CARAPACE -2!")
        val frostWardTriggered = defender.owner == Player.RED && outcome.shieldBlocked && outcome.frozenCount > 0
        val tempestTriggered = effectLabels.contains("TEMPEST!")
        val dispelTriggered = effectLabels.contains("DISPEL!")
        val synergyCallout = synergyLabels.firstOrNull { it in effectLabels }
        val isBoss = CheckersEngine.isBossFloor(floor)

        val defenderAfter = outcome.board.firstOrNull { it.id == defender.id }?.shieldCharges ?: 0

        val kind = when {
            outcome.thornTriggered -> BattleTransitionKind.THORN_COUNTER
            outcome.shieldBlocked && defender.owner == Player.RED -> BattleTransitionKind.PLAYER_DEFENDED
            outcome.shieldBlocked && defender.owner == Player.DARK -> BattleTransitionKind.ENEMY_DEFENDED
            pierceBypassed -> BattleTransitionKind.PIERCE_BREAK
            attacker.owner == Player.RED -> BattleTransitionKind.PLAYER_CAPTURE
            else -> BattleTransitionKind.ENEMY_CAPTURE
        }

        val attackerName = pieceTitle(attacker.isKing, attacker.chessType)
        val defenderName = pieceTitle(defender.isKing, defender.chessType)

        val headline = when (kind) {
            BattleTransitionKind.PLAYER_DEFENDED -> when {
                tempestTriggered -> "TEMPEST GUARD!"
                frostWardTriggered -> "GLACIAL WARD!"
                else -> "WARD HELD!"
            }
            BattleTransitionKind.ENEMY_DEFENDED -> when {
                carapaceCracked -> "CARAPACE -2!"
                dispelTriggered -> "DISPEL BREAK!"
                else -> "BLOCKED!"
            }
            BattleTransitionKind.PIERCE_BREAK -> "PIERCE BREAK!"
            BattleTransitionKind.THORN_COUNTER -> if (defender.owner == Player.RED) "THORN COUNTER!" else "THORNS STRUCK!"
            BattleTransitionKind.PLAYER_CAPTURE -> when {
                outcome.crowned -> "ROYAL EXECUTION!"
                outcome.emberKills > 0 -> "PYRE SLASH!"
                outcome.enemyCapturedCount >= 2 || isMultiJumpContinuation -> "CHAIN SLASH!"
                comboCount >= 5 -> "RAMPAGE ×$comboCount!"
                comboCount >= 2 -> "COMBO ×$comboCount!"
                attacker.chessType == ChessPieceType.KNIGHT -> "LANCER STRIKE!"
                attacker.chessType == ChessPieceType.ROOK -> "CITADEL CRUSH!"
                attacker.chessType == ChessPieceType.ASSASSIN -> "BACKLINE AMBUSH!"
                defender.isKing -> "REGICIDE!"
                else -> "CRIMSON SLASH!"
            }
            BattleTransitionKind.ENEMY_CAPTURE -> when {
                outcome.crowned -> "RIVAL CROWN!"
                isBoss -> "BOSS AMBUSH!"
                attacker.chessType == ChessPieceType.KNIGHT -> "SHADOW CHARGE!"
                attacker.chessType == ChessPieceType.ROOK -> "IRON BREACH!"
                attacker.chessType == ChessPieceType.ASSASSIN -> "SILENT STRIKE!"
                defender.isKing -> "FALL OF REGENT!"
                else -> "DARK AMBUSH!"
            }
        }

        val subline = when (kind) {
            BattleTransitionKind.PLAYER_DEFENDED -> buildString {
                append("$defenderName ward ${defender.shieldCharges}→$defenderAfter")
                if (frostWardTriggered) append(" • Attacker Frozen")
                else if (tempestTriggered) append(" • Blast Fired")
            }
            BattleTransitionKind.ENEMY_DEFENDED -> buildString {
                append("$defenderName ward ${defender.shieldCharges}→$defenderAfter")
                if (carapaceCracked) append(" • Boss Carapace")
                else if (dispelTriggered) append(" • Crown Dispelled")
                else if (outcome.emberKills > 0) append(" • Pyre Shatter")
            }
            BattleTransitionKind.PIERCE_BREAK -> buildString {
                append("$attackerName pierced ${defender.shieldCharges} ward(s)")
                if (outcome.emberKills > 0) append(" • +${outcome.emberKills} Blast")
            }
            BattleTransitionKind.THORN_COUNTER -> {
                if (defender.owner == Player.RED) "$defenderName spikes struck the $attackerName!"
                else "Enemy Thorn Mail hit your $attackerName!"
            }
            BattleTransitionKind.PLAYER_CAPTURE -> buildString {
                append("$attackerName vs $defenderName")
                if (outcome.emberKills > 0) append(" • +${outcome.emberKills} Pyre")
                if (outcome.frozenCount > 0) append(" • ${outcome.frozenCount} Frozen")
                if (outcome.crowned) append(" • Crowned")
                else if (outcome.multiJumpAvailable) append(" • Jump Again")
            }
            BattleTransitionKind.ENEMY_CAPTURE -> buildString {
                append("Foe $attackerName took $defenderName")
                if (outcome.revivedCount > 0) append(" • Soul Revive!")
            }
        }

        val isHighImpact = kind == BattleTransitionKind.PIERCE_BREAK ||
            kind == BattleTransitionKind.THORN_COUNTER ||
            outcome.emberKills > 0 ||
            outcome.enemyCapturedCount >= 2 ||
            comboCount >= 3 ||
            outcome.crowned ||
            (isBoss && (defender.isKing || attacker.isKing)) ||
            synergyCallout != null

        val durationMs = if (isHighImpact) 860L else 700L

        return BattleTransitionEvent(
            kind = kind,
            headline = headline,
            subline = subline,
            attackerOwner = attacker.owner,
            attackerIsKing = attacker.isKing,
            attackerChessType = attacker.chessType,
            defenderIsKing = defender.isKing,
            defenderChessType = defender.chessType,
            defenderShieldsBefore = defender.shieldCharges,
            defenderShieldsAfter = defenderAfter,
            defenderHasThorn = defender.hasThornMail,
            comboCount = comboCount,
            synergyCallout = synergyCallout,
            banterLine = banterLine,
            floor = floor,
            isBossFloor = isBoss,
            durationMs = durationMs,
        )
    }
}
