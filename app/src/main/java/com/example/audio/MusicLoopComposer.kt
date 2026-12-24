package com.example.audio

import com.example.game.MusicLeadVoice
import com.example.game.MusicTrack
import com.example.game.MusicTrackStyle
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tanh
import kotlin.random.Random

/**
 * Pure Kotlin 16-bit synthesizer producing a unique, seamless 8-bar loop for each skin theme.
 */
object MusicLoopComposer {

    const val SAMPLE_RATE = 22_050
    private const val BARS = 8

    private data class ChordSeg(
        val startBeat: Double,
        val durBeats: Double,
        val bassMidi: Int,
        val pad: IntArray,
        val arp: IntArray,
    )

    private data class MelNote(
        val beat: Double,
        val dur: Double,
        val midi: Int,
        val gain: Float = 0.115f,
    )

    fun synthesize(track: MusicTrack): ShortArray {
        val sr = SAMPLE_RATE
        val beatSec = 60.0 / track.bpm.toDouble()
        val totalBeats = BARS * 4
        val totalFrames = (totalBeats * beatSec * sr).roundToInt()
        val mix = FloatArray(totalFrames)
        val rng = Random(track.seed * 7919 + 42)

        val (chords, melody) = scoreFor(track.style)

        // 1. Pad / Organ / Synth Bed + Bass + Arpeggios
        for (seg in chords) {
            val startF = (seg.startBeat * beatSec * sr).toInt()
            val durSec = seg.durBeats * beatSec
            val tailSec = if (track.drumStyle == "AMBIENT") 0.95 else 0.62
            val lenF = ((durSec + tailSec) * sr).toInt()
            val padGain = (if (track.drumStyle == "AMBIENT") 0.125f else 0.10f) /
                seg.pad.size.toFloat().pow(0.45f)

            for (midi in seg.pad) {
                val baseFreq = midiToHz(midi.toDouble())
                var p1 = rng.nextDouble() * 2.0 * PI
                var p2 = rng.nextDouble() * 2.0 * PI
                val detune = when (track.drumStyle) {
                    "SYNTH" -> 1.0055
                    "AMBIENT", "STORM" -> 1.0042
                    else -> 1.0030
                }
                for (i in 0 until lenF) {
                    val t = i.toDouble() / sr
                    val gt = (startF + i).toDouble() / sr
                    val wow = 1.0 + 0.0017 * sin(2.0 * PI * 0.29 * gt) +
                        0.0008 * sin(2.0 * PI * 4.5 * t)
                    val atk = (t / if (track.drumStyle == "AMBIENT") 0.34 else 0.16).coerceIn(0.0, 1.0)
                    val rel = if (t <= durSec) 1.0 else exp(-(t - durSec) * 3.8)
                    val s = when (track.leadVoice) {
                        MusicLeadVoice.BRASS_PULSE ->
                            sin(p1) * 0.45 + softPulse(p1, 0.35) * 0.32 + sin(p2 * 2.0) * 0.18
                        MusicLeadVoice.SYNTH_LEAD ->
                            triangleFromPhase(p1) * 0.48 + triangleFromPhase(p2) * 0.34 + sin(p1 * 2.0) * 0.18
                        else ->
                            sin(p1) * 0.62 + sin(p2) * 0.22 + sin(p1 * 2.0) * 0.10 + triangleFromPhase(p1) * 0.16
                    }
                    p1 += 2.0 * PI * baseFreq * wow / sr
                    p2 += 2.0 * PI * baseFreq * detune * wow / sr
                    mix[(startF + i) % totalFrames] += (s * atk * rel * padGain).toFloat()
                }
            }

            // Warm bass line
            val bassHits = when (track.drumStyle) {
                "SYNTH" -> if (seg.durBeats >= 4.0) doubleArrayOf(0.0, 0.5, 1.0, 1.5, 2.0, 2.5, 3.0, 3.5) else doubleArrayOf(0.0, 0.5, 1.0, 1.5)
                "INDUSTRIAL" -> if (seg.durBeats >= 4.0) doubleArrayOf(0.0, 0.75, 2.0, 2.75) else doubleArrayOf(0.0, 0.75)
                "AMBIENT" -> doubleArrayOf(0.0)
                else -> if (seg.durBeats >= 4.0) doubleArrayOf(0.0, 1.5, 2.5) else doubleArrayOf(0.0, 1.5)
            }
            val bassFreq = midiToHz(seg.bassMidi.toDouble())
            for ((idxHit, off) in bassHits.withIndex()) {
                val bStart = ((seg.startBeat + off) * beatSec * sr).toInt()
                val bDur = when (track.drumStyle) {
                    "SYNTH" -> beatSec * 0.42
                    "AMBIENT" -> seg.durBeats * beatSec * 0.95
                    else -> if (idxHit == 0) beatSec * 1.35 else beatSec * 0.85
                }
                val bLen = (bDur * sr).toInt()
                var bp = 0.0
                for (i in 0 until bLen) {
                    val t = i.toDouble() / sr
                    val atk = (t / 0.012).coerceIn(0.0, 1.0)
                    val dec = exp(-t * if (track.drumStyle == "SYNTH") 4.2 else if (track.drumStyle == "AMBIENT") 0.8 else 2.2)
                    val s = if (track.drumStyle == "INDUSTRIAL" || track.drumStyle == "SYNTH") {
                        sin(bp) * 0.60 + softPulse(bp, 0.25) * 0.30 + triangleFromPhase(bp) * 0.22
                    } else {
                        sin(bp) * 0.80 + sin(bp * 2.0) * 0.16 + triangleFromPhase(bp) * 0.14
                    }
                    bp += 2.0 * PI * bassFreq / sr
                    mix[(bStart + i) % totalFrames] += (s * atk * dec * track.bassGain).toFloat()
                }
            }

            // 16-bit arpeggios
            for ((step, arpMidi) in seg.arp.withIndex()) {
                val swing = if (step % 2 == 1) track.swingAmount else 0.0
                val nStart = ((seg.startBeat + step * 0.5 + swing) * beatSec * sr).toInt()
                val nLen = (if (track.drumStyle == "AMBIENT") 1.15 else 0.70) * sr
                val freq = midiToHz(arpMidi.toDouble())
                var ph = 0.0
                var phOct = 0.0
                val vel = track.arpGain * (0.86f + 0.14f * ((step + 1) % 2))
                for (i in 0 until nLen.toInt()) {
                    val t = i.toDouble() / sr
                    val atk = (t / 0.005).coerceIn(0.0, 1.0)
                    val env = atk * exp(-t * if (track.drumStyle == "AMBIENT") 3.4 else 5.8)
                    val raw = when (track.leadVoice) {
                        MusicLeadVoice.ICICLE_BELL, MusicLeadVoice.MUSIC_BOX ->
                            sin(ph) * 0.55 + sin(phOct) * 0.35 + sin(ph * 3.0) * 0.14
                        MusicLeadVoice.BRASS_PULSE, MusicLeadVoice.SYNTH_LEAD ->
                            softPulse(ph, 0.32) * 0.44 + triangleFromPhase(ph) * 0.42 + sin(phOct) * 0.14
                        else ->
                            triangleFromPhase(ph) * 0.58 + softPulse(ph, 0.28) * 0.28 + sin(phOct) * 0.14
                    }
                    val crushed = (raw * 18.0).roundToInt() / 18.0
                    val s = raw * 0.65 + crushed * 0.35
                    ph += 2.0 * PI * freq / sr
                    phOct += 2.0 * PI * freq * 2.0 / sr
                    mix[(nStart + i) % totalFrames] += (s * env * vel).toFloat()
                }
            }
        }

        // 2. Signature Lead Melody Voice
        for (note in melody) {
            val startF = (note.beat * beatSec * sr).toInt()
            val durSec = note.dur * beatSec
            val tailSec = if (track.leadVoice == MusicLeadVoice.MUSIC_BOX || track.leadVoice == MusicLeadVoice.ICICLE_BELL) 0.72 else 0.30
            val lenF = ((durSec + tailSec) * sr).toInt()
            val baseFreq = midiToHz(note.midi.toDouble())
            var ph = 0.0
            for (i in 0 until lenF) {
                val t = i.toDouble() / sr
                val gt = (startF + i).toDouble() / sr
                val vibDepth = ((t - 0.12) / 0.25).coerceIn(0.0, 1.0) * 0.0052
                val vib = 1.0 + vibDepth * sin(2.0 * PI * 5.2 * t) + 0.0014 * sin(2.0 * PI * 0.31 * gt)
                val s: Double
                val env: Double
                when (track.leadVoice) {
                    MusicLeadVoice.OCARINA -> {
                        val atk = (t / 0.055).coerceIn(0.0, 1.0)
                        env = atk * if (t <= durSec) 1.0 - 0.16 * (t / durSec) else 0.84 * exp(-(t - durSec) * 9.0)
                        val breath = if (t < 0.08) (rng.nextDouble() * 2.0 - 1.0) * 0.035 * (1.0 - t / 0.08) else 0.0
                        s = sin(ph) * 0.72 + triangleFromPhase(ph) * 0.20 + sin(ph * 2.0) * 0.08 + breath
                    }
                    MusicLeadVoice.RHODES -> {
                        val atk = (t / 0.014).coerceIn(0.0, 1.0)
                        env = atk * exp(-t * 2.4)
                        s = sin(ph) * 0.72 + sin(ph * 2.0) * 0.22 * exp(-t * 6.0) + sin(ph * 3.0) * 0.06
                    }
                    MusicLeadVoice.MUSIC_BOX -> {
                        val atk = (t / 0.003).coerceIn(0.0, 1.0)
                        env = atk * exp(-t * 4.4)
                        s = sin(ph) * 0.56 + sin(ph * 2.0) * 0.28 + sin(ph * 4.0) * 0.16 * exp(-t * 10.0)
                    }
                    MusicLeadVoice.ICICLE_BELL -> {
                        val atk = (t / 0.005).coerceIn(0.0, 1.0)
                        env = atk * exp(-t * 3.1)
                        s = sin(ph) * 0.54 + sin(ph * 2.756) * 0.24 * exp(-t * 6.5) + sin(ph * 2.0) * 0.22
                    }
                    MusicLeadVoice.HARPSICHORD -> {
                        val atk = (t / 0.003).coerceIn(0.0, 1.0)
                        env = atk * exp(-t * 4.2)
                        s = softPulse(ph, 0.20) * 0.50 + triangleFromPhase(ph) * 0.35 + sin(ph * 2.0) * 0.15
                    }
                    MusicLeadVoice.MARIMBA -> {
                        val atk = (t / 0.004).coerceIn(0.0, 1.0)
                        env = atk * exp(-t * 5.6)
                        s = sin(ph) * 0.76 + sin(ph * 4.0) * 0.20 * exp(-t * 14.0)
                    }
                    MusicLeadVoice.BRASS_PULSE -> {
                        val atk = (t / 0.025).coerceIn(0.0, 1.0)
                        env = atk * if (t <= durSec) 0.94 else 0.94 * exp(-(t - durSec) * 8.5)
                        s = softPulse(ph, 0.36) * 0.52 + triangleFromPhase(ph) * 0.32 + sin(ph * 2.0) * 0.16
                    }
                    MusicLeadVoice.SYNTH_LEAD -> {
                        val atk = (t / 0.020).coerceIn(0.0, 1.0)
                        env = atk * if (t <= durSec) 0.92 else 0.92 * exp(-(t - durSec) * 7.2)
                        s = softPulse(ph, 0.42) * 0.44 + triangleFromPhase(ph) * 0.36 + sin(ph * 2.0) * 0.20
                    }
                }
                ph += 2.0 * PI * baseFreq * vib / sr
                mix[(startF + i) % totalFrames] += (s * env * note.gain).toFloat()
            }
        }

        // 3. Theme-Matched Percussion Groove
        for (bar in 0 until BARS) {
            val bb = bar * 4.0
            when (track.drumStyle) {
                "AMBIENT" -> {
                    if (bar % 2 == 0) addKick(mix, (bb * beatSec * sr).toInt(), sr, 0.14f, 44.0)
                    addHiHat(mix, ((bb + 2.0) * beatSec * sr).toInt(), sr, 0.018f, rng)
                }
                "STORM" -> {
                    addKick(mix, (bb * beatSec * sr).toInt(), sr, 0.26f, 42.0)
                    addKick(mix, ((bb + 2.5) * beatSec * sr).toInt(), sr, 0.20f, 44.0)
                    addSnare(mix, ((bb + 1.0) * beatSec * sr).toInt(), sr, 0.12f, rng, 155.0)
                    addSnare(mix, ((bb + 3.0) * beatSec * sr).toInt(), sr, 0.14f, rng, 155.0)
                    for (st in 0 until 8) {
                        addHiHat(mix, ((bb + st * 0.5) * beatSec * sr).toInt(), sr, 0.028f, rng)
                    }
                }
                "INDUSTRIAL" -> {
                    addKick(mix, (bb * beatSec * sr).toInt(), sr, 0.29f, 52.0)
                    addKick(mix, ((bb + 1.5) * beatSec * sr).toInt(), sr, 0.22f, 50.0)
                    addKick(mix, ((bb + 2.75) * beatSec * sr).toInt(), sr, 0.18f, 48.0)
                    addSnare(mix, ((bb + 1.0) * beatSec * sr).toInt(), sr, 0.16f, rng, 210.0)
                    addSnare(mix, ((bb + 3.0) * beatSec * sr).toInt(), sr, 0.17f, rng, 210.0)
                    for (st in 0 until 8) {
                        val sw = if (st % 2 == 1) track.swingAmount else 0.0
                        addHiHat(mix, ((bb + st * 0.5 + sw) * beatSec * sr).toInt(), sr, if (st % 2 == 0) 0.036f else 0.024f, rng)
                    }
                }
                "SYNTH" -> {
                    addKick(mix, (bb * beatSec * sr).toInt(), sr, 0.28f, 50.0)
                    addKick(mix, ((bb + 2.0) * beatSec * sr).toInt(), sr, 0.24f, 48.0)
                    addSnare(mix, ((bb + 1.0) * beatSec * sr).toInt(), sr, 0.15f, rng, 195.0)
                    addSnare(mix, ((bb + 3.0) * beatSec * sr).toInt(), sr, 0.15f, rng, 195.0)
                    for (st in 0 until 8) {
                        addHiHat(mix, ((bb + st * 0.5) * beatSec * sr).toInt(), sr, if (st % 2 == 1) 0.036f else 0.022f, rng)
                    }
                }
                "BRUSH" -> {
                    addKick(mix, (bb * beatSec * sr).toInt(), sr, 0.21f, 48.0)
                    addKick(mix, ((bb + 2.5) * beatSec * sr).toInt(), sr, 0.15f, 46.0)
                    addSnare(mix, ((bb + 1.0) * beatSec * sr).toInt(), sr, 0.095f, rng, 165.0)
                    addSnare(mix, ((bb + 3.0) * beatSec * sr).toInt(), sr, 0.10f, rng, 165.0)
                    for (st in 0 until 8) {
                        val sw = if (st % 2 == 1) track.swingAmount else 0.0
                        addHiHat(mix, ((bb + st * 0.5 + sw) * beatSec * sr).toInt(), sr, if (st % 2 == 0) 0.028f else 0.020f, rng)
                    }
                }
                else -> { // BOOM_BAP
                    addKick(mix, (bb * beatSec * sr).toInt(), sr, 0.25f, 46.0)
                    addKick(mix, ((bb + 2.5) * beatSec * sr).toInt(), sr, 0.19f, 46.0)
                    if (bar % 2 == 1) addKick(mix, ((bb + 3.75) * beatSec * sr).toInt(), sr, 0.11f, 46.0)
                    addSnare(mix, ((bb + 1.0) * beatSec * sr).toInt(), sr, 0.125f, rng, 172.0)
                    addSnare(mix, ((bb + 3.0) * beatSec * sr).toInt(), sr, 0.132f, rng, 172.0)
                    for (st in 0 until 8) {
                        val sw = if (st % 2 == 1) track.swingAmount else 0.0
                        addHiHat(mix, ((bb + st * 0.5 + sw) * beatSec * sr).toInt(), sr, if (st % 2 == 0) 0.032f else 0.022f, rng)
                    }
                }
            }
        }

        // 4. Vinyl Crackle / Rain / Hearth Ember Atmosphere
        if (track.crackleDensity > 0) {
            var hiss = 0f
            val isRain = track.style == MusicTrackStyle.NIGHT_CIRCUIT || track.style == MusicTrackStyle.ABYSSAL_TEMPEST
            val hissGain = if (isRain) 0.022f else 0.0082f
            for (i in 0 until totalFrames) {
                val w = rng.nextFloat() * 2f - 1f
                hiss = hiss * (if (isRain) 0.72f else 0.88f) + w * (if (isRain) 0.28f else 0.12f)
                mix[i] += hiss * hissGain
                if (!isRain && rng.nextInt(track.crackleDensity) == 0) {
                    val pop = (rng.nextFloat() * 0.055f + 0.018f) * if (rng.nextBoolean()) 1f else -1f
                    mix[i] += pop
                    if (i + 1 < totalFrames) mix[i + 1] += pop * 0.45f
                }
            }
        }

        // 5. Seamless Circular Dotted-Eighth Echo / Vault Reverb
        val delaySamples = (beatSec * 0.75 * sr).toInt().coerceAtLeast(1)
        val echo = FloatArray(totalFrames)
        var dRead = totalFrames - delaySamples
        var echoLp = 0f
        for (pass in 0 until 2) {
            for (i in 0 until totalFrames) {
                val wet = echo[dRead]
                echoLp = echoLp * 0.45f + (mix[i] + wet * track.echoFeedback) * 0.55f
                echo[i] = echoLp
                dRead++
                if (dRead >= totalFrames) dRead = 0
            }
        }
        for (i in 0 until totalFrames) {
            mix[i] += echo[i] * track.echoWet
        }

        // 6. Warm Low-Pass Filter + Soft Saturation
        val a = track.filterAlpha
        var lp1 = 0f
        var lp2 = 0f
        for (i in (totalFrames - 2048).coerceAtLeast(0) until totalFrames) {
            lp1 += a * (mix[i] - lp1)
            lp2 += a * (lp1 - lp2)
        }
        var peak = 0.001f
        for (i in 0 until totalFrames) {
            lp1 += a * (mix[i] - lp1)
            lp2 += a * (lp1 - lp2)
            val sat = tanh((lp2 * 1.25f).toDouble()).toFloat()
            mix[i] = sat
            val av = abs(sat)
            if (av > peak) peak = av
        }

        // 7. Tiny Circular Seam Smooth
        val seam = 64
        for (k in 0 until seam) {
            val t = k.toFloat() / seam
            val idxEnd = totalFrames - seam + k
            mix[idxEnd] = mix[idxEnd] * (1f - t) + mix[k] * t
        }

        val norm = (0.68f / peak).coerceAtMost(1.8f)
        val pcm = ShortArray(totalFrames)
        for (i in 0 until totalFrames) {
            pcm[i] = ((mix[i] * norm).coerceIn(-0.98f, 0.98f) * Short.MAX_VALUE).toInt().toShort()
        }
        return pcm
    }

    private fun scoreFor(style: MusicTrackStyle): Pair<List<ChordSeg>, List<MelNote>> {
        // Transpose root & mode flavor per theme for unmistakable musical identity!
        data class ThemeRecipe(val root: Int, val mode: IntArray, val melPattern: Int)

        val recipe = when (style) {
            MusicTrackStyle.CATHEDRAL_CRYPT -> ThemeRecipe(50, intArrayOf(0, 2, 3, 5, 7, 8, 10), 0)       // D minor
            MusicTrackStyle.CLASSIC_WALNUT -> ThemeRecipe(53, intArrayOf(0, 2, 4, 5, 7, 9, 11), 1)        // F major
            MusicTrackStyle.EMERALD_PARLOR -> ThemeRecipe(55, intArrayOf(0, 2, 4, 5, 7, 9, 11), 2)        // G major
            MusicTrackStyle.BRASS_CITADEL -> ThemeRecipe(52, intArrayOf(0, 2, 3, 5, 7, 8, 10), 3)         // E minor
            MusicTrackStyle.NORDIC_FROST -> ThemeRecipe(47, intArrayOf(0, 2, 3, 5, 7, 8, 10), 4)          // B minor
            MusicTrackStyle.ROYAL_CRIMSON -> ThemeRecipe(48, intArrayOf(0, 2, 3, 5, 7, 8, 11), 5)         // C harmonic minor
            MusicTrackStyle.SUNBURST_RELIC -> ThemeRecipe(57, intArrayOf(0, 2, 3, 5, 7, 9, 10), 2)        // A Dorian
            MusicTrackStyle.NEON_PULSE -> ThemeRecipe(53, intArrayOf(0, 2, 3, 5, 7, 8, 10), 6)            // F minor
            MusicTrackStyle.GILDED_ECLIPSE -> ThemeRecipe(51, intArrayOf(0, 2, 3, 5, 7, 8, 11), 0)        // Eb harmonic min
            MusicTrackStyle.SHATTERED_GRACE -> ThemeRecipe(49, intArrayOf(0, 2, 3, 5, 7, 8, 11), 4)       // C# harmonic min
            MusicTrackStyle.HELLFORGE_CRUCIBLE -> ThemeRecipe(50, intArrayOf(0, 1, 3, 5, 7, 8, 10), 7)    // D Phrygian
            MusicTrackStyle.NIGHT_CIRCUIT -> ThemeRecipe(56, intArrayOf(0, 2, 3, 5, 7, 8, 10), 6)         // G# minor
            MusicTrackStyle.ORBITAL_RINGFALL -> ThemeRecipe(52, intArrayOf(0, 2, 3, 5, 7, 9, 10), 4)      // E Dorian
            MusicTrackStyle.PALEBLOOD_NAVE -> ThemeRecipe(46, intArrayOf(0, 2, 3, 5, 7, 8, 11), 5)        // Bb harmonic min
            MusicTrackStyle.SOVEREIGN_WILDS -> ThemeRecipe(55, intArrayOf(0, 2, 3, 5, 7, 9, 10), 2)       // G Dorian
            MusicTrackStyle.VERDANT_OVERGROWTH -> ThemeRecipe(57, intArrayOf(0, 2, 3, 5, 7, 8, 10), 1)    // A minor
            MusicTrackStyle.ABYSSAL_TEMPEST -> ThemeRecipe(54, intArrayOf(0, 2, 3, 5, 7, 8, 10), 7)       // F# minor
            MusicTrackStyle.EMBER_SANCTUARY -> ThemeRecipe(57, intArrayOf(0, 1, 3, 5, 7, 8, 10), 3)       // A Phrygian
            MusicTrackStyle.YANDERE_HEART -> ThemeRecipe(52, intArrayOf(0, 2, 3, 5, 7, 8, 11), 5)         // E harmonic minor
        }

        fun deg(degree: Int, octOffset: Int = 0): Int {
            val scale = recipe.mode
            val len = scale.size
            val d = ((degree % len) + len) % len
            val oct = Math.floorDiv(degree, len) + octOffset
            return recipe.root + scale[d] + oct * 12
        }

        // Different harmonic progressions per pattern so every disc truly feels unique
        val prog: List<Triple<Double, Double, Int>> = when (recipe.melPattern % 4) {
            0 -> listOf( // i - VI - iv - V (classic Gothic)
                Triple(0.0, 4.0, 0), Triple(4.0, 4.0, 5), Triple(8.0, 4.0, 3), Triple(12.0, 4.0, 4),
                Triple(16.0, 4.0, 0), Triple(20.0, 4.0, 6), Triple(24.0, 2.0, 5), Triple(26.0, 2.0, 3), Triple(28.0, 4.0, 4),
            )
            1 -> listOf( // I/i - IV - vi/VI - V (cozy lo-fi)
                Triple(0.0, 4.0, 0), Triple(4.0, 4.0, 3), Triple(8.0, 4.0, 5), Triple(12.0, 4.0, 4),
                Triple(16.0, 4.0, 0), Triple(20.0, 4.0, 2), Triple(24.0, 4.0, 3), Triple(28.0, 4.0, 4),
            )
            2 -> listOf( // i - VII - VI - VII (heroic/mystic)
                Triple(0.0, 4.0, 0), Triple(4.0, 4.0, 6), Triple(8.0, 4.0, 5), Triple(12.0, 4.0, 6),
                Triple(16.0, 4.0, 0), Triple(20.0, 4.0, 2), Triple(24.0, 4.0, 5), Triple(28.0, 4.0, 4),
            )
            else -> listOf( // i - II - i - V (tense/Phrygian/cyber)
                Triple(0.0, 4.0, 0), Triple(4.0, 4.0, 1), Triple(8.0, 4.0, 0), Triple(12.0, 4.0, 4),
                Triple(16.0, 4.0, 3), Triple(20.0, 4.0, 1), Triple(24.0, 4.0, 5), Triple(28.0, 4.0, 4),
            )
        }

        val chords = prog.map { (start, dur, rootDeg) ->
            val pad = intArrayOf(deg(rootDeg), deg(rootDeg + 2), deg(rootDeg + 4), deg(rootDeg + 6))
            val arp = if (dur >= 4.0) {
                intArrayOf(
                    deg(rootDeg, 1), deg(rootDeg + 2, 1), deg(rootDeg + 4, 1), deg(rootDeg + 6, 1),
                    deg(rootDeg + 7, 1), deg(rootDeg + 4, 1), deg(rootDeg + 2, 1), deg(rootDeg + 1, 1),
                )
            } else {
                intArrayOf(deg(rootDeg, 1), deg(rootDeg + 2, 1), deg(rootDeg + 4, 1), deg(rootDeg + 6, 1))
            }
            ChordSeg(start, dur, deg(rootDeg, -1), pad, arp)
        }

        // Distinctive 8-bar melody contours per pattern
        val melody: List<MelNote> = when (recipe.melPattern) {
            0 -> listOf( // Cathedral Nocturne sighing contour
                MelNote(0.0, 1.5, deg(4, 1)), MelNote(1.5, 0.5, deg(3, 1)), MelNote(2.0, 1.0, deg(2, 1)), MelNote(3.0, 1.0, deg(1, 1)),
                MelNote(4.0, 2.0, deg(0, 1)), MelNote(6.5, 0.5, deg(2, 1)), MelNote(7.0, 1.0, deg(4, 1)),
                MelNote(8.0, 1.5, deg(5, 1)), MelNote(9.5, 0.5, deg(4, 1)), MelNote(10.0, 1.5, deg(3, 1)), MelNote(11.5, 0.5, deg(2, 1)),
                MelNote(12.0, 2.0, deg(1, 1)), MelNote(14.5, 1.5, deg(4, 0)),
                MelNote(16.0, 1.0, deg(0, 1)), MelNote(17.0, 0.5, deg(2, 1)), MelNote(17.5, 1.0, deg(4, 1)), MelNote(18.5, 1.5, deg(6, 1)),
                MelNote(20.0, 1.0, deg(4, 1)), MelNote(21.5, 0.5, deg(3, 1)), MelNote(22.0, 1.5, deg(1, 1)), MelNote(23.5, 0.5, deg(3, 1)),
                MelNote(24.0, 1.5, deg(2, 1)), MelNote(25.5, 0.5, deg(0, 1)), MelNote(26.0, 1.0, deg(5, 0)), MelNote(27.0, 1.0, deg(0, 1)),
                MelNote(28.0, 1.5, deg(1, 1)), MelNote(29.5, 1.0, deg(6, 0)), MelNote(30.5, 0.75, deg(4, 1)), MelNote(31.25, 0.75, deg(1, 1)),
            )
            1 -> listOf( // Warm study lo-fi bounce
                MelNote(0.0, 1.0, deg(2, 1)), MelNote(1.5, 1.0, deg(4, 1)), MelNote(2.5, 1.5, deg(3, 1)),
                MelNote(4.0, 1.5, deg(2, 1)), MelNote(5.5, 0.5, deg(1, 1)), MelNote(6.0, 2.0, deg(0, 1)),
                MelNote(8.0, 1.0, deg(5, 1)), MelNote(9.0, 1.0, deg(4, 1)), MelNote(10.0, 1.5, deg(2, 1)), MelNote(11.5, 0.5, deg(3, 1)),
                MelNote(12.0, 2.5, deg(4, 1)), MelNote(14.5, 1.5, deg(1, 1)),
                MelNote(16.0, 1.5, deg(2, 1)), MelNote(17.5, 0.5, deg(4, 1)), MelNote(18.0, 2.0, deg(6, 1)),
                MelNote(20.0, 1.0, deg(5, 1)), MelNote(21.0, 1.0, deg(4, 1)), MelNote(22.0, 2.0, deg(2, 1)),
                MelNote(24.0, 1.0, deg(3, 1)), MelNote(25.0, 1.0, deg(2, 1)), MelNote(26.0, 1.0, deg(1, 1)), MelNote(27.0, 1.0, deg(0, 1)),
                MelNote(28.0, 2.0, deg(1, 1)), MelNote(30.0, 2.0, deg(4, 1)),
            )
            2 -> listOf( // Mystical Dorian / Shrine theme
                MelNote(0.0, 1.5, deg(0, 1)), MelNote(1.5, 0.5, deg(2, 1)), MelNote(2.0, 2.0, deg(4, 1)),
                MelNote(4.0, 1.0, deg(6, 1)), MelNote(5.0, 1.0, deg(5, 1)), MelNote(6.0, 2.0, deg(4, 1)),
                MelNote(8.0, 1.5, deg(2, 1)), MelNote(9.5, 0.5, deg(3, 1)), MelNote(10.0, 1.5, deg(4, 1)), MelNote(11.5, 0.5, deg(2, 1)),
                MelNote(12.0, 2.5, deg(1, 1)), MelNote(14.5, 1.5, deg(2, 1)),
                MelNote(16.0, 1.0, deg(4, 1)), MelNote(17.0, 1.0, deg(6, 1)), MelNote(18.0, 2.0, deg(7, 1)),
                MelNote(20.0, 1.5, deg(6, 1)), MelNote(21.5, 0.5, deg(4, 1)), MelNote(22.0, 2.0, deg(2, 1)),
                MelNote(24.0, 1.5, deg(3, 1)), MelNote(25.5, 0.5, deg(4, 1)), MelNote(26.0, 2.0, deg(2, 1)),
                MelNote(28.0, 1.5, deg(1, 1)), MelNote(29.5, 1.0, deg(3, 1)), MelNote(30.5, 1.5, deg(4, 1)),
            )
            3 -> listOf( // Driving rhythmic clockwork / forge riff
                MelNote(0.0, 0.5, deg(0, 1)), MelNote(0.5, 0.5, deg(4, 1)), MelNote(1.0, 1.0, deg(3, 1)), MelNote(2.0, 0.5, deg(2, 1)), MelNote(2.5, 1.5, deg(1, 1)),
                MelNote(4.0, 0.5, deg(0, 1)), MelNote(4.5, 0.5, deg(1, 1)), MelNote(5.0, 1.0, deg(4, 1)), MelNote(6.0, 2.0, deg(2, 1)),
                MelNote(8.0, 0.75, deg(4, 1)), MelNote(8.75, 0.75, deg(5, 1)), MelNote(9.5, 1.0, deg(4, 1)), MelNote(10.5, 1.5, deg(2, 1)),
                MelNote(12.0, 1.0, deg(1, 1)), MelNote(13.0, 1.0, deg(4, 1)), MelNote(14.0, 2.0, deg(0, 1)),
                MelNote(16.0, 0.5, deg(3, 1)), MelNote(16.5, 0.5, deg(4, 1)), MelNote(17.0, 1.0, deg(7, 1)), MelNote(18.0, 2.0, deg(5, 1)),
                MelNote(20.0, 1.0, deg(4, 1)), MelNote(21.0, 1.0, deg(1, 1)), MelNote(22.0, 2.0, deg(2, 1)),
                MelNote(24.0, 1.0, deg(5, 1)), MelNote(25.0, 0.5, deg(4, 1)), MelNote(25.5, 0.5, deg(3, 1)), MelNote(26.0, 2.0, deg(2, 1)),
                MelNote(28.0, 1.0, deg(1, 1)), MelNote(29.0, 1.0, deg(4, 1)), MelNote(30.0, 1.0, deg(6, 1)), MelNote(31.0, 1.0, deg(4, 1)),
            )
            4 -> listOf( // Sparse echoing ambient notes
                MelNote(0.0, 3.0, deg(4, 1), 0.105f), MelNote(3.0, 1.0, deg(2, 1), 0.088f),
                MelNote(4.5, 3.0, deg(0, 1), 0.102f),
                MelNote(8.0, 2.5, deg(5, 1), 0.105f), MelNote(10.5, 1.5, deg(3, 1), 0.090f),
                MelNote(12.0, 3.5, deg(4, 1), 0.100f),
                MelNote(16.0, 2.5, deg(7, 1), 0.105f), MelNote(18.5, 1.5, deg(6, 1), 0.092f),
                MelNote(20.0, 3.0, deg(4, 1), 0.100f),
                MelNote(24.0, 2.0, deg(2, 1), 0.095f), MelNote(26.5, 1.5, deg(1, 1), 0.092f),
                MelNote(28.0, 3.5, deg(4, 1), 0.102f),
            )
            5 -> listOf( // Victorian waltz / baroque music-box
                MelNote(0.0, 1.0, deg(4, 1)), MelNote(1.0, 0.5, deg(5, 1)), MelNote(1.5, 0.5, deg(4, 1)), MelNote(2.0, 1.0, deg(2, 1)), MelNote(3.0, 1.0, deg(6, 0)),
                MelNote(4.0, 1.5, deg(0, 1)), MelNote(5.5, 0.5, deg(2, 1)), MelNote(6.0, 2.0, deg(4, 1)),
                MelNote(8.0, 1.0, deg(5, 1)), MelNote(9.0, 0.5, deg(6, 1)), MelNote(9.5, 0.5, deg(5, 1)), MelNote(10.0, 1.0, deg(4, 1)), MelNote(11.0, 1.0, deg(2, 1)),
                MelNote(12.0, 2.0, deg(1, 1)), MelNote(14.0, 1.0, deg(6, 0)), MelNote(15.0, 1.0, deg(4, 0)),
                MelNote(16.0, 1.0, deg(0, 1)), MelNote(17.0, 1.0, deg(2, 1)), MelNote(18.0, 1.0, deg(4, 1)), MelNote(19.0, 1.0, deg(7, 1)),
                MelNote(20.0, 1.5, deg(6, 1)), MelNote(21.5, 0.5, deg(5, 1)), MelNote(22.0, 2.0, deg(4, 1)),
                MelNote(24.0, 1.0, deg(3, 1)), MelNote(25.0, 1.0, deg(2, 1)), MelNote(26.0, 1.0, deg(1, 1)), MelNote(27.0, 1.0, deg(0, 1)),
                MelNote(28.0, 1.5, deg(4, 1)), MelNote(29.5, 0.5, deg(6, 0)), MelNote(30.0, 2.0, deg(1, 1)),
            )
            6 -> listOf( // Neon synthwave lead
                MelNote(0.0, 1.0, deg(4, 1)), MelNote(1.0, 1.0, deg(7, 1)), MelNote(2.0, 1.5, deg(6, 1)), MelNote(3.5, 0.5, deg(4, 1)),
                MelNote(4.0, 1.5, deg(2, 1)), MelNote(5.5, 0.5, deg(4, 1)), MelNote(6.0, 2.0, deg(5, 1)),
                MelNote(8.0, 1.0, deg(4, 1)), MelNote(9.0, 0.5, deg(2, 1)), MelNote(9.5, 0.5, deg(4, 1)), MelNote(10.0, 2.0, deg(7, 1)),
                MelNote(12.0, 1.5, deg(6, 1)), MelNote(13.5, 0.5, deg(4, 1)), MelNote(14.0, 2.0, deg(1, 1)),
                MelNote(16.0, 1.0, deg(3, 1)), MelNote(17.0, 1.0, deg(5, 1)), MelNote(18.0, 2.0, deg(7, 1)),
                MelNote(20.0, 1.0, deg(6, 1)), MelNote(21.0, 1.0, deg(4, 1)), MelNote(22.0, 2.0, deg(2, 1)),
                MelNote(24.0, 1.0, deg(5, 1)), MelNote(25.0, 1.0, deg(4, 1)), MelNote(26.0, 2.0, deg(3, 1)),
                MelNote(28.0, 1.5, deg(4, 1)), MelNote(29.5, 0.5, deg(6, 1)), MelNote(30.0, 2.0, deg(4, 1)),
            )
            else -> listOf( // Brooding Phrygian / Storm motif
                MelNote(0.0, 1.5, deg(0, 1)), MelNote(1.5, 0.5, deg(1, 1)), MelNote(2.0, 1.0, deg(4, 1)), MelNote(3.0, 1.0, deg(3, 1)),
                MelNote(4.0, 2.0, deg(1, 1)), MelNote(6.0, 1.0, deg(0, 1)), MelNote(7.0, 1.0, deg(4, 0)),
                MelNote(8.0, 1.5, deg(0, 1)), MelNote(9.5, 0.5, deg(2, 1)), MelNote(10.0, 2.0, deg(4, 1)),
                MelNote(12.0, 1.5, deg(5, 1)), MelNote(13.5, 0.5, deg(4, 1)), MelNote(14.0, 2.0, deg(1, 1)),
                MelNote(16.0, 1.5, deg(3, 1)), MelNote(17.5, 0.5, deg(4, 1)), MelNote(18.0, 2.0, deg(7, 1)),
                MelNote(20.0, 1.5, deg(5, 1)), MelNote(21.5, 0.5, deg(4, 1)), MelNote(22.0, 2.0, deg(1, 1)),
                MelNote(24.0, 1.5, deg(4, 1)), MelNote(25.5, 0.5, deg(3, 1)), MelNote(26.0, 2.0, deg(2, 1)),
                MelNote(28.0, 2.0, deg(1, 1)), MelNote(30.0, 1.0, deg(0, 1)), MelNote(31.0, 1.0, deg(4, 1)),
            )
        }

        return chords to melody
    }

    private fun addKick(mix: FloatArray, start: Int, sr: Int, gain: Float, endFreq: Double) {
        val len = (0.24 * sr).toInt()
        val total = mix.size
        var phase = 0.0
        for (i in 0 until len) {
            val t = i.toDouble() / sr
            val freq = endFreq + 78.0 * exp(-t * 28.0)
            val env = exp(-t * 14.5) * (t / 0.004).coerceIn(0.0, 1.0)
            phase += 2.0 * PI * freq / sr
            mix[(start + i) % total] += (sin(phase) * env * gain).toFloat()
        }
    }

    private fun addSnare(mix: FloatArray, start: Int, sr: Int, gain: Float, rng: Random, bodyFreq: Double) {
        val len = (0.16 * sr).toInt()
        val total = mix.size
        var lp = 0.0
        var prev = 0.0
        var bp = 0.0
        for (i in 0 until len) {
            val t = i.toDouble() / sr
            val n = rng.nextDouble() * 2.0 - 1.0
            lp = lp * 0.55 + n * 0.45
            val band = lp - prev * 0.65
            prev = lp
            val s = band * exp(-t * 24.0) * 0.9 + sin(bp) * exp(-t * 36.0) * 0.45
            bp += 2.0 * PI * bodyFreq / sr
            mix[(start + i) % total] += (s * gain).toFloat()
        }
    }

    private fun addHiHat(mix: FloatArray, start: Int, sr: Int, gain: Float, rng: Random) {
        val len = (0.045 * sr).toInt()
        val total = mix.size
        var prev = 0.0
        for (i in 0 until len) {
            val t = i.toDouble() / sr
            val n = rng.nextDouble() * 2.0 - 1.0
            val hp = n - prev * 0.85
            prev = n
            mix[(start + i) % total] += (hp * exp(-t * 78.0) * gain).toFloat()
        }
    }

    private fun midiToHz(midi: Double): Double = 440.0 * 2.0.pow((midi - 69.0) / 12.0)

    private fun triangleFromPhase(phase: Double): Double {
        val norm = ((phase / (2.0 * PI)) % 1.0 + 1.0) % 1.0
        return when {
            norm < 0.25 -> norm * 4.0
            norm < 0.75 -> 2.0 - norm * 4.0
            else -> norm * 4.0 - 4.0
        }
    }

    private fun softPulse(phase: Double, duty: Double): Double {
        val norm = ((phase / (2.0 * PI)) % 1.0 + 1.0) % 1.0
        return if (norm < duty) 0.75 else -0.75
    }
}
