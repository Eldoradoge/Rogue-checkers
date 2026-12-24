package com.example.audio

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.Voice
import java.util.Locale
import kotlin.random.Random

enum class RivalSpeaker {
    PLAYER,
    OPPONENT,
}

data class RivalVoiceCue(
    val speaker: RivalSpeaker,
    val text: String,
    val combo: Int = 0,
    val queueAfterCurrent: Boolean = false,
    val id: Long = System.nanoTime(),
)

/**
 * Curated PG-13 comedy banter where the player's pieces and opponent's pieces
 * playfully argue over who gets the player's attention.
 */
object RivalVoiceBank {

    val unlockPlayerLine = "Oh! You found us! You're mine now!"
    val unlockOpponentLine = "Hey! Excuse me, they belong with me!"

    private val playerCaptureLines = listOf(
        "Take that!",
        "They're mine!",
        "Hands off my player!",
        "Stay away from them!",
        "My turn, back off!",
        "I'm not sharing!",
    )

    private val playerComboLines = listOf(
        "Look at me, only me!",
        "Take that! And that!",
        "Nobody else gets you!",
        "Stop trying to steal them!",
    )

    private val playerHighComboLines = listOf(
        "Mine! All mine! Forever!",
        "See how hard I'm fighting for you?",
        "Just you and me, nobody else!",
    )

    private val opponentCaptureLines = listOf(
        "Nice try! Mine now!",
        "Back off, they're with me!",
        "You can't have them!",
        "Hmph, too slow!",
        "Stop hogging their attention!",
        "Oops, I took that!",
    )

    private val opponentRetortLines = listOf(
        "Hey! That wasn't fair!",
        "Don't celebrate yet!",
        "They were looking at me!",
    )

    fun playerCaptureLine(combo: Int): String = when {
        combo >= 5 -> playerHighComboLines.random(Random)
        combo >= 2 -> playerComboLines.random(Random)
        else -> playerCaptureLines.random(Random)
    }

    fun opponentCaptureLine(): String = opponentCaptureLines.random(Random)

    fun opponentRetort(): String = opponentRetortLines.random(Random)

    fun playerCrownLine(): String = "Crown me! They picked me!"

    fun opponentCrownLine(): String = "Watch out, I'm winning them over!"

    fun winLine(): String = "We win! They chose me!"

    fun loseLine(): String = "Ha! Told you they liked me better!"

    fun storePreviewLines(): Pair<RivalVoiceCue, RivalVoiceCue> =
        RivalVoiceCue(RivalSpeaker.PLAYER, "They're mine! Stop staring!", queueAfterCurrent = false) to
            RivalVoiceCue(RivalSpeaker.OPPONENT, "In your dreams! Take that!", queueAfterCurrent = true)
}

/**
 * Offline on-device TextToSpeech manager supplying two distinct female rivalry voices
 * (Player pieces vs Opponent pieces) with zero network access or API keys.
 */
class RivalVoiceManager(context: Context) {

    private var tts: TextToSpeech? = null
    private var isReady = false
    private var released = false
    private var enabled = true

    private var playerVoice: Voice? = null
    private var opponentVoice: Voice? = null
    private val pendingCues = mutableListOf<RivalVoiceCue>()

    init {
        runCatching {
            tts = TextToSpeech(context.applicationContext) { status ->
                if (released) return@TextToSpeech
                if (status == TextToSpeech.SUCCESS) {
                    val engine = tts ?: return@TextToSpeech
                    runCatching {
                        engine.language = Locale.US
                        pickTwoDistinctVoices(engine)
                    }
                    isReady = true
                    flushPending()
                }
            }
        }
    }

    fun setEnabled(enabled: Boolean) {
        this.enabled = enabled
        if (!enabled) {
            runCatching { tts?.stop() }
            pendingCues.clear()
        }
    }

    fun speak(cue: RivalVoiceCue) {
        if (!enabled || released) return
        if (!isReady) {
            if (!cue.queueAfterCurrent) pendingCues.clear()
            if (pendingCues.size < 4) pendingCues += cue
            return
        }
        speakInternal(cue)
    }

    private fun flushPending() {
        val copy = pendingCues.toList()
        pendingCues.clear()
        if (!enabled) return
        copy.forEach(::speakInternal)
    }

    private fun speakInternal(cue: RivalVoiceCue) {
        val engine = tts ?: return
        runCatching {
            when (cue.speaker) {
                RivalSpeaker.PLAYER -> {
                    playerVoice?.let { engine.voice = it }
                    val comboBoost = (cue.combo.coerceIn(0, 8) * 0.02f)
                    engine.setPitch(1.28f + comboBoost)
                    engine.setSpeechRate(1.08f + comboBoost * 0.5f)
                }
                RivalSpeaker.OPPONENT -> {
                    opponentVoice?.let { engine.voice = it }
                    engine.setPitch(0.84f)
                    engine.setSpeechRate(1.00f)
                }
            }
            val queueMode = if (cue.queueAfterCurrent) TextToSpeech.QUEUE_ADD else TextToSpeech.QUEUE_FLUSH
            engine.speak(cue.text, queueMode, null, "rival_${cue.id}")
        }
    }

    private fun pickTwoDistinctVoices(engine: TextToSpeech) {
        val allVoices = engine.voices.orEmpty()
            .filter { !it.isNetworkConnectionRequired && it.locale.language == Locale.ENGLISH.language }
        if (allVoices.isEmpty()) return

        // Prefer offline voices whose identifiers suggest female voices when available
        val femaleHints = listOf("female", "sfg", "tpf", "iom", "iog", "f00", "f01", "f02", "samantha", "karen", "moira", "tessa", "emma", "amy", "joanna", "kendra")
        val maleHints = listOf("male", "_m", "tom", "daniel", "alex", "matthew", "brian", "tpd", "iol", "ion")

        val ranked = allVoices.sortedByDescending { v ->
            val lower = v.name.lowercase(Locale.ROOT)
            val isFemale = femaleHints.any { lower.contains(it) } && !lower.contains("male")
            val isMale = maleHints.any { lower.contains(it) } && !isFemale
            val isUs = v.locale.country.equals("US", ignoreCase = true)
            (if (isFemale) 4 else if (isMale) -2 else 1) + (if (isUs) 2 else 0)
        }

        playerVoice = ranked.firstOrNull()
        opponentVoice = ranked.firstOrNull { it.name != playerVoice?.name } ?: playerVoice
    }

    fun release() {
        released = true
        pendingCues.clear()
        runCatching {
            tts?.stop()
            tts?.shutdown()
        }
        tts = null
    }
}
