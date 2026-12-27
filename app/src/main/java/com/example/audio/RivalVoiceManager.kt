package com.example.audio

import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import androidx.core.content.edit
import java.io.File
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong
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
    val pieceId: Int? = null,
    val id: Long = System.nanoTime(),
)

data class InstalledVoiceOption(
    val name: String,
    val displayLabel: String,
    val qualityLabel: String,
)

enum class RivalMood(val label: String) {
    TEASING("Teasing"),
    JEALOUS("Jealous"),
    BLUSHING("Blushing"),
    SMUG("Smug"),
    DRAMATIC("Dramatic"),
}

enum class RivalUiTrigger {
    ACTIVATE_YANDERE,
    HOME_GREET,
    PLAY_MODE_PICK,
    SKINS_BROWSE,
    RIVAL_EQUIP_PLAYER,
    RIVAL_EQUIP_OPPONENT,
    MENU_PEEK,
    POKE_PLAYER,
    POKE_OPPONENT,
}

data class RivalUiReactionEvent(
    val speaker: RivalSpeaker,
    val line: String,
    val mood: RivalMood,
    val trigger: RivalUiTrigger,
    val id: Long = System.nanoTime(),
)

data class RivalCutInEvent(
    val speaker: RivalSpeaker,
    val text: String,
    val badge: String,
    val mood: RivalMood,
    val id: Long = System.nanoTime(),
    val armorBroken: Boolean = false,
    val armorBreakStage: Int = 0,
    val victimSpeaker: RivalSpeaker? = null,
)

/**
 * Computes discrete armor-break stage (0 = intact, 4 = critical break)
 * from the number of pieces a side has lost in the current match.
 */
fun armorBreakStageForLosses(piecesLost: Int): Int = when {
    piecesLost <= 0 -> 0
    piecesLost <= 2 -> 1
    piecesLost <= 5 -> 2
    piecesLost <= 8 -> 3
    else -> 4
}

/**
 * Returns remaining visual armor integrity (0.08..1.0) for the 4-plate HUD bar.
 */
fun armorIntegrityFraction(piecesLost: Int, maxPieces: Int = 12): Float =
    (1f - piecesLost.coerceAtLeast(0) / maxPieces.coerceAtLeast(1).toFloat()).coerceIn(0.08f, 1f)

/**
 * Curated M18+ fantasy anime rivalry banter where the player's armored knight
 * and opponent's armored knight playfully flirt, tease, and fight over the player's attention.
 * Written with lively punctuation and short beats for natural TTS intonation.
 */
object RivalVoiceBank {

    val unlockPlayerLine = "Oh! You finally came for me! ... Don't you dare look away now!"
    val unlockOpponentLine = "Hold on! Excuse me, Commander... their eyes belong on me!"

    private val playerCaptureLines = listOf(
        "Hey! Eyes on my sword—and me!",
        "Mine! Back off from my Commander!",
        "Hands off... they're watching me!",
        "Stay back—I'm winning their favor tonight!",
        "Gotcha! Did you see that move for me?",
        "Nuh-uh, I'm not sharing this victory!",
    )

    private val playerComboLines = listOf(
        "Look at me! Only me, Commander!",
        "Take that... and that! Still watching?",
        "Nobody else gets to impress you!",
        "Stop trying to steal their heart!",
    )

    private val playerHighComboLines = listOf(
        "All mine! Every single move—just for you!",
        "My armor's glowing just to make you blush!",
        "Just you and me tonight... nobody else!",
    )

    private val opponentCaptureLines = listOf(
        "Hmph! Cute try... mine now, darling!",
        "Back off! They're clearly rooting for me!",
        "Oh please, you can't resist looking my way!",
        "Too slow! I stole a piece—and your focus!",
        "Stop hogging their attention!",
        "Oops... did that make your heart race?",
    )

    private val opponentRetortLines = listOf(
        "Hey! That wasn't fair—stop flattering them!",
        "Don't celebrate yet! Watch me next!",
        "They were totally admiring my cape just now!",
    )

    private val playerArmorBreakLines = listOf(
        "Ack—my pauldron! D-don't stare, Commander!",
        "Hey! That cracked my guard... eyes up here!",
        "Nngh! My armor broke, not my devotion!",
        "S-stop blushing! I'll win that piece right back!",
    )

    private val opponentArmorBreakLines = listOf(
        "Kyah! My breastplate—you're enjoying this, aren't you?",
        "Hmph! Fine, a scratch on my armor... look closer then!",
        "Oh! A direct hit... naughty Commander, aiming right there!",
        "Tch! My guard shattered! Don't dare blink now!",
    )

    fun armorBreakLine(victim: RivalSpeaker, stage: Int): String {
        val pool = if (victim == RivalSpeaker.PLAYER) playerArmorBreakLines else opponentArmorBreakLines
        return pool[stage.coerceAtLeast(0) % pool.size]
    }

    private val yandereActivatePlayerLines = listOf(
        "Oh... you switched everything just for us? My heart's racing!",
        "Finally! Now every screen in this kingdom belongs to me!",
    )

    private val yandereActivateOpponentLines = listOf(
        "Mmm, velvet rose? Good taste... you're definitely here for me.",
        "Oh, turning on Yandere Mode? Careful—I don't let go easily!",
    )

    private val homeGreetPlayerLines = listOf(
        "Welcome back! Admit it—you came straight to see me!",
        "I waited right here in full armor... compliment me already!",
        "Picking your next battle? Take me with you, Commander!",
    )

    private val homeGreetOpponentLines = listOf(
        "Staring at the title screen? You were looking for me, weren't you?",
        "Don't keep me waiting on the board tonight, darling!",
        "One match... or ten? I'm fine keeping you all to myself.",
    )

    private val playModePlayerLines = listOf(
        "Ooo, starting a match? Watch me shine for you!",
        "I'll guard every square... just promise you'll watch me!",
    )

    private val playModeOpponentLines = listOf(
        "Stepping onto my board again? How bold of you!",
        "Don't blame me if I play a little recklessly to impress you.",
    )

    private val skinsBrowsePlayerLines = listOf(
        "Shopping for outfits? You already love how this armor fits me!",
        "Picking something flashy? Just don't replace me too fast!",
    )

    private val skinsBrowseOpponentLines = listOf(
        "Ooh, browsing skins? Look closely at my side first!",
        "If you unlock another knight, I'm going to be jealous...",
    )

    private val menuPeekPlayerLines = listOf(
        "Hey! Why are you peeking at menus instead of me?",
        "Checking stats? My favorite number is how often you tap me!",
        "Adjusting settings? Just don't mute my voice, okay?",
    )

    private val menuPeekOpponentLines = listOf(
        "Opening settings? Hoping to turn me down? Nice try!",
        "Reading achievements? The best prize is already right here!",
        "Looking away from the board already? Come back here!",
    )

    private val pokePlayerLines = listOf(
        "H-hey! Right on my breastplate?! ...Do it again!",
        "Eep! Careful where you poke, Commander... I'm blushing!",
        "Keep tapping like that and I won't let you leave the screen!",
        "You really like getting my attention, don't you?",
    )

    private val pokeOpponentLines = listOf(
        "Oh my—tapping me directly? Bold move, sweetheart!",
        "Hmph! Quit poking my armor unless you mean it!",
        "Careful... keep poking and I'll claim you as my prize!",
        "Mmm, blushing? Good. Now watch my next move.",
    )

    fun playerCaptureLine(combo: Int): String = when {
        combo >= 5 -> playerHighComboLines.random(Random)
        combo >= 2 -> playerComboLines.random(Random)
        else -> playerCaptureLines.random(Random)
    }

    fun opponentCaptureLine(): String = opponentCaptureLines.random(Random)

    fun opponentRetort(): String = opponentRetortLines.random(Random)

    fun playerCrownLine(): String = "Crown me! ... Now bow to your favorite knight!"

    fun opponentCrownLine(): String = "Oh, a crown? Now you really can't take your eyes off me!"

    fun winLine(): String = "We won! Come closer—I earned my reward!"

    fun loseLine(): String = "Ha! Told you they liked my style better!"

    fun storePreviewLines(): Pair<RivalVoiceCue, RivalVoiceCue> =
        RivalVoiceCue(RivalSpeaker.PLAYER, "Eyes on me! Stop staring at her!", queueAfterCurrent = false) to
            RivalVoiceCue(RivalSpeaker.OPPONENT, "In your dreams! ... They're totally mine!", queueAfterCurrent = true)

    fun uiReactionFor(trigger: RivalUiTrigger): RivalUiReactionEvent = when (trigger) {
        RivalUiTrigger.ACTIVATE_YANDERE -> if (Random.nextBoolean()) {
            RivalUiReactionEvent(RivalSpeaker.PLAYER, yandereActivatePlayerLines.random(Random), RivalMood.BLUSHING, trigger)
        } else {
            RivalUiReactionEvent(RivalSpeaker.OPPONENT, yandereActivateOpponentLines.random(Random), RivalMood.TEASING, trigger)
        }
        RivalUiTrigger.HOME_GREET -> if (Random.nextBoolean()) {
            RivalUiReactionEvent(RivalSpeaker.PLAYER, homeGreetPlayerLines.random(Random), RivalMood.BLUSHING, trigger)
        } else {
            RivalUiReactionEvent(RivalSpeaker.OPPONENT, homeGreetOpponentLines.random(Random), RivalMood.TEASING, trigger)
        }
        RivalUiTrigger.PLAY_MODE_PICK -> if (Random.nextBoolean()) {
            RivalUiReactionEvent(RivalSpeaker.PLAYER, playModePlayerLines.random(Random), RivalMood.DRAMATIC, trigger)
        } else {
            RivalUiReactionEvent(RivalSpeaker.OPPONENT, playModeOpponentLines.random(Random), RivalMood.SMUG, trigger)
        }
        RivalUiTrigger.SKINS_BROWSE -> if (Random.nextBoolean()) {
            RivalUiReactionEvent(RivalSpeaker.PLAYER, skinsBrowsePlayerLines.random(Random), RivalMood.JEALOUS, trigger)
        } else {
            RivalUiReactionEvent(RivalSpeaker.OPPONENT, skinsBrowseOpponentLines.random(Random), RivalMood.TEASING, trigger)
        }
        RivalUiTrigger.RIVAL_EQUIP_PLAYER -> RivalUiReactionEvent(
            RivalSpeaker.PLAYER,
            "You picked me! I knew I was your favorite!",
            RivalMood.BLUSHING,
            trigger,
        )
        RivalUiTrigger.RIVAL_EQUIP_OPPONENT -> RivalUiReactionEvent(
            RivalSpeaker.OPPONENT,
            "Wise choice, Commander... now I have your full attention!",
            RivalMood.SMUG,
            trigger,
        )
        RivalUiTrigger.MENU_PEEK -> if (Random.nextBoolean()) {
            RivalUiReactionEvent(RivalSpeaker.PLAYER, menuPeekPlayerLines.random(Random), RivalMood.JEALOUS, trigger)
        } else {
            RivalUiReactionEvent(RivalSpeaker.OPPONENT, menuPeekOpponentLines.random(Random), RivalMood.TEASING, trigger)
        }
        RivalUiTrigger.POKE_PLAYER -> RivalUiReactionEvent(
            RivalSpeaker.PLAYER,
            pokePlayerLines.random(Random),
            RivalMood.BLUSHING,
            trigger,
        )
        RivalUiTrigger.POKE_OPPONENT -> RivalUiReactionEvent(
            RivalSpeaker.OPPONENT,
            pokeOpponentLines.random(Random),
            RivalMood.TEASING,
            trigger,
        )
    }
}

/**
 * Offline on-device TextToSpeech manager supplying two expressive, distinct
 * female rivalry voices (Player pieces vs Opponent pieces) with:
 *  - Highest-quality local voice ranking (prefers Google Neural/High voices)
 *  - Distinct accent/timbre pairing inside natural human pitch sweet spots
 *  - Warm studio DSP polish + booth reflection + anime sparkle/pluck chimes
 *  - On-disk polished WAV cache for snappy zero-latency replays
 */
class RivalVoiceManager(context: Context) {

    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private val cacheDir = File(appContext.cacheDir, "rival_voices_v2").apply { mkdirs() }
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private var tts: TextToSpeech? = null
    private var isReady = false
    private var released = false
    private var enabled = true
    private var usingDistinctVoices = false

    private var playerVoice: Voice? = null
    private var opponentVoice: Voice? = null
    private var rankedVoices: List<Voice> = emptyList()

    private val pendingCues = mutableListOf<RivalVoiceCue>()
    private val activePlaybackQueue = ArrayDeque<File>()
    private val pendingSynthCues = ConcurrentHashMap<String, SynthRequest>()
    private var currentPlayer: MediaPlayer? = null
    private val generation = AtomicLong(0L)

    private data class SynthRequest(
        val cue: RivalVoiceCue,
        val rawFile: File,
        val polishedFile: File,
        val gen: Long,
        val fallbackOnError: Boolean,
    )

    init {
        initEngine(preferGoogle = true)
    }

    private fun initEngine(preferGoogle: Boolean) {
        runCatching {
            val listener = TextToSpeech.OnInitListener { status ->
                if (released) return@OnInitListener
                if (status == TextToSpeech.SUCCESS) {
                    val engine = tts ?: return@OnInitListener
                    configureEngine(engine)
                    isReady = true
                    flushPending()
                } else if (preferGoogle) {
                    // Retry cleanly with the device default TTS engine if Google TTS isn't installed
                    runCatching { tts?.shutdown() }
                    tts = null
                    initEngine(preferGoogle = false)
                }
            }
            tts = if (preferGoogle) {
                TextToSpeech(appContext, listener, GOOGLE_TTS_PACKAGE)
            } else {
                TextToSpeech(appContext, listener)
            }
        }
    }

    private fun configureEngine(engine: TextToSpeech) {
        runCatching {
            engine.language = Locale.US
            engine.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build(),
            )
            engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) = Unit

                override fun onDone(utteranceId: String?) {
                    val id = utteranceId ?: return
                    val req = pendingSynthCues.remove(id) ?: return
                    if (released || !enabled || req.gen != generation.get()) {
                        req.rawFile.delete()
                        return
                    }
                    // Polish raw TTS WAV off the main thread so gameplay stays silky 60fps
                    Thread {
                        val polishedOk = VocalPolishProcessor.polishWavInPlace(
                            rawFile = req.rawFile,
                            outFile = req.polishedFile,
                            speaker = req.cue.speaker,
                            combo = req.cue.combo,
                            includeSting = true,
                        )
                        req.rawFile.delete()
                        mainHandler.post {
                            if (released || !enabled || req.gen != generation.get()) return@post
                            if (polishedOk && req.polishedFile.exists()) {
                                enqueueAndPlayFile(req.polishedFile, req.cue.queueAfterCurrent)
                            } else if (req.fallbackOnError) {
                                speakDirectFallback(req.cue)
                            }
                        }
                    }.start()
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    handleSynthError(utteranceId)
                }

                override fun onError(utteranceId: String?, errorCode: Int) {
                    handleSynthError(utteranceId)
                }
            })
            pickTwoDistinctVoices(engine)
        }
    }

    private fun handleSynthError(utteranceId: String?) {
        val id = utteranceId ?: return
        val req = pendingSynthCues.remove(id) ?: return
        req.rawFile.delete()
        mainHandler.post {
            if (!released && enabled && req.gen == generation.get() && req.fallbackOnError) {
                speakDirectFallback(req.cue)
            }
        }
    }

    fun setEnabled(enabled: Boolean) {
        this.enabled = enabled
        if (!enabled) {
            stopAll()
        }
    }

    fun reloadFromPrefs() {
        val engine = tts ?: return
        if (isReady && !released) {
            pickTwoDistinctVoices(engine)
        }
    }

    fun speak(cue: RivalVoiceCue) {
        if (!enabled || released) return
        if (!isReady) {
            if (!cue.queueAfterCurrent) pendingCues.clear()
            if (pendingCues.size < 4) pendingCues += cue
            return
        }
        dispatchCue(cue)
    }

    fun getInstalledVoiceOptions(): List<InstalledVoiceOption> = rankedVoices.map { v ->
        val localeTag = listOfNotNull(
            v.locale.displayCountry.takeIf { it.isNotBlank() },
        ).firstOrNull() ?: v.locale.language.uppercase(Locale.ROOT)
        val prettyQuality = when {
            v.quality >= Voice.QUALITY_VERY_HIGH -> "HD Neural"
            v.quality >= Voice.QUALITY_HIGH -> "High"
            v.quality >= Voice.QUALITY_NORMAL -> "Standard"
            else -> "Basic"
        }
        val shortName = v.name
            .substringAfterLast('-')
            .replace('_', ' ')
            .uppercase(Locale.ROOT)
            .take(8)
        InstalledVoiceOption(
            name = v.name,
            displayLabel = "$localeTag • $shortName",
            qualityLabel = prettyQuality,
        )
    }

    fun selectedPlayerVoiceName(): String? = playerVoice?.name
    fun selectedOpponentVoiceName(): String? = opponentVoice?.name

    fun setPlayerVoice(name: String) {
        val match = rankedVoices.firstOrNull { it.name == name } ?: return
        playerVoice = match
        usingDistinctVoices = playerVoice?.name != opponentVoice?.name
        prefs.edit(commit = true) { putString(KEY_PLAYER_VOICE, name) }
        clearCachedWavs()
    }

    fun setOpponentVoice(name: String) {
        val match = rankedVoices.firstOrNull { it.name == name } ?: return
        opponentVoice = match
        usingDistinctVoices = playerVoice?.name != opponentVoice?.name
        prefs.edit(commit = true) { putString(KEY_OPPONENT_VOICE, name) }
        clearCachedWavs()
    }

    private fun clearCachedWavs() {
        runCatching {
            cacheDir.listFiles()?.forEach { it.delete() }
        }
    }

    private fun stopAll() {
        generation.incrementAndGet()
        pendingCues.clear()
        pendingSynthCues.clear()
        activePlaybackQueue.clear()
        runCatching { tts?.stop() }
        releaseMediaPlayer()
    }

    private fun flushPending() {
        val copy = pendingCues.toList()
        pendingCues.clear()
        if (!enabled) return
        copy.forEach(::dispatchCue)
    }

    private fun dispatchCue(cue: RivalVoiceCue) {
        val engine = tts ?: return
        val activeGen = if (cue.queueAfterCurrent) {
            generation.get()
        } else {
            val nextGen = generation.incrementAndGet()
            activePlaybackQueue.clear()
            pendingSynthCues.clear()
            runCatching { engine.stop() }
            releaseMediaPlayer()
            nextGen
        }

        val voice = if (cue.speaker == RivalSpeaker.PLAYER) playerVoice else opponentVoice
        val comboBucket = when {
            cue.combo >= 5 -> 2
            cue.combo >= 2 -> 1
            else -> 0
        }
        val cacheKey = "${cue.speaker.name}_${voice?.name ?: "def"}_c${comboBucket}_${cue.text.hashCode()}"
        val polishedFile = File(cacheDir, "$cacheKey.wav")

        if (polishedFile.exists() && polishedFile.length() > 128L) {
            enqueueAndPlayFile(polishedFile, cue.queueAfterCurrent)
            return
        }

        val rawFile = File(cacheDir, "${cacheKey}_raw_${cue.id}.wav")
        val utteranceId = "synth_${cue.id}"

        runCatching {
            applyNaturalProsody(engine, cue.speaker, cue.combo, voice)
            val request = SynthRequest(
                cue = cue,
                rawFile = rawFile,
                polishedFile = polishedFile,
                gen = activeGen,
                fallbackOnError = true,
            )
            pendingSynthCues[utteranceId] = request
            val cleanText = cue.text.replace("...", ",")
            val res = engine.synthesizeToFile(cleanText, null, rawFile, utteranceId)
            if (res != TextToSpeech.SUCCESS) {
                pendingSynthCues.remove(utteranceId)
                rawFile.delete()
                speakDirectFallback(cue)
            }
        }.onFailure {
            pendingSynthCues.remove(utteranceId)
            rawFile.delete()
            speakDirectFallback(cue)
        }
    }

    private fun applyNaturalProsody(
        engine: TextToSpeech,
        speaker: RivalSpeaker,
        combo: Int,
        voice: Voice?,
    ) {
        if (voice != null) {
            engine.voice = voice
        }
        val comboLift = (combo.coerceIn(0, 8) * 0.008f)
        when (speaker) {
            RivalSpeaker.PLAYER -> {
                // Keep shifts subtle so Google Neural / system voices stay warm & human, never chipmunk-robotic
                val basePitch = if (usingDistinctVoices) 1.07f else 1.13f
                engine.setPitch(basePitch + comboLift)
                engine.setSpeechRate(1.04f + comboLift * 0.6f)
            }
            RivalSpeaker.OPPONENT -> {
                val basePitch = if (usingDistinctVoices) 0.96f else 0.93f
                engine.setPitch(basePitch)
                engine.setSpeechRate(0.98f)
            }
        }
    }

    private fun speakDirectFallback(cue: RivalVoiceCue) {
        val engine = tts ?: return
        runCatching {
            val voice = if (cue.speaker == RivalSpeaker.PLAYER) playerVoice else opponentVoice
            applyNaturalProsody(engine, cue.speaker, cue.combo, voice)
            val parts = cue.text.split("...").map { it.trim() }.filter { it.isNotEmpty() }
            parts.forEachIndexed { idx, part ->
                val mode = if (idx == 0 && !cue.queueAfterCurrent) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
                engine.speak(part, mode, null, "rival_fb_${cue.id}_$idx")
                if (idx < parts.lastIndex) {
                    engine.playSilentUtterance(135L, TextToSpeech.QUEUE_ADD, "rival_pause_${cue.id}_$idx")
                }
            }
        }
    }

    private fun enqueueAndPlayFile(file: File, queueAfterCurrent: Boolean) {
        if (!enabled || released) return
        if (!queueAfterCurrent) {
            activePlaybackQueue.clear()
            releaseMediaPlayer()
        }
        activePlaybackQueue.addLast(file)
        if (currentPlayer == null) {
            playNextFromQueue()
        }
    }

    private fun playNextFromQueue() {
        val next = activePlaybackQueue.removeFirstOrNull() ?: return
        if (!enabled || released || !next.exists()) {
            releaseMediaPlayer()
            return
        }
        runCatching {
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build(),
                )
                setDataSource(next.absolutePath)
                setOnCompletionListener {
                    releaseMediaPlayer()
                    playNextFromQueue()
                }
                setOnErrorListener { _, _, _ ->
                    releaseMediaPlayer()
                    playNextFromQueue()
                    true
                }
                prepare()
                start()
            }
            currentPlayer = mp
        }.onFailure {
            releaseMediaPlayer()
            playNextFromQueue()
        }
    }

    private fun releaseMediaPlayer() {
        runCatching {
            currentPlayer?.stop()
        }
        runCatching {
            currentPlayer?.release()
        }
        currentPlayer = null
    }

    private fun pickTwoDistinctVoices(engine: TextToSpeech) {
        val allEnglish = engine.voices.orEmpty()
            .filter { !it.isNetworkConnectionRequired && it.locale.language == Locale.ENGLISH.language }
        if (allEnglish.isEmpty()) return

        val femaleHints = listOf(
            "female", "sfg", "tpf", "iog", "f00", "f01", "f02",
            "samantha", "aria", "jenny", "emma", "amy", "karen",
            "moira", "tessa", "joanna", "kendra", "olivia", "ava", "zoe",
            "lisa", "sarah", "victoria", "rachel", "kate", "serena",
        )
        val maleHints = listOf(
            "male", "_m", "-m", "tom", "daniel", "alex", "matthew",
            "brian", "tpd", "iol", "ion", "guy", "david", "james", "ryan",
        )
        val roboticHints = listOf("espeak", "pico", "mbrola", "classic", "compact", "basic")

        rankedVoices = allEnglish.sortedByDescending { v ->
            val lower = v.name.lowercase(Locale.ROOT)
            val qualityScore = when {
                v.quality >= Voice.QUALITY_VERY_HIGH -> 500
                v.quality >= Voice.QUALITY_HIGH -> 400
                v.quality >= Voice.QUALITY_NORMAL -> 200
                else -> 0
            }
            val isFemale = femaleHints.any { lower.contains(it) } && !lower.contains("male")
            val isMale = maleHints.any { lower.contains(it) } && !isFemale
            val isRobotic = roboticHints.any { lower.contains(it) }
            val localeBonus = when (v.locale.country.uppercase(Locale.ROOT)) {
                "US" -> 24
                "GB" -> 20
                "AU" -> 16
                else -> 8
            }
            val genderBonus = when {
                isFemale -> 60
                isMale -> -45
                else -> 0
            }
            qualityScore + genderBonus + localeBonus + (if (isRobotic) -180 else 0) +
                (if (v.latency <= Voice.LATENCY_NORMAL) 10 else 0)
        }

        val savedPlayer = prefs.getString(KEY_PLAYER_VOICE, null)
        val savedOpponent = prefs.getString(KEY_OPPONENT_VOICE, null)

        playerVoice = rankedVoices.firstOrNull { it.name == savedPlayer } ?: rankedVoices.firstOrNull()
        opponentVoice = rankedVoices.firstOrNull { it.name == savedOpponent }
            ?: rankedVoices.firstOrNull { it.name != playerVoice?.name && it.locale.country != playerVoice?.locale?.country }
            ?: rankedVoices.firstOrNull { it.name != playerVoice?.name }
            ?: playerVoice
        usingDistinctVoices = playerVoice != null && opponentVoice != null && playerVoice?.name != opponentVoice?.name
    }

    fun release() {
        released = true
        stopAll()
        runCatching { tts?.shutdown() }
        tts = null
    }

    companion object {
        private const val GOOGLE_TTS_PACKAGE = "com.google.android.tts"
        private const val PREFS_NAME = "rogue_checkers_rival_voices_v1"
        private const val KEY_PLAYER_VOICE = "player_voice_name"
        private const val KEY_OPPONENT_VOICE = "opponent_voice_name"

        fun openAndroidTtsSettings(context: Context) {
            runCatching {
                val intent = Intent("com.android.settings.TTS_SETTINGS").apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
            }
        }
    }
}
