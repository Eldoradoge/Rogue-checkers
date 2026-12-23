package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.os.Handler
import android.os.Looper
import android.util.Log
import com.example.ui.HapticCue
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Theme-driven synthesized sound engine backed by SoundPool.
 * Every Piece Skin defines its own sonic timbre (wood, bronze, marble, golden chime,
 * cyber synth, royal crystal) and every Board Skin shapes the surface acoustics
 * (basalt echo, hollow hardwood, baize felt, glacial ice, velvet cushion, gilded marble).
 */
class SoundEffectsManager(context: Context) {

    private data class BoardAcoustic(
        val id: String,
        val resonanceFreq: Double,
        val resonanceGain: Double,
        val damping: Double,
        val shimmerFreq: Double,
        val shimmerGain: Double,
        val noiseGain: Double,
    )

    private data class PieceTimbre(
        val id: String,
        val selectFreq: Double,
        val moveBaseFreq: Double,
        val moveOvertones: List<Pair<Double, Double>>, // freqMultiplier to gain
        val decayRate: Double,
        val noiseAmount: Double,
        val captureDelay: Double,
        val synthMode: SynthMode,
        val shieldFreqs: List<Double>,
        val crownNotes: List<Double>,
        val winNotes: List<Double>,
        val loseNotes: List<Double>,
    )

    private enum class SynthMode {
        ORGANIC,
        METALLIC,
        STONE,
        CHIME,
        CYBER,
        CRYSTAL,
        FORGE,
        OCARINA,
    }

    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private val lock = Any()
    private val soundPool: SoundPool
    private val soundIdsByTheme = mutableMapOf<String, MutableMap<HapticCue, Int>>()
    private val loadedThemeOrder = ArrayDeque<String>()

    @Volatile
    private var released = false

    @Volatile
    private var currentBoardId = "obsidian_slate"

    @Volatile
    private var currentPieceId = "tournament_disc"

    init {
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        soundPool = SoundPool.Builder()
            .setMaxStreams(8)
            .setAudioAttributes(attrs)
            .build()

        loadThemeAsync(currentBoardId, currentPieceId)
    }

    fun setTheme(boardSkinId: String, pieceSkinId: String) {
        if (boardSkinId == currentBoardId && pieceSkinId == currentPieceId) return
        currentBoardId = boardSkinId
        currentPieceId = pieceSkinId
        loadThemeAsync(boardSkinId, pieceSkinId)
    }

    fun play(cue: HapticCue) {
        playForTheme(currentBoardId, currentPieceId, cue)
    }

    /**
     * Plays a quick move -> capture audio audition for any Board + Piece skin combo.
     */
    fun previewCombo(boardSkinId: String, pieceSkinId: String) {
        val key = themeKey(boardSkinId, pieceSkinId)
        val alreadyLoaded = synchronized(lock) {
            soundIdsByTheme[key]?.isNotEmpty() == true
        }
        if (alreadyLoaded) {
            playForTheme(boardSkinId, pieceSkinId, HapticCue.MOVE)
            mainHandler.postDelayed({
                if (!released) playForTheme(boardSkinId, pieceSkinId, HapticCue.CAPTURE)
            }, 260L)
        } else {
            loadThemeAsync(boardSkinId, pieceSkinId) {
                mainHandler.postDelayed({
                    if (!released) playForTheme(boardSkinId, pieceSkinId, HapticCue.MOVE)
                }, 80L)
                mainHandler.postDelayed({
                    if (!released) playForTheme(boardSkinId, pieceSkinId, HapticCue.CAPTURE)
                }, 340L)
            }
        }
    }

    private fun playForTheme(boardSkinId: String, pieceSkinId: String, cue: HapticCue) {
        val key = themeKey(boardSkinId, pieceSkinId)
        val id = synchronized(lock) {
            if (released) return
            soundIdsByTheme[key]?.get(cue) ?: return
        }
        val volume = when (cue) {
            HapticCue.SELECT -> 0.45f
            HapticCue.MOVE -> 0.80f
            HapticCue.CAPTURE -> 0.94f
            HapticCue.SHIELD_BREAK -> 0.86f
            HapticCue.CROWN -> 0.88f
            HapticCue.WIN -> 0.88f
            HapticCue.LOSE -> 0.72f
        }
        synchronized(lock) {
            if (released) return
            try {
                soundPool.play(id, volume, volume, 1, 0, 1.0f)
            } catch (e: Exception) {
                Log.w(TAG, "Error playing sound cue $cue for $key", e)
            }
        }
    }

    private fun loadThemeAsync(
        boardSkinId: String,
        pieceSkinId: String,
        onReady: (() -> Unit)? = null,
    ) {
        val key = themeKey(boardSkinId, pieceSkinId)
        val alreadyExists = synchronized(lock) {
            soundIdsByTheme.containsKey(key)
        }
        if (alreadyExists) {
            onReady?.invoke()
            return
        }

        Thread {
            try {
                val baseDir = File(appContext.cacheDir, "sfx_v2")
                pruneDiskCache(baseDir, keepKey = key)
                val dir = File(baseDir, key).apply { mkdirs() }
                val board = boardAcousticFor(boardSkinId)
                val piece = pieceTimbreFor(pieceSkinId)
                val cues = listOf(
                    HapticCue.SELECT to { synthSelect(board, piece) },
                    HapticCue.MOVE to { synthMove(board, piece) },
                    HapticCue.CAPTURE to { synthCapture(board, piece) },
                    HapticCue.SHIELD_BREAK to { synthShieldBreak(board, piece) },
                    HapticCue.CROWN to { synthCrown(piece) },
                    HapticCue.WIN to { synthWin(piece) },
                    HapticCue.LOSE to { synthLose(piece) },
                )

                val loaded = mutableMapOf<HapticCue, Int>()
                for ((cue, gen) in cues) {
                    if (released) return@Thread
                    val file = File(dir, "${cue.name.lowercase()}.wav")
                    if (!file.exists() || file.length() == 0L) {
                        writeWavFile(file, gen(), SAMPLE_RATE)
                    }
                    synchronized(lock) {
                        if (released) return@Thread
                        val soundId = soundPool.load(file.absolutePath, 1)
                        if (soundId != 0) loaded[cue] = soundId
                    }
                }

                synchronized(lock) {
                    if (released) return@Thread
                    soundIdsByTheme[key] = loaded
                    loadedThemeOrder.remove(key)
                    loadedThemeOrder.addLast(key)
                    // Keep at most 4 theme combos loaded in SoundPool memory
                    while (loadedThemeOrder.size > 4) {
                        val oldest = loadedThemeOrder.removeFirst()
                        if (oldest == themeKey(currentBoardId, currentPieceId)) {
                            loadedThemeOrder.addLast(oldest)
                            break
                        }
                        soundIdsByTheme.remove(oldest)?.values?.forEach { sid ->
                            try { soundPool.unload(sid) } catch (_: Exception) {}
                        }
                    }
                }
                onReady?.invoke()
            } catch (e: Exception) {
                Log.w(TAG, "Failed to synthesize sound theme $key", e)
            }
        }.start()
    }

    fun release() {
        mainHandler.removeCallbacksAndMessages(null)
        synchronized(lock) {
            if (released) return
            released = true
            try {
                soundPool.release()
            } catch (e: Exception) {
                Log.w(TAG, "Error releasing SoundPool", e)
            }
        }
    }

    private fun themeKey(boardId: String, pieceId: String): String = "${boardId}__${pieceId}"

    private fun pruneDiskCache(baseDir: File, keepKey: String) {
        runCatching {
            val legacyDir = File(appContext.cacheDir, "sfx_v1")
            if (legacyDir.exists()) legacyDir.deleteRecursively()
            if (!baseDir.exists()) return
            val dirs = baseDir.listFiles { f -> f.isDirectory && f.name != keepKey }
                ?.sortedByDescending { it.lastModified() }
                ?: return
            dirs.drop(3).forEach { old ->
                old.deleteRecursively()
            }
        }
    }

    private fun boardAcousticFor(id: String): BoardAcoustic = when (id) {
        "classic_walnut" -> BoardAcoustic(
            id = id,
            resonanceFreq = 215.0,
            resonanceGain = 0.42,
            damping = 34.0,
            shimmerFreq = 460.0,
            shimmerGain = 0.14,
            noiseGain = 0.24,
        )
        "emerald_parlor" -> BoardAcoustic(
            id = id,
            resonanceFreq = 128.0,
            resonanceGain = 0.30,
            damping = 62.0,
            shimmerFreq = 240.0,
            shimmerGain = 0.05,
            noiseGain = 0.12,
        )
        "nordic_frost" -> BoardAcoustic(
            id = id,
            resonanceFreq = 340.0,
            resonanceGain = 0.26,
            damping = 24.0,
            shimmerFreq = 1780.0,
            shimmerGain = 0.28,
            noiseGain = 0.30,
        )
        "royal_crimson" -> BoardAcoustic(
            id = id,
            resonanceFreq = 148.0,
            resonanceGain = 0.38,
            damping = 52.0,
            shimmerFreq = 310.0,
            shimmerGain = 0.08,
            noiseGain = 0.16,
        )
        "gilded_eclipse" -> BoardAcoustic(
            id = id,
            resonanceFreq = 260.0,
            resonanceGain = 0.36,
            damping = 22.0,
            shimmerFreq = 1240.0,
            shimmerGain = 0.26,
            noiseGain = 0.20,
        )
        "shattered_grace" -> BoardAcoustic(
            id = id,
            resonanceFreq = 138.0,
            resonanceGain = 0.44,
            damping = 14.0,
            shimmerFreq = 824.0,
            shimmerGain = 0.30,
            noiseGain = 0.16,
        )
        "hellforge_crucible" -> BoardAcoustic(
            id = id,
            resonanceFreq = 112.0,
            resonanceGain = 0.48,
            damping = 18.0,
            shimmerFreq = 540.0,
            shimmerGain = 0.22,
            noiseGain = 0.38,
        )
        "night_circuit" -> BoardAcoustic(
            id = id,
            resonanceFreq = 220.0,
            resonanceGain = 0.30,
            damping = 26.0,
            shimmerFreq = 1560.0,
            shimmerGain = 0.26,
            noiseGain = 0.14,
        )
        "orbital_ringfall" -> BoardAcoustic(
            id = id,
            resonanceFreq = 196.0,
            resonanceGain = 0.36,
            damping = 20.0,
            shimmerFreq = 1380.0,
            shimmerGain = 0.24,
            noiseGain = 0.24,
        )
        "paleblood_nave" -> BoardAcoustic(
            id = id,
            resonanceFreq = 162.0,
            resonanceGain = 0.40,
            damping = 16.0,
            shimmerFreq = 1046.0,
            shimmerGain = 0.28,
            noiseGain = 0.18,
        )
        "sovereign_wilds" -> BoardAcoustic(
            id = id,
            resonanceFreq = 248.0,
            resonanceGain = 0.34,
            damping = 15.0,
            shimmerFreq = 1480.0,
            shimmerGain = 0.30,
            noiseGain = 0.12,
        )
        "verdant_overgrowth" -> BoardAcoustic(
            id = id,
            resonanceFreq = 186.0,
            resonanceGain = 0.36,
            damping = 38.0,
            shimmerFreq = 960.0,
            shimmerGain = 0.22,
            noiseGain = 0.30,
        )
        "abyssal_tempest" -> BoardAcoustic(
            id = id,
            resonanceFreq = 122.0,
            resonanceGain = 0.48,
            damping = 16.0,
            shimmerFreq = 1640.0,
            shimmerGain = 0.32,
            noiseGain = 0.40,
        )
        "ember_sanctuary" -> BoardAcoustic(
            id = id,
            resonanceFreq = 104.0,
            resonanceGain = 0.50,
            damping = 14.0,
            shimmerFreq = 720.0,
            shimmerGain = 0.26,
            noiseGain = 0.42,
        )
        else -> BoardAcoustic( // obsidian_slate
            id = "obsidian_slate",
            resonanceFreq = 175.0,
            resonanceGain = 0.38,
            damping = 40.0,
            shimmerFreq = 620.0,
            shimmerGain = 0.12,
            noiseGain = 0.22,
        )
    }

    private fun pieceTimbreFor(id: String): PieceTimbre = when (id) {
        "brass_citadel" -> PieceTimbre(
            id = id,
            selectFreq = 980.0,
            moveBaseFreq = 320.0,
            moveOvertones = listOf(1.52 to 0.45, 2.74 to 0.32, 4.1 to 0.18),
            decayRate = 24.0,
            noiseAmount = 0.28,
            captureDelay = 0.06,
            synthMode = SynthMode.METALLIC,
            shieldFreqs = listOf(740.0, 1480.0, 2210.0),
            crownNotes = listOf(392.0, 493.88, 587.33),
            winNotes = listOf(329.63, 415.30, 493.88, 659.25),
            loseNotes = listOf(246.94, 185.0),
        )
        "carved_marble" -> PieceTimbre(
            id = id,
            selectFreq = 1320.0,
            moveBaseFreq = 440.0,
            moveOvertones = listOf(2.15 to 0.40, 3.35 to 0.24),
            decayRate = 36.0,
            noiseAmount = 0.34,
            captureDelay = 0.05,
            synthMode = SynthMode.STONE,
            shieldFreqs = listOf(1046.5, 1568.0, 2637.0),
            crownNotes = listOf(587.33, 739.99, 880.0),
            winNotes = listOf(440.0, 554.37, 659.25, 880.0),
            loseNotes = listOf(329.63, 246.94),
        )
        "sunburst_relic" -> PieceTimbre(
            id = id,
            selectFreq = 1175.0,
            moveBaseFreq = 523.25,
            moveOvertones = listOf(2.0 to 0.34, 3.0 to 0.20, 4.0 to 0.12),
            decayRate = 14.0,
            noiseAmount = 0.08,
            captureDelay = 0.065,
            synthMode = SynthMode.CHIME,
            shieldFreqs = listOf(987.77, 1479.98, 2489.02),
            crownNotes = listOf(523.25, 659.25, 783.99, 1046.5),
            winNotes = listOf(523.25, 659.25, 783.99, 1046.5),
            loseNotes = listOf(349.23, 261.63),
        )
        "neon_pulse" -> PieceTimbre(
            id = id,
            selectFreq = 880.0,
            moveBaseFreq = 260.0,
            moveOvertones = listOf(2.0 to 0.32, 3.0 to 0.22),
            decayRate = 22.0,
            noiseAmount = 0.14,
            captureDelay = 0.055,
            synthMode = SynthMode.CYBER,
            shieldFreqs = listOf(660.0, 1320.0, 1980.0),
            crownNotes = listOf(440.0, 554.37, 659.25, 880.0),
            winNotes = listOf(440.0, 523.25, 659.25, 880.0),
            loseNotes = listOf(293.66, 174.61),
        )
        "emperors_crown" -> PieceTimbre(
            id = id,
            selectFreq = 1568.0,
            moveBaseFreq = 360.0,
            moveOvertones = listOf(1.98 to 0.42, 2.98 to 0.26, 4.95 to 0.16),
            decayRate = 16.0,
            noiseAmount = 0.16,
            captureDelay = 0.07,
            synthMode = SynthMode.CRYSTAL,
            shieldFreqs = listOf(1174.66, 1760.0, 2959.96),
            crownNotes = listOf(392.0, 493.88, 587.33, 783.99),
            winNotes = listOf(392.0, 493.88, 587.33, 783.99),
            loseNotes = listOf(261.63, 196.0),
        )
        "tarnished_signet" -> PieceTimbre(
            id = id,
            selectFreq = 784.0,
            moveBaseFreq = 233.08,
            moveOvertones = listOf(1.49 to 0.44, 2.52 to 0.28, 3.98 to 0.16),
            decayRate = 12.0,
            noiseAmount = 0.14,
            captureDelay = 0.075,
            synthMode = SynthMode.CHIME,
            shieldFreqs = listOf(587.33, 880.0, 1479.98),
            crownNotes = listOf(293.66, 349.23, 440.0, 587.33),
            winNotes = listOf(293.66, 349.23, 440.0, 587.33),
            loseNotes = listOf(196.0, 146.83),
        )
        "argent_slayer" -> PieceTimbre(
            id = id,
            selectFreq = 490.0,
            moveBaseFreq = 132.0,
            moveOvertones = listOf(1.5 to 0.50, 2.02 to 0.36, 3.05 to 0.24),
            decayRate = 18.0,
            noiseAmount = 0.42,
            captureDelay = 0.06,
            synthMode = SynthMode.FORGE,
            shieldFreqs = listOf(330.0, 660.0, 990.0),
            crownNotes = listOf(196.0, 246.94, 293.66, 392.0),
            winNotes = listOf(164.81, 196.0, 246.94, 329.63),
            loseNotes = listOf(146.83, 110.0),
        )
        "chrome_ronin" -> PieceTimbre(
            id = id,
            selectFreq = 1240.0,
            moveBaseFreq = 310.0,
            moveOvertones = listOf(2.0 to 0.38, 3.0 to 0.24, 4.5 to 0.14),
            decayRate = 19.0,
            noiseAmount = 0.18,
            captureDelay = 0.05,
            synthMode = SynthMode.CYBER,
            shieldFreqs = listOf(880.0, 1760.0, 2640.0),
            crownNotes = listOf(493.88, 622.25, 739.99, 987.77),
            winNotes = listOf(392.0, 493.88, 659.25, 987.77),
            loseNotes = listOf(246.94, 155.56),
        )
        "vanguard_visor" -> PieceTimbre(
            id = id,
            selectFreq = 660.0,
            moveBaseFreq = 190.0,
            moveOvertones = listOf(1.68 to 0.44, 2.75 to 0.28, 3.9 to 0.16),
            decayRate = 22.0,
            noiseAmount = 0.26,
            captureDelay = 0.06,
            synthMode = SynthMode.METALLIC,
            shieldFreqs = listOf(698.46, 1046.5, 1760.0),
            crownNotes = listOf(293.66, 392.0, 440.0, 587.33),
            winNotes = listOf(261.63, 329.63, 392.0, 523.25),
            loseNotes = listOf(220.0, 164.81),
        )
        "astral_hunter" -> PieceTimbre(
            id = id,
            selectFreq = 1480.0,
            moveBaseFreq = 392.0,
            moveOvertones = listOf(2.12 to 0.36, 3.18 to 0.24, 5.1 to 0.15),
            decayRate = 13.0,
            noiseAmount = 0.12,
            captureDelay = 0.068,
            synthMode = SynthMode.CRYSTAL,
            shieldFreqs = listOf(932.33, 1396.91, 2217.46),
            crownNotes = listOf(369.99, 440.0, 554.37, 739.99),
            winNotes = listOf(369.99, 440.0, 554.37, 739.99),
            loseNotes = listOf(233.08, 174.61),
        )
        "triad_paragon" -> PieceTimbre(
            id = id,
            selectFreq = 1046.5,
            moveBaseFreq = 587.33,
            moveOvertones = listOf(2.0 to 0.22, 3.0 to 0.10),
            decayRate = 11.0,
            noiseAmount = 0.06,
            captureDelay = 0.072,
            synthMode = SynthMode.OCARINA,
            shieldFreqs = listOf(1046.5, 1318.5, 1975.5),
            crownNotes = listOf(587.33, 659.25, 783.99, 1174.66),
            winNotes = listOf(587.33, 659.25, 783.99, 1046.5, 1174.66),
            loseNotes = listOf(392.0, 293.66),
        )
        "sylvan_amber" -> PieceTimbre(
            id = id,
            selectFreq = 920.0,
            moveBaseFreq = 349.23,
            moveOvertones = listOf(1.5 to 0.32, 2.02 to 0.24, 3.5 to 0.12),
            decayRate = 19.0,
            noiseAmount = 0.22,
            captureDelay = 0.06,
            synthMode = SynthMode.OCARINA,
            shieldFreqs = listOf(698.46, 1046.5, 1568.0),
            crownNotes = listOf(349.23, 440.0, 523.25, 698.46),
            winNotes = listOf(349.23, 440.0, 523.25, 698.46, 880.0),
            loseNotes = listOf(261.63, 196.0),
        )
        "storm_leviathan" -> PieceTimbre(
            id = id,
            selectFreq = 1380.0,
            moveBaseFreq = 185.0,
            moveOvertones = listOf(1.85 to 0.42, 3.12 to 0.30, 4.8 to 0.18),
            decayRate = 15.0,
            noiseAmount = 0.36,
            captureDelay = 0.055,
            synthMode = SynthMode.CYBER,
            shieldFreqs = listOf(783.99, 1568.0, 2349.32),
            crownNotes = listOf(293.66, 369.99, 440.0, 587.33),
            winNotes = listOf(293.66, 392.0, 493.88, 739.99),
            loseNotes = listOf(196.0, 130.81),
        )
        "phoenix_heart" -> PieceTimbre(
            id = id,
            selectFreq = 1175.0,
            moveBaseFreq = 261.63,
            moveOvertones = listOf(1.5 to 0.46, 2.0 to 0.36, 3.0 to 0.24, 4.0 to 0.14),
            decayRate = 12.0,
            noiseAmount = 0.28,
            captureDelay = 0.068,
            synthMode = SynthMode.CHIME,
            shieldFreqs = listOf(880.0, 1318.5, 2093.0),
            crownNotes = listOf(440.0, 554.37, 659.25, 880.0, 1108.73),
            winNotes = listOf(440.0, 554.37, 659.25, 880.0, 1108.73),
            loseNotes = listOf(293.66, 220.0),
        )
        else -> PieceTimbre( // tournament_disc
            id = "tournament_disc",
            selectFreq = 540.0,
            moveBaseFreq = 205.0,
            moveOvertones = listOf(2.05 to 0.36, 3.1 to 0.14),
            decayRate = 42.0,
            noiseAmount = 0.26,
            captureDelay = 0.055,
            synthMode = SynthMode.ORGANIC,
            shieldFreqs = listOf(880.0, 1320.0, 2093.0),
            crownNotes = listOf(523.25, 659.25, 783.99),
            winNotes = listOf(392.0, 493.88, 587.33, 783.99),
            loseNotes = listOf(293.66, 220.0),
        )
    }

    private fun synthSelect(board: BoardAcoustic, piece: PieceTimbre): ShortArray {
        val len = (SAMPLE_RATE * 0.065).toInt()
        val rng = Random(piece.id.hashCode() + board.id.hashCode())
        return ShortArray(len) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            val env = exp(-t * (if (piece.synthMode == SynthMode.CHIME || piece.synthMode == SynthMode.CRYSTAL) 52.0 else 88.0))
            val tone = when (piece.synthMode) {
                SynthMode.CYBER -> {
                    val chirp = piece.selectFreq * (1.0 + t * 5.0)
                    sin(2.0 * PI * chirp * t) * 0.72 + sin(2.0 * PI * chirp * 2.0 * t) * 0.22
                }
                SynthMode.METALLIC, SynthMode.CRYSTAL -> {
                    sin(2.0 * PI * piece.selectFreq * t) * 0.52 +
                        sin(2.0 * PI * piece.selectFreq * 2.42 * t) * 0.30
                }
                else -> {
                    sin(2.0 * PI * piece.selectFreq * t) * 0.60 +
                        sin(2.0 * PI * board.shimmerFreq * t) * (board.shimmerGain * 0.65)
                }
            }
            val click = (rng.nextDouble() * 2.0 - 1.0) * exp(-t * 260.0) * (piece.noiseAmount * 0.85)
            clampToShort((tone * env + click) * 0.56)
        }
    }

    private fun synthMove(board: BoardAcoustic, piece: PieceTimbre): ShortArray {
        val duration = when (piece.synthMode) {
            SynthMode.CHIME, SynthMode.CRYSTAL -> 0.19
            SynthMode.METALLIC, SynthMode.CYBER -> 0.16
            else -> 0.13
        }
        val len = (SAMPLE_RATE * duration).toInt()
        val rng = Random(piece.id.hashCode() * 31 + board.id.hashCode())
        return ShortArray(len) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            val pieceBody = samplePieceBody(t, piece, 1.0)
            val boardRes = sin(2.0 * PI * board.resonanceFreq * t) * board.resonanceGain * exp(-t * board.damping)
            val boardShim = sin(2.0 * PI * board.shimmerFreq * t) * board.shimmerGain * exp(-t * (board.damping * 0.85))
            val noise = (rng.nextDouble() * 2.0 - 1.0) * exp(-t * 170.0) * (piece.noiseAmount * 0.55 + board.noiseGain * 0.55)
            clampToShort((pieceBody + boardRes + boardShim + noise) * 0.78)
        }
    }

    private fun synthCapture(board: BoardAcoustic, piece: PieceTimbre): ShortArray {
        val duration = when (piece.synthMode) {
            SynthMode.CHIME, SynthMode.CRYSTAL -> 0.30
            SynthMode.METALLIC, SynthMode.CYBER -> 0.26
            else -> 0.23
        }
        val len = (SAMPLE_RATE * duration).toInt()
        val rng = Random(piece.id.hashCode() * 17 + board.id.hashCode() * 7)
        return ShortArray(len) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            val hit1 = samplePieceBody(t, piece, 1.15) +
                sin(2.0 * PI * board.resonanceFreq * t) * (board.resonanceGain * 1.15) * exp(-t * (board.damping * 0.88)) +
                (rng.nextDouble() * 2.0 - 1.0) * exp(-t * 125.0) * (piece.noiseAmount * 0.75 + board.noiseGain * 0.65)

            val t2 = t - piece.captureDelay
            val hit2 = if (t2 > 0.0) {
                val snapFreq = if (piece.synthMode == SynthMode.CYBER) piece.moveBaseFreq * 2.5 else piece.moveBaseFreq * 1.65
                val accent = if (piece.synthMode == SynthMode.CYBER) {
                    sin(2.0 * PI * (snapFreq * (1.0 - t2 * 3.0).coerceAtLeast(0.4)) * t2) * 0.72 * exp(-t2 * 24.0)
                } else {
                    samplePieceBody(t2, piece, 1.38) * 0.85 +
                        sin(2.0 * PI * board.shimmerFreq * t2) * (board.shimmerGain * 1.1) * exp(-t2 * 28.0)
                }
                accent + (rng.nextDouble() * 2.0 - 1.0) * exp(-t2 * 165.0) * (piece.noiseAmount * 0.55)
            } else {
                0.0
            }
            clampToShort((hit1 + hit2) * 0.70)
        }
    }

    private fun samplePieceBody(t: Double, piece: PieceTimbre, pitchScale: Double): Double {
        val env = exp(-t * piece.decayRate)
        return when (piece.synthMode) {
            SynthMode.CYBER -> {
                val sweep = piece.moveBaseFreq * pitchScale * (1.0 + exp(-t * 35.0) * 0.9)
                val fm = sin(2.0 * PI * sweep * 1.5 * t) * 1.6 * exp(-t * 28.0)
                sin(2.0 * PI * sweep * t + fm) * 0.78 * env
            }
            SynthMode.FORGE -> {
                // Heavy sub-bass anvil thump with metallic ring
                val sub = sin(2.0 * PI * piece.moveBaseFreq * pitchScale * (1.0 - t * 1.2).coerceAtLeast(0.65) * t) * 0.85
                var over = 0.0
                for ((mult, gain) in piece.moveOvertones) {
                    over += sin(2.0 * PI * piece.moveBaseFreq * pitchScale * mult * t) * gain * exp(-t * 22.0)
                }
                (sub + over).coerceIn(-1.2, 1.2) * env
            }
            SynthMode.OCARINA -> {
                // Breath-soft pure harmonic flute tone with gentle vibrato
                val vib = 1.0 + sin(2.0 * PI * 6.0 * t) * 0.012
                val attack = 1.0 - exp(-t * 95.0)
                var s = sin(2.0 * PI * piece.moveBaseFreq * pitchScale * vib * t) * 0.76
                for ((mult, gain) in piece.moveOvertones) {
                    s += sin(2.0 * PI * piece.moveBaseFreq * pitchScale * mult * vib * t) * gain
                }
                s * attack * env
            }
            SynthMode.ORGANIC -> {
                val drop = piece.moveBaseFreq * pitchScale - (t * 420.0).coerceAtMost(95.0)
                var s = sin(2.0 * PI * drop * t) * 0.74
                for ((mult, gain) in piece.moveOvertones) {
                    s += sin(2.0 * PI * piece.moveBaseFreq * pitchScale * mult * t) * gain * exp(-t * 60.0)
                }
                s * env
            }
            SynthMode.STONE -> {
                var s = sin(2.0 * PI * piece.moveBaseFreq * pitchScale * t) * 0.65
                for ((mult, gain) in piece.moveOvertones) {
                    s += sin(2.0 * PI * piece.moveBaseFreq * pitchScale * mult * t) * gain * exp(-t * 48.0)
                }
                s * env
            }
            SynthMode.METALLIC, SynthMode.CHIME, SynthMode.CRYSTAL -> {
                var s = sin(2.0 * PI * piece.moveBaseFreq * pitchScale * t) * 0.58
                for ((mult, gain) in piece.moveOvertones) {
                    s += sin(2.0 * PI * piece.moveBaseFreq * pitchScale * mult * t) * gain * exp(-t * (piece.decayRate * 0.78))
                }
                s * env
            }
        }
    }

    private fun synthShieldBreak(board: BoardAcoustic, piece: PieceTimbre): ShortArray {
        val len = (SAMPLE_RATE * 0.28).toInt()
        return ShortArray(len) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            val env = exp(-t * 12.0)
            var ring = 0.0
            for ((idx, freq) in piece.shieldFreqs.withIndex()) {
                ring += sin(2.0 * PI * freq * t) * (0.40 / (idx + 1).toDouble().coerceAtLeast(1.0))
            }
            val impact = sin(2.0 * PI * board.resonanceFreq * t) * 0.36 * exp(-t * 44.0)
            clampToShort((ring * env + impact) * 0.85)
        }
    }

    private fun synthCrown(piece: PieceTimbre): ShortArray {
        val len = (SAMPLE_RATE * 0.42).toInt()
        return ShortArray(len) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            var sum = 0.0
            piece.crownNotes.forEachIndexed { idx, freq ->
                val nt = t - idx * 0.072
                if (nt >= 0.0) {
                    val env = exp(-nt * 8.8) * (1.0 - exp(-nt * 180.0))
                    val harmonic = when (piece.synthMode) {
                        SynthMode.CYBER -> sin(2.0 * PI * freq * nt) * 0.65 + sin(2.0 * PI * freq * 3.0 * nt) * 0.16
                        SynthMode.METALLIC -> sin(2.0 * PI * freq * nt) * 0.62 + sin(2.0 * PI * freq * 2.01 * nt) * 0.26
                        else -> sin(2.0 * PI * freq * nt) * 0.68 + sin(2.0 * PI * freq * 2.0 * nt) * 0.20
                    }
                    sum += harmonic * env
                }
            }
            clampToShort(sum * 0.52)
        }
    }

    private fun synthWin(piece: PieceTimbre): ShortArray {
        val len = (SAMPLE_RATE * 0.58).toInt()
        return ShortArray(len) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            var sum = 0.0
            piece.winNotes.forEachIndexed { idx, freq ->
                val nt = t - idx * 0.088
                if (nt >= 0.0) {
                    val env = exp(-nt * 7.0) * (1.0 - exp(-nt * 180.0))
                    sum += (sin(2.0 * PI * freq * nt) * 0.70 + sin(2.0 * PI * freq * 2.0 * nt) * 0.18) * env
                }
            }
            clampToShort(sum * 0.50)
        }
    }

    private fun synthLose(piece: PieceTimbre): ShortArray {
        val len = (SAMPLE_RATE * 0.44).toInt()
        return ShortArray(len) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            var sum = 0.0
            piece.loseNotes.forEachIndexed { idx, freq ->
                val nt = t - idx * 0.16
                if (nt >= 0.0) {
                    val env = exp(-nt * 8.0) * (1.0 - exp(-nt * 140.0))
                    sum += sin(2.0 * PI * freq * nt) * 0.72 * env
                }
            }
            clampToShort(sum * 0.65)
        }
    }

    private fun clampToShort(sample: Double): Short =
        (sample.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()

    private fun writeWavFile(file: File, samples: ShortArray, sampleRate: Int) {
        val dataSize = samples.size * 2
        val byteBuffer = ByteBuffer.allocate(44 + dataSize).order(ByteOrder.LITTLE_ENDIAN)
        byteBuffer.put("RIFF".toByteArray(Charsets.US_ASCII))
        byteBuffer.putInt(36 + dataSize)
        byteBuffer.put("WAVE".toByteArray(Charsets.US_ASCII))
        byteBuffer.put("fmt ".toByteArray(Charsets.US_ASCII))
        byteBuffer.putInt(16)
        byteBuffer.putShort(1.toShort())
        byteBuffer.putShort(1.toShort())
        byteBuffer.putInt(sampleRate)
        byteBuffer.putInt(sampleRate * 2)
        byteBuffer.putShort(2.toShort())
        byteBuffer.putShort(16.toShort())
        byteBuffer.put("data".toByteArray(Charsets.US_ASCII))
        byteBuffer.putInt(dataSize)
        for (s in samples) {
            byteBuffer.putShort(s)
        }
        FileOutputStream(file).use { out ->
            out.write(byteBuffer.array())
        }
    }

    private companion object {
        const val TAG = "SoundEffectsManager"
        const val SAMPLE_RATE = 22050
    }
}
