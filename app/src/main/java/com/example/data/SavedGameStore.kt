package com.example.data

import android.content.Context
import androidx.core.content.edit
import com.example.game.ActiveEncounter
import com.example.game.BossGimmickState
import com.example.game.BossGimmickType
import com.example.game.CheckerPiece
import com.example.game.CheckersEngine
import com.example.game.ChessPieceType
import com.example.game.EncounterType
import com.example.game.ForgeActionKind
import com.example.game.ForgeActionOption
import com.example.game.GameMode
import com.example.game.MerchantOffer
import com.example.game.MerchantOfferKind
import com.example.game.Player
import com.example.game.RogueRealm
import com.example.game.RouteForkOption
import com.example.game.ShrinePactOption
import com.example.game.SpecialTile
import com.example.game.SpecialTileType
import com.example.game.SquarePos
import com.example.game.TemporaryPact
import com.example.ui.BoardSnapshot
import org.json.JSONArray
import org.json.JSONObject

data class SavedGameSnapshot(
    val mode: GameMode,
    val isUpgradeDraft: Boolean,
    val board: List<CheckerPiece>,
    val turn: Player,
    val forcedPieceId: Int?,
    val lastMoveFrom: SquarePos?,
    val lastMoveTo: SquarePos?,
    val floor: Int,
    val runScore: Int,
    val matchScore: Int,
    val capturesThisMatch: Int,
    val runTotalCaptures: Int,
    val runCoinsEarned: Int,
    val noProgressPlies: Int,
    val activeModifiers: Map<String, Int>,
    val upgradeDraftOptionIds: List<String>,
    val draftRerollsRemaining: Int,
    val revivesRemaining: Int,
    val totalPlayerCapturesForHeal: Int,
    val captureCombo: Int = 0,
    val bestCaptureCombo: Int = 0,
    val paidRerollsThisFloor: Int = 0,
    val winStreak: Int = 0,
    val matchComboScore: Int = 0,
    val matchComboCoins: Int = 0,
    val undoStack: List<BoardSnapshot>,
    val savedAtMillis: Long,
    val boardSize: Int = CheckersEngine.BOARD_SIZE,
    val bossModifiers: Map<String, Int> = emptyMap(),
    val darkCaptureCombo: Int = 0,
    val darkBestCaptureCombo: Int = 0,
    val activeComboOwner: Player? = null,
    val aiDifficulty: GameMode = GameMode.AI_MEDIUM,
    val bossWave: Int = 1,
    val totalBossWaves: Int = 1,
    val wave1MatchScore: Int = 0,
    val wave1CoinsEarned: Int = 0,
    val wave1Captures: Int = 0,
    val specialTiles: List<SpecialTile> = emptyList(),
    val bossGimmickState: BossGimmickState = BossGimmickState(),
    val temporaryPacts: List<TemporaryPact> = emptyList(),
    val activeEncounter: ActiveEncounter? = null,
    val startingArmyWardBonus: Int = 0,
    val startingArmyThornBonus: Boolean = false,
    val extraDraftRerollTokens: Int = 0,
) {
    val redCount: Int get() = board.count { it.owner == Player.RED }
    val darkCount: Int get() = board.count { it.owner == Player.DARK }
    val modifierCount: Int get() = activeModifiers.values.sum()

    fun summaryText(): String = when {
        mode == GameMode.ROGUELIKE && activeEncounter != null ->
            "Floor $floor cleared • ${activeEncounter.title}"
        mode == GameMode.ROGUELIKE && isUpgradeDraft ->
            "Floor $floor cleared • Pick next relic • $modifierCount bound"
        mode == GameMode.ROGUELIKE -> {
            val turnLabel = if (turn == Player.RED) "Your turn" else "Enemy turn"
            val ascBadge = com.example.game.RoguelikeScaling.forFloor(floor).shortBadge
            val ascTag = if (ascBadge.isNotEmpty()) " $ascBadge" else ""
            val bossTag = if (CheckersEngine.isBossFloor(floor)) " BOSS" else ""
            val waveTag = if (totalBossWaves > 1) " W$bossWave/$totalBossWaves" else ""
            val sizeTag = if (boardSize > CheckersEngine.BOARD_SIZE) " • ${boardSize}×${boardSize}" else ""
            val diffLabel = when (aiDifficulty) {
                GameMode.AI_EASY -> "Novice"
                GameMode.AI_HARD -> "Inquisitor"
                else -> "Knight"
            }
            "Floor $floor$ascTag$bossTag$waveTag$sizeTag • $diffLabel • $turnLabel"
        }
        mode == GameMode.LOCAL_PVP -> {
            val turnLabel = if (turn == Player.RED) "Crimson's turn" else "Dark's turn"
            "$turnLabel • $redCount vs $darkCount pieces"
        }
        else -> {
            val turnLabel = if (turn == Player.RED) "Your turn" else "Computer turn"
            "$turnLabel • $redCount vs $darkCount pieces"
        }
    }
}

/**
 * Local JSON-backed persistence storing one independent in-progress game slot
 * per GameMode on this device. Works offline and survives restarts.
 */
class SavedGameStore(
    context: Context,
    private val userId: String,
) {
    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private fun keyFor(mode: GameMode): String = "save_${userId}_${mode.apiKey}"

    fun save(snapshot: SavedGameSnapshot) {
        val json = encodeSnapshot(snapshot)
        prefs.edit(commit = true) { putString(keyFor(snapshot.mode), json.toString()) }
    }

    fun load(mode: GameMode): SavedGameSnapshot? {
        val primaryKey = keyFor(mode)
        val raw = prefs.getString(primaryKey, null)
        if (raw != null) {
            val decoded = runCatching { decodeSnapshot(JSONObject(raw)) }
                .onFailure { err ->
                    android.util.Log.w(TAG, "Failed decoding saved game for ${mode.apiKey}: ${err.message}")
                }
                .getOrNull()
            if (decoded != null) return decoded
        }

        // Fallback: locate the newest valid save for this mode created under a different userId prefix.
        val suffix = "_${mode.apiKey}"
        var bestFallback: SavedGameSnapshot? = null
        var bestKey: String? = null
        for ((key, value) in prefs.all) {
            if (!key.startsWith("save_") || !key.endsWith(suffix) || key == primaryKey) continue
            val candidateRaw = value as? String ?: continue
            val candidate = runCatching { decodeSnapshot(JSONObject(candidateRaw)) }
                .onFailure { err ->
                    android.util.Log.w(TAG, "Failed decoding fallback save '$key': ${err.message}")
                }
                .getOrNull() ?: continue
            if (bestFallback == null || candidate.savedAtMillis > bestFallback.savedAtMillis) {
                bestFallback = candidate
                bestKey = key
            }
        }
        if (bestFallback != null && bestKey != null) {
            android.util.Log.i(TAG, "Recovered saved ${mode.apiKey} game from legacy key '$bestKey'.")
            val migratedJson = encodeSnapshot(bestFallback).toString()
            prefs.edit(commit = true) { putString(primaryKey, migratedJson) }
        }
        return bestFallback
    }

    fun loadAll(): Map<GameMode, SavedGameSnapshot> {
        val result = mutableMapOf<GameMode, SavedGameSnapshot>()
        for (mode in GameMode.entries) {
            load(mode)?.let { result[mode] = it }
        }
        return result
    }

    fun clear(mode: GameMode) {
        val suffix = "_${mode.apiKey}"
        prefs.edit(commit = true) {
            remove(keyFor(mode))
            prefs.all.keys
                .filter { it.startsWith("save_") && it.endsWith(suffix) }
                .forEach { remove(it) }
        }
    }

    fun clearAll() {
        prefs.edit(commit = true) {
            prefs.all.keys
                .filter { it.startsWith("save_") }
                .forEach { remove(it) }
        }
    }

    private fun encodeSnapshot(snap: SavedGameSnapshot): JSONObject = JSONObject().apply {
        put("mode", snap.mode.apiKey)
        put("isUpgradeDraft", snap.isUpgradeDraft)
        put("board", encodeBoard(snap.board))
        put("turn", snap.turn.name)
        if (snap.forcedPieceId != null) put("forcedPieceId", snap.forcedPieceId)
        snap.lastMoveFrom?.let { put("lastMoveFrom", encodePos(it)) }
        snap.lastMoveTo?.let { put("lastMoveTo", encodePos(it)) }
        put("floor", snap.floor)
        put("runScore", snap.runScore)
        put("matchScore", snap.matchScore)
        put("capturesThisMatch", snap.capturesThisMatch)
        put("runTotalCaptures", snap.runTotalCaptures)
        put("runCoinsEarned", snap.runCoinsEarned)
        put("noProgressPlies", snap.noProgressPlies)
        put(
            "activeModifiers",
            JSONObject().apply {
                snap.activeModifiers.forEach { (id, count) -> put(id, count) }
            },
        )
        put("upgradeDraftOptionIds", JSONArray(snap.upgradeDraftOptionIds))
        put("draftRerollsRemaining", snap.draftRerollsRemaining)
        put("revivesRemaining", snap.revivesRemaining)
        put("totalPlayerCapturesForHeal", snap.totalPlayerCapturesForHeal)
        put("captureCombo", snap.captureCombo)
        put("bestCaptureCombo", snap.bestCaptureCombo)
        put("darkCaptureCombo", snap.darkCaptureCombo)
        put("darkBestCaptureCombo", snap.darkBestCaptureCombo)
        snap.activeComboOwner?.let { put("activeComboOwner", it.name) }
        put("paidRerollsThisFloor", snap.paidRerollsThisFloor)
        put("winStreak", snap.winStreak)
        put("matchComboScore", snap.matchComboScore)
        put("matchComboCoins", snap.matchComboCoins)
        put(
            "undoStack",
            JSONArray().apply {
                snap.undoStack.forEach { entry ->
                    put(
                        JSONObject().apply {
                            put("board", encodeBoard(entry.board))
                            put("turn", entry.turn.name)
                            if (entry.forcedPieceId != null) put("forcedPieceId", entry.forcedPieceId)
                            put("matchScore", entry.matchScore)
                            put("captures", entry.captures)
                            put("noProgressPlies", entry.noProgressPlies)
                        },
                    )
                }
            },
        )
        put("savedAtMillis", snap.savedAtMillis)
        put("boardSize", snap.boardSize)
        put("aiDifficulty", snap.aiDifficulty.apiKey)
        put("bossWave", snap.bossWave)
        put("totalBossWaves", snap.totalBossWaves)
        put("wave1MatchScore", snap.wave1MatchScore)
        put("wave1CoinsEarned", snap.wave1CoinsEarned)
        put("wave1Captures", snap.wave1Captures)
        if (snap.bossModifiers.isNotEmpty()) {
            put(
                "bossModifiers",
                JSONObject().apply {
                    snap.bossModifiers.forEach { (id, count) -> put(id, count) }
                },
            )
        }
        if (snap.specialTiles.isNotEmpty()) put("specialTiles", encodeSpecialTiles(snap.specialTiles))
        if (snap.bossGimmickState.activeGimmick != BossGimmickType.NONE) {
            put("bossGimmickState", encodeBossGimmick(snap.bossGimmickState))
        }
        if (snap.temporaryPacts.isNotEmpty()) put("temporaryPacts", encodePacts(snap.temporaryPacts))
        snap.activeEncounter?.let { put("activeEncounter", encodeEncounter(it)) }
        if (snap.startingArmyWardBonus > 0) put("startingArmyWardBonus", snap.startingArmyWardBonus)
        if (snap.startingArmyThornBonus) put("startingArmyThornBonus", true)
        if (snap.extraDraftRerollTokens > 0) put("extraDraftRerollTokens", snap.extraDraftRerollTokens)
    }

    private fun decodeSnapshot(obj: JSONObject): SavedGameSnapshot? {
        val modeKey = obj.optString("mode")
        val mode = GameMode.entries.firstOrNull { it.apiKey == modeKey } ?: return null
        val board = decodeBoard(obj.optJSONArray("board") ?: JSONArray())
        val isUpgradeDraft = obj.optBoolean("isUpgradeDraft", false)
        val activeEncounter = obj.optJSONObject("activeEncounter")?.let(::decodeEncounter)
        if (!isUpgradeDraft && activeEncounter == null && board.isEmpty()) return null

        val turn = if (obj.optString("turn") == Player.DARK.name) Player.DARK else Player.RED
        val forcedPieceId = if (obj.has("forcedPieceId")) obj.optInt("forcedPieceId") else null
        val lastMoveFrom = obj.optJSONObject("lastMoveFrom")?.let(::decodePos)
        val lastMoveTo = obj.optJSONObject("lastMoveTo")?.let(::decodePos)

        val modMap = mutableMapOf<String, Int>()
        val modObj = obj.optJSONObject("activeModifiers")
        if (modObj != null) {
            val keys = modObj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val v = modObj.optInt(k, 0)
                if (v > 0) modMap[k] = v
            }
        }

        val draftIds = mutableListOf<String>()
        val draftArr = obj.optJSONArray("upgradeDraftOptionIds")
        if (draftArr != null) {
            for (i in 0 until draftArr.length()) {
                val id = draftArr.optString(i)
                if (id.isNotBlank()) draftIds += id
            }
        }

        val undoList = mutableListOf<BoardSnapshot>()
        val undoArr = obj.optJSONArray("undoStack")
        if (undoArr != null) {
            for (i in 0 until undoArr.length()) {
                val uObj = undoArr.optJSONObject(i) ?: continue
                undoList += BoardSnapshot(
                    board = decodeBoard(uObj.optJSONArray("board") ?: JSONArray()),
                    turn = if (uObj.optString("turn") == Player.DARK.name) Player.DARK else Player.RED,
                    forcedPieceId = if (uObj.has("forcedPieceId")) uObj.optInt("forcedPieceId") else null,
                    matchScore = uObj.optInt("matchScore", 0),
                    captures = uObj.optInt("captures", 0),
                    noProgressPlies = uObj.optInt("noProgressPlies", 0),
                )
            }
        }

        val bossModMap = mutableMapOf<String, Int>()
        val bossModObj = obj.optJSONObject("bossModifiers")
        if (bossModObj != null) {
            val keys = bossModObj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val v = bossModObj.optInt(k, 0)
                if (v > 0) bossModMap[k] = v
            }
        }

        return SavedGameSnapshot(
            mode = mode,
            isUpgradeDraft = isUpgradeDraft,
            board = board,
            turn = turn,
            forcedPieceId = forcedPieceId,
            lastMoveFrom = lastMoveFrom,
            lastMoveTo = lastMoveTo,
            floor = obj.optInt("floor", if (mode == GameMode.ROGUELIKE) 1 else 0),
            runScore = obj.optInt("runScore", 0),
            matchScore = obj.optInt("matchScore", 0),
            capturesThisMatch = obj.optInt("capturesThisMatch", 0),
            runTotalCaptures = obj.optInt("runTotalCaptures", 0),
            runCoinsEarned = obj.optInt("runCoinsEarned", 0),
            noProgressPlies = obj.optInt("noProgressPlies", 0),
            activeModifiers = modMap,
            upgradeDraftOptionIds = draftIds,
            draftRerollsRemaining = obj.optInt("draftRerollsRemaining", 1),
            revivesRemaining = obj.optInt("revivesRemaining", 0),
            totalPlayerCapturesForHeal = obj.optInt("totalPlayerCapturesForHeal", 0),
            captureCombo = obj.optInt("captureCombo", 0),
            bestCaptureCombo = obj.optInt("bestCaptureCombo", 0),
            paidRerollsThisFloor = obj.optInt("paidRerollsThisFloor", 0),
            winStreak = obj.optInt("winStreak", 0),
            matchComboScore = obj.optInt("matchComboScore", 0),
            matchComboCoins = obj.optInt("matchComboCoins", 0),
            undoStack = undoList,
            savedAtMillis = obj.optLong("savedAtMillis", 0L),
            boardSize = obj.optInt("boardSize", CheckersEngine.BOARD_SIZE)
                .coerceIn(CheckersEngine.BOARD_SIZE, CheckersEngine.MAX_BOARD_SIZE),
            bossModifiers = bossModMap,
            darkCaptureCombo = obj.optInt("darkCaptureCombo", 0),
            darkBestCaptureCombo = obj.optInt("darkBestCaptureCombo", 0),
            activeComboOwner = obj.optString("activeComboOwner").takeIf { it.isNotBlank() }?.let { raw ->
                runCatching { Player.valueOf(raw) }.getOrNull()
            },
            aiDifficulty = obj.optString("aiDifficulty").takeIf { it.isNotBlank() }?.let { key ->
                GameMode.entries.firstOrNull { it.apiKey == key && it.isVsAi && it != GameMode.ROGUELIKE }
            } ?: GameMode.AI_MEDIUM,
            bossWave = obj.optInt("bossWave", 1).coerceIn(1, 2),
            totalBossWaves = obj.optInt("totalBossWaves", 1).coerceIn(1, 2),
            wave1MatchScore = obj.optInt("wave1MatchScore", 0),
            wave1CoinsEarned = obj.optInt("wave1CoinsEarned", 0),
            wave1Captures = obj.optInt("wave1Captures", 0),
            specialTiles = obj.optJSONArray("specialTiles")?.let(::decodeSpecialTiles) ?: emptyList(),
            bossGimmickState = obj.optJSONObject("bossGimmickState")?.let(::decodeBossGimmick) ?: BossGimmickState(),
            temporaryPacts = obj.optJSONArray("temporaryPacts")?.let(::decodePacts) ?: emptyList(),
            activeEncounter = activeEncounter,
            startingArmyWardBonus = obj.optInt("startingArmyWardBonus", 0),
            startingArmyThornBonus = obj.optBoolean("startingArmyThornBonus", false),
            extraDraftRerollTokens = obj.optInt("extraDraftRerollTokens", 0),
        )
    }

    private fun encodeBoard(board: List<CheckerPiece>): JSONArray = JSONArray().apply {
        board.forEach { p ->
            put(
                JSONObject().apply {
                    put("id", p.id)
                    put("row", p.row)
                    put("col", p.col)
                    put("owner", p.owner.name)
                    put("isKing", p.isKing)
                    put("shieldCharges", p.shieldCharges)
                    put("hasBackstep", p.hasBackstep)
                    put("hasFlyingKing", p.hasFlyingKing)
                    put("hasEmberCapture", p.hasEmberCapture)
                    put("hasThornMail", p.hasThornMail)
                    put("hasLeapFriendly", p.hasLeapFriendly)
                    put("frozenTurns", p.frozenTurns)
                    if (p.chessType != ChessPieceType.NONE) {
                        put("chessType", p.chessType.name)
                    }
                },
            )
        }
    }

    private fun decodeBoard(arr: JSONArray): List<CheckerPiece> {
        val list = mutableListOf<CheckerPiece>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            list += CheckerPiece(
                id = o.optInt("id"),
                row = o.optInt("row"),
                col = o.optInt("col"),
                owner = if (o.optString("owner") == Player.DARK.name) Player.DARK else Player.RED,
                isKing = o.optBoolean("isKing", false),
                shieldCharges = o.optInt("shieldCharges", 0),
                hasBackstep = o.optBoolean("hasBackstep", false),
                hasFlyingKing = o.optBoolean("hasFlyingKing", false),
                hasEmberCapture = o.optBoolean("hasEmberCapture", false),
                hasThornMail = o.optBoolean("hasThornMail", false),
                hasLeapFriendly = o.optBoolean("hasLeapFriendly", false),
                frozenTurns = o.optInt("frozenTurns", 0),
                chessType = ChessPieceType.entries.firstOrNull { it.name == o.optString("chessType") }
                    ?: ChessPieceType.NONE,
            )
        }
        return list
    }

    private fun encodePos(pos: SquarePos): JSONObject = JSONObject().apply {
        put("row", pos.row)
        put("col", pos.col)
    }

    private fun decodePos(obj: JSONObject): SquarePos =
        SquarePos(obj.optInt("row"), obj.optInt("col"))

    private fun encodeSpecialTiles(tiles: List<SpecialTile>): JSONArray = JSONArray().apply {
        tiles.forEach { t ->
            put(
                JSONObject().apply {
                    put("id", t.id)
                    put("row", t.row)
                    put("col", t.col)
                    put("type", t.type.name)
                    if (t.pairId != null) put("pairId", t.pairId)
                    put("warningTurns", t.warningTurns)
                    put("consumed", t.consumed)
                },
            )
        }
    }

    private fun decodeSpecialTiles(arr: JSONArray): List<SpecialTile> = buildList {
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val type = SpecialTileType.entries.firstOrNull { it.name == o.optString("type") } ?: continue
            add(
                SpecialTile(
                    id = o.optString("id"),
                    row = o.optInt("row"),
                    col = o.optInt("col"),
                    type = type,
                    pairId = if (o.has("pairId")) o.optInt("pairId") else null,
                    warningTurns = o.optInt("warningTurns", 0),
                    consumed = o.optBoolean("consumed", false),
                ),
            )
        }
    }

    private fun encodeBossGimmick(state: BossGimmickState): JSONObject = JSONObject().apply {
        put("activeGimmick", state.activeGimmick.name)
        put("turnsUntilTrigger", state.turnsUntilTrigger)
        put("linkedPieceIds", JSONArray(state.linkedPieceIds))
        if (state.honorDuelTargetId != null) put("honorDuelTargetId", state.honorDuelTargetId)
        put("honorDuelCompleted", state.honorDuelCompleted)
        put("pendingJudgmentCoords", JSONArray().apply { state.pendingJudgmentCoords.forEach { put(encodePos(it)) } })
    }

    private fun decodeBossGimmick(o: JSONObject): BossGimmickState {
        val gimmick = BossGimmickType.entries.firstOrNull { it.name == o.optString("activeGimmick") } ?: BossGimmickType.NONE
        val linked = buildList {
            val arr = o.optJSONArray("linkedPieceIds") ?: return@buildList
            for (i in 0 until arr.length()) add(arr.optInt(i))
        }
        val coords = buildList {
            val arr = o.optJSONArray("pendingJudgmentCoords") ?: return@buildList
            for (i in 0 until arr.length()) arr.optJSONObject(i)?.let { add(decodePos(it)) }
        }
        return BossGimmickState(
            activeGimmick = gimmick,
            turnsUntilTrigger = o.optInt("turnsUntilTrigger", 2),
            linkedPieceIds = linked,
            honorDuelTargetId = if (o.has("honorDuelTargetId")) o.optInt("honorDuelTargetId") else null,
            honorDuelCompleted = o.optBoolean("honorDuelCompleted", false),
            pendingJudgmentCoords = coords,
        )
    }

    private fun encodePacts(pacts: List<TemporaryPact>): JSONArray = JSONArray().apply {
        pacts.forEach { p ->
            put(
                JSONObject().apply {
                    put("id", p.id)
                    put("title", p.title)
                    put("description", p.description)
                    put("floorsRemaining", p.floorsRemaining)
                    put("rewardBonusPct", p.rewardBonusPct)
                    put("enemyExtraShield", p.enemyExtraShield)
                    put("bonusStartingLava", p.bonusStartingLava)
                },
            )
        }
    }

    private fun decodePacts(arr: JSONArray): List<TemporaryPact> = buildList {
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            add(
                TemporaryPact(
                    id = o.optString("id"),
                    title = o.optString("title"),
                    description = o.optString("description"),
                    floorsRemaining = o.optInt("floorsRemaining", 1),
                    rewardBonusPct = o.optInt("rewardBonusPct", 0),
                    enemyExtraShield = o.optInt("enemyExtraShield", 0),
                    bonusStartingLava = o.optInt("bonusStartingLava", 0),
                ),
            )
        }
    }

    private fun encodeEncounter(enc: ActiveEncounter): JSONObject = JSONObject().apply {
        put("type", enc.type.name)
        put("realm", enc.realm.name)
        put("floorCleared", enc.floorCleared)
        put("title", enc.title)
        put("subtitle", enc.subtitle)
        put("resolved", enc.resolved)
        enc.summaryNote?.let { put("summaryNote", it) }
        put("merchantOffers", JSONArray().apply {
            enc.merchantOffers.forEach { m ->
                put(JSONObject().apply {
                    put("id", m.id); put("title", m.title); put("description", m.description)
                    put("costCoins", m.costCoins); put("kind", m.kind.name); put("purchased", m.purchased)
                    m.modifierId?.let { put("modifierId", it) }
                })
            }
        })
        put("shrineOptions", JSONArray().apply {
            enc.shrineOptions.forEach { s ->
                put(JSONObject().apply {
                    put("id", s.id); put("title", s.title); put("upside", s.upside); put("riskText", s.riskText)
                    put("rewardCoins", s.rewardCoins); put("removeCurse", s.removeCurse); put("grantArmyWard", s.grantArmyWard)
                    s.bonusModifierId?.let { put("bonusModifierId", it) }
                    s.tempPact?.let { put("tempPact", encodePacts(listOf(it)).getJSONObject(0)) }
                })
            }
        })
        put("forgeOptions", JSONArray().apply {
            enc.forgeOptions.forEach { f ->
                put(JSONObject().apply {
                    put("id", f.id); put("title", f.title); put("description", f.description); put("kind", f.kind.name)
                    f.targetModifierId?.let { put("targetModifierId", it) }
                    f.secondaryModifierId?.let { put("secondaryModifierId", it) }
                    f.resultModifierId?.let { put("resultModifierId", it) }
                })
            }
        })
        put("forkOptions", JSONArray().apply {
            enc.forkOptions.forEach { fk ->
                put(JSONObject().apply {
                    fk.encounterType?.let { put("encounterType", it.name) }
                    put("title", fk.title); put("subtitle", fk.subtitle); put("riskBadge", fk.riskBadge)
                })
            }
        })
    }

    private fun decodeEncounter(o: JSONObject): ActiveEncounter? {
        val type = EncounterType.entries.firstOrNull { it.name == o.optString("type") } ?: return null
        val realm = RogueRealm.entries.firstOrNull { it.name == o.optString("realm") } ?: RogueRealm.TOWER
        val merchantOffers = buildList {
            val arr = o.optJSONArray("merchantOffers") ?: return@buildList
            for (i in 0 until arr.length()) {
                val m = arr.optJSONObject(i) ?: continue
                val kind = MerchantOfferKind.entries.firstOrNull { it.name == m.optString("kind") } ?: continue
                add(MerchantOffer(m.optString("id"), m.optString("title"), m.optString("description"), m.optInt("costCoins"), kind, m.optString("modifierId").takeIf { it.isNotBlank() }, m.optBoolean("purchased")))
            }
        }
        val shrineOptions = buildList {
            val arr = o.optJSONArray("shrineOptions") ?: return@buildList
            for (i in 0 until arr.length()) {
                val s = arr.optJSONObject(i) ?: continue
                val pact = s.optJSONObject("tempPact")?.let { decodePacts(JSONArray().put(it)).firstOrNull() }
                add(ShrinePactOption(s.optString("id"), s.optString("title"), s.optString("upside"), s.optString("riskText"), s.optInt("rewardCoins"), s.optString("bonusModifierId").takeIf { it.isNotBlank() }, pact, s.optBoolean("removeCurse"), s.optBoolean("grantArmyWard")))
            }
        }
        val forgeOptions = buildList {
            val arr = o.optJSONArray("forgeOptions") ?: return@buildList
            for (i in 0 until arr.length()) {
                val f = arr.optJSONObject(i) ?: continue
                val kind = ForgeActionKind.entries.firstOrNull { it.name == f.optString("kind") } ?: continue
                add(ForgeActionOption(f.optString("id"), f.optString("title"), f.optString("description"), kind, f.optString("targetModifierId").takeIf { it.isNotBlank() }, f.optString("secondaryModifierId").takeIf { it.isNotBlank() }, f.optString("resultModifierId").takeIf { it.isNotBlank() }))
            }
        }
        val forkOptions = buildList {
            val arr = o.optJSONArray("forkOptions") ?: return@buildList
            for (i in 0 until arr.length()) {
                val fk = arr.optJSONObject(i) ?: continue
                val et = fk.optString("encounterType").takeIf { it.isNotBlank() }?.let { raw -> EncounterType.entries.firstOrNull { it.name == raw } }
                add(RouteForkOption(et, fk.optString("title"), fk.optString("subtitle"), fk.optString("riskBadge")))
            }
        }
        return ActiveEncounter(
            type = type,
            realm = realm,
            floorCleared = o.optInt("floorCleared", 0),
            title = o.optString("title"),
            subtitle = o.optString("subtitle"),
            resolved = o.optBoolean("resolved", false),
            merchantOffers = merchantOffers,
            shrineOptions = shrineOptions,
            forgeOptions = forgeOptions,
            forkOptions = forkOptions,
            summaryNote = o.optString("summaryNote").takeIf { it.isNotBlank() },
        )
    }

    private companion object {
        const val TAG = "SavedGameStore"
        const val PREFS_NAME = "rogue_checkers_saves_v1"
    }
}
