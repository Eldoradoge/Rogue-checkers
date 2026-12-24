package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Process
import android.util.Log
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tanh
import kotlin.random.Random

/**
 * Self-contained 16-bit Gothic Lo-Fi background music engine.
 * Synthesizes an 8-bar D-minor candlelit cathedral loop (pad organ, harpsichord arpeggios,
 * haunting flute melody, warm sub-bass, swung dusty lo-fi drums, vinyl crackle, tape wobble,
 * dotted-8th echo, and warm low-pass filter) once on a background thread and streams it
 * seamlessly with zero external files, permissions, or network requirements.
 */
class BackgroundMusicManager {

    private val lock = Object()

    @Volatile
    private var musicEnabled = true

    @Volatile
    private var hostActive = true

    @Volatile
    private var released = false

    @Volatile
    private var pcmBuffer: ShortArray? = null

    private var playbackThread: Thread? = null
    private var audioTrack: AudioTrack? = null

    init {
        startPlaybackThread()
    }

    fun setEnabled(enabled: Boolean) {
        synchronized(lock) {
            if (musicEnabled == enabled) return
            musicEnabled = enabled
            lock.notifyAll()
        }
    }

    fun onHostResume() {
        synchronized(lock) {
            hostActive = true
            lock.notifyAll()
        }
    }

    fun onHostPause() {
        synchronized(lock) {
            hostActive = false
            lock.notifyAll()
        }
    }

    fun release() {
        val threadToJoin: Thread?
        synchronized(lock) {
            if (released) return
            released = true
            musicEnabled = false
            hostActive = false
            threadToJoin = playbackThread
            lock.notifyAll()
        }
        try {
            threadToJoin?.join(400)
        } catch (_: InterruptedException) {
            Thread.currentThread().interrupt()
        }
        releaseTrack()
    }

    private fun startPlaybackThread() {
        val thread = Thread({
            try {
                Process.setThreadPriority(Process.THREAD_PRIORITY_AUDIO)
            } catch (_: Throwable) {
                // Ignore if priority cannot be raised in this environment
            }

            val buffer = try {
                pcmBuffer ?: synthesizeLoop().also { pcmBuffer = it }
            } catch (t: Throwable) {
                Log.w(TAG, "Failed to synthesize background music loop", t)
                return@Thread
            }

            var frameOffset = 0
            val chunk = ShortArray(CHUNK_SAMPLES)
            var track: AudioTrack? = null
            var isPlaying = false

            while (true) {
                val shouldPlay: Boolean
                synchronized(lock) {
                    if (released) break
                    shouldPlay = musicEnabled && hostActive
                    if (!shouldPlay) {
                        if (isPlaying) {
                            try {
                                track?.pause()
                                track?.flush()
                            } catch (_: Throwable) {
                            }
                            isPlaying = false
                        }
                        try {
                            lock.wait()
                        } catch (_: InterruptedException) {
                            if (released) break
                        }
                        continue
                    }
                }

                if (track == null) {
                    track = createAudioTrack()
                    if (track == null) {
                        // Audio device unavailable; wait briefly before retrying
                        synchronized(lock) {
                            if (released) break
                            try {
                                lock.wait(1500)
                            } catch (_: InterruptedException) {
                                if (released) break
                            }
                        }
                        continue
                    }
                    audioTrack = track
                }

                if (!isPlaying) {
                    try {
                        track.play()
                        isPlaying = true
                    } catch (t: Throwable) {
                        Log.w(TAG, "AudioTrack play() failed", t)
                        releaseTrack()
                        track = null
                        synchronized(lock) {
                            if (released) break
                            try {
                                lock.wait(1000)
                            } catch (_: InterruptedException) {
                                if (released) break
                            }
                        }
                        continue
                    }
                }

                // Fill chunk with seamless circular wrap across the loop buffer
                val total = buffer.size
                var copied = 0
                while (copied < chunk.size) {
                    val remaining = total - frameOffset
                    val toCopy = minOf(chunk.size - copied, remaining)
                    System.arraycopy(buffer, frameOffset, chunk, copied, toCopy)
                    copied += toCopy
                    frameOffset += toCopy
                    if (frameOffset >= total) frameOffset = 0
                }

                try {
                    val written = track.write(chunk, 0, chunk.size)
                    if (written < 0) {
                        Log.w(TAG, "AudioTrack write error: $written")
                        releaseTrack()
                        track = null
                        isPlaying = false
                    }
                } catch (t: Throwable) {
                    Log.w(TAG, "AudioTrack write exception", t)
                    releaseTrack()
                    track = null
                    isPlaying = false
                }
            }

            releaseTrack()
        }, "GothicLofiMusic").apply {
            isDaemon = true
        }
        playbackThread = thread
        thread.start()
    }

    private fun createAudioTrack(): AudioTrack? {
        return try {
            val minBuf = AudioTrack.getMinBufferSize(
                SAMPLE_RATE,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
            )
            if (minBuf <= 0) return null
            val bufferBytes = maxOf(minBuf * 2, CHUNK_SAMPLES * 2 * 2)

            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                .build()
            val format = AudioFormat.Builder()
                .setSampleRate(SAMPLE_RATE)
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                .build()

            AudioTrack.Builder()
                .setAudioAttributes(attrs)
                .setAudioFormat(format)
                .setBufferSizeInBytes(bufferBytes)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
                .apply {
                    setVolume(MUSIC_VOLUME)
                }
        } catch (t: Throwable) {
            Log.w(TAG, "Unable to create AudioTrack for background music", t)
            null
        }
    }

    private fun releaseTrack() {
        val t = audioTrack
        audioTrack = null
        if (t != null) {
            try {
                t.pause()
                t.flush()
                t.stop()
            } catch (_: Throwable) {
            }
            try {
                t.release()
            } catch (_: Throwable) {
            }
        }
    }

    private fun synthesizeLoop(): ShortArray {
        val sr = SAMPLE_RATE
        val beatSec = 60.0 / BPM
        val barSec = beatSec * 4.0
        val totalBeats = BARS * 4
        val totalFrames = (totalBeats * beatSec * sr).roundToInt()
        val mix = FloatArray(totalFrames)
        val rng = Random(1337_09_16)

        // 8-bar D-minor Gothic Lo-Fi progression
        data class ChordSegment(
            val startBeat: Double,
            val durBeats: Double,
            val bassMidi: Int,
            val padNotes: IntArray,
            val arpNotes: IntArray,
        )

        val chords = listOf(
            // Bar 1: Dm9
            ChordSegment(0.0, 4.0, 38, intArrayOf(50, 53, 57, 60, 64), intArrayOf(62, 65, 69, 72, 76, 72, 69, 65)),
            // Bar 2: Bbmaj7
            ChordSegment(4.0, 4.0, 34, intArrayOf(46, 50, 53, 57), intArrayOf(58, 62, 65, 69, 74, 69, 65, 62)),
            // Bar 3: Gm9
            ChordSegment(8.0, 4.0, 43, intArrayOf(43, 50, 53, 58, 62), intArrayOf(55, 58, 62, 65, 69, 65, 62, 58)),
            // Bar 4: A7sus4 -> A7(b9)
            ChordSegment(12.0, 2.0, 45, intArrayOf(45, 50, 52, 55), intArrayOf(57, 62, 64, 67)),
            ChordSegment(14.0, 2.0, 45, intArrayOf(45, 49, 55, 58), intArrayOf(57, 61, 67, 70)),
            // Bar 5: Dm7
            ChordSegment(16.0, 4.0, 38, intArrayOf(50, 53, 57, 60), intArrayOf(62, 65, 69, 72, 77, 72, 69, 65)),
            // Bar 6: C6/E
            ChordSegment(20.0, 4.0, 40, intArrayOf(52, 55, 57, 60), intArrayOf(60, 64, 67, 69, 72, 69, 67, 64)),
            // Bar 7: Bbmaj7 -> Gm7
            ChordSegment(24.0, 2.0, 34, intArrayOf(46, 50, 53, 57), intArrayOf(58, 62, 65, 69)),
            ChordSegment(26.0, 2.0, 43, intArrayOf(43, 46, 50, 53), intArrayOf(55, 58, 62, 65)),
            // Bar 8: A7 resolving seamlessly to Dm9
            ChordSegment(28.0, 4.0, 45, intArrayOf(45, 49, 52, 55), intArrayOf(57, 61, 64, 67, 73, 67, 64, 61)),
        )

        // 1. Cathedral Organ / Warm EP Pad with gentle tape wow
        for (seg in chords) {
            val startF = (seg.startBeat * beatSec * sr).toInt()
            val durSec = seg.durBeats * beatSec
            val tailSec = 0.65
            val lenF = ((durSec + tailSec) * sr).toInt()
            val voiceGain = 0.105f / seg.padNotes.size.toFloat().pow(0.45f)

            for (midi in seg.padNotes) {
                val baseFreq = midiToHz(midi.toDouble())
                var phase1 = rng.nextDouble() * 2.0 * PI
                var phase2 = rng.nextDouble() * 2.0 * PI
                val detune = 1.0032 // warm subtle chorus
                for (i in 0 until lenF) {
                    val t = i.toDouble() / sr
                    val globalT = (startF + i).toDouble() / sr
                    // Tape wow & slow pitch drift
                    val wow = 1.0 + 0.0018 * sin(2.0 * PI * 0.27 * globalT) +
                        0.0010 * sin(2.0 * PI * 4.8 * t)
                    val attack = (t / 0.18).coerceIn(0.0, 1.0)
                    val release = if (t <= durSec) 1.0 else exp(-(t - durSec) * 4.2)
                    val env = attack * release

                    val f1 = baseFreq * wow
                    val f2 = baseFreq * detune * wow
                    // Soft organ/EP blend (fundamental + warm 2nd harmonic + faint 3rd)
                    val sample = (
                        sin(phase1) * 0.62 +
                            sin(phase2) * 0.22 +
                            sin(phase1 * 2.0) * 0.11 +
                            triangleFromPhase(phase1) * 0.16
                        )
                    phase1 += 2.0 * PI * f1 / sr
                    phase2 += 2.0 * PI * f2 / sr

                    val idx = (startF + i) % totalFrames
                    mix[idx] += (sample * env * voiceGain).toFloat()
                }
            }

            // 2. Warm Lo-Fi Sub-Bass (subtle eighth-note bounce on root)
            val bassHits = if (seg.durBeats >= 4.0) doubleArrayOf(0.0, 1.5, 2.5) else doubleArrayOf(0.0, 1.5)
            val bassFreq = midiToHz(seg.bassMidi.toDouble())
            for ((hitIdx, offset) in bassHits.withIndex()) {
                val bStart = ((seg.startBeat + offset) * beatSec * sr).toInt()
                val bDur = if (hitIdx == 0) beatSec * 1.4 else beatSec * 0.95
                val bFrames = (bDur * sr).toInt()
                var bPhase = 0.0
                for (i in 0 until bFrames) {
                    val t = i.toDouble() / sr
                    val attack = (t / 0.015).coerceIn(0.0, 1.0)
                    val decay = exp(-t * 2.1)
                    val env = attack * decay
                    val s = sin(bPhase) * 0.80 + sin(bPhase * 2.0) * 0.16 + triangleFromPhase(bPhase) * 0.14
                    bPhase += 2.0 * PI * bassFreq / sr
                    val idx = (bStart + i) % totalFrames
                    mix[idx] += (s * env * 0.21).toFloat()
                }
            }

            // 3. 16-bit Harpsichord / Music Box Arpeggios (swung eighth notes)
            for ((step, arpMidi) in seg.arpNotes.withIndex()) {
                val swingOffset = if (step % 2 == 1) 0.065 else 0.0
                val noteBeat = seg.startBeat + step * 0.5 + swingOffset
                val nStart = (noteBeat * beatSec * sr).toInt()
                val nLen = (0.72 * sr).toInt()
                val freq = midiToHz(arpMidi.toDouble())
                var phase = 0.0
                var phaseOct = 0.0
                val vel = 0.068f * (0.86f + 0.14f * ((step + 1) % 2))
                for (i in 0 until nLen) {
                    val t = i.toDouble() / sr
                    val attack = (t / 0.005).coerceIn(0.0, 1.0)
                    val env = attack * exp(-t * 5.8)
                    val raw = triangleFromPhase(phase) * 0.58 +
                        softPulse(phase, 0.28) * 0.28 +
                        sin(phaseOct) * 0.14
                    // Gentle 16-bit-era grit quantization blend
                    val crushed = (raw * 18.0).roundToInt() / 18.0
                    val s = raw * 0.65 + crushed * 0.35
                    phase += 2.0 * PI * freq / sr
                    phaseOct += 2.0 * PI * freq * 2.0 / sr
                    val idx = (nStart + i) % totalFrames
                    mix[idx] += (s * env * vel).toFloat()
                }
            }
        }

        // 4. Haunting Gothic Ocarina / Flute Melody (sparse & wistful)
        data class MelodyNote(val beat: Double, val durBeats: Double, val midi: Int, val gain: Float = 0.12f)

        val melody = listOf(
            // Bar 1 (Dm9)
            MelodyNote(0.0, 1.5, 69, 0.115f), // A4
            MelodyNote(1.5, 0.5, 67, 0.095f), // G4
            MelodyNote(2.0, 1.0, 65, 0.110f), // F4
            MelodyNote(3.0, 1.0, 64, 0.100f), // E4
            // Bar 2 (Bbmaj7)
            MelodyNote(4.0, 2.0, 62, 0.115f), // D4
            MelodyNote(6.5, 0.5, 65, 0.095f), // F4
            MelodyNote(7.0, 1.0, 69, 0.110f), // A4
            // Bar 3 (Gm9)
            MelodyNote(8.0, 1.5, 70, 0.115f), // Bb4
            MelodyNote(9.5, 0.5, 69, 0.095f), // A4
            MelodyNote(10.0, 1.5, 67, 0.110f), // G4
            MelodyNote(11.5, 0.5, 65, 0.095f), // F4
            // Bar 4 (A7sus4 -> A7b9)
            MelodyNote(12.0, 2.0, 64, 0.108f), // E4
            MelodyNote(14.5, 1.5, 61, 0.110f), // C#4
            // Bar 5 (Dm7)
            MelodyNote(16.0, 1.0, 62, 0.110f), // D4
            MelodyNote(17.0, 0.5, 65, 0.095f), // F4
            MelodyNote(17.5, 1.0, 69, 0.112f), // A4
            MelodyNote(18.5, 1.5, 72, 0.120f), // C5
            // Bar 6 (C6/E)
            MelodyNote(20.0, 1.0, 69, 0.110f), // A4
            MelodyNote(21.5, 0.5, 67, 0.095f), // G4
            MelodyNote(22.0, 1.5, 64, 0.108f), // E4
            MelodyNote(23.5, 0.5, 67, 0.095f), // G4
            // Bar 7 (Bbmaj7 -> Gm7)
            MelodyNote(24.0, 1.5, 65, 0.112f), // F4
            MelodyNote(25.5, 0.5, 62, 0.098f), // D4
            MelodyNote(26.0, 1.0, 58, 0.102f), // Bb3
            MelodyNote(27.0, 1.0, 62, 0.105f), // D4
            // Bar 8 (A7 -> back to A4!)
            MelodyNote(28.0, 1.5, 64, 0.112f), // E4
            MelodyNote(29.5, 1.0, 61, 0.105f), // C#4
            MelodyNote(30.5, 0.75, 69, 0.102f), // A4
            MelodyNote(31.25, 0.75, 64, 0.095f), // E4
        )

        for (note in melody) {
            val startF = (note.beat * beatSec * sr).toInt()
            val durSec = note.durBeats * beatSec
            val tailSec = 0.28
            val lenF = ((durSec + tailSec) * sr).toInt()
            val baseFreq = midiToHz(note.midi.toDouble())
            var phase = 0.0
            for (i in 0 until lenF) {
                val t = i.toDouble() / sr
                val globalT = (startF + i).toDouble() / sr
                val vibratoDepth = ((t - 0.14) / 0.25).coerceIn(0.0, 1.0) * 0.0055
                val vibrato = 1.0 + vibratoDepth * sin(2.0 * PI * 5.2 * t) +
                    0.0016 * sin(2.0 * PI * 0.31 * globalT)
                val attack = (t / 0.055).coerceIn(0.0, 1.0)
                val release = if (t <= durSec) 1.0 - 0.18 * (t / durSec) else 0.82 * exp(-(t - durSec) * 9.5)
                val env = attack * release
                val freq = baseFreq * vibrato
                // Ocarina / dusty 16-bit flute timbre
                val tone = sin(phase) * 0.72 +
                    triangleFromPhase(phase) * 0.20 +
                    sin(phase * 2.0) * 0.08
                // Tiny soft breathiness on attack
                val breath = if (t < 0.09) (rng.nextDouble() * 2.0 - 1.0) * 0.04 * (1.0 - t / 0.09) else 0.0
                phase += 2.0 * PI * freq / sr
                val idx = (startF + i) % totalFrames
                mix[idx] += ((tone + breath) * env * note.gain).toFloat()
            }
        }

        // 5. Dusty Swung Lo-Fi Boom-Bap Percussion
        for (bar in 0 until BARS) {
            val barBeat = bar * 4.0
            // Soft muted kick on beat 1 and syncopated 3.5 (plus ghost on 2.75 every other bar)
            addKick(mix, ((barBeat + 0.0) * beatSec * sr).toInt(), sr, 0.25f)
            addKick(mix, ((barBeat + 2.5) * beatSec * sr).toInt(), sr, 0.19f)
            if (bar % 2 == 1) {
                addKick(mix, ((barBeat + 3.75) * beatSec * sr).toInt(), sr, 0.11f)
            }

            // Brushed lo-fi snare/rim on beats 2 and 4
            addSnare(mix, ((barBeat + 1.0) * beatSec * sr).toInt(), sr, 0.125f, rng)
            addSnare(mix, ((barBeat + 3.0) * beatSec * sr).toInt(), sr, 0.132f, rng)

            // Swung soft shaker / closed hat on 8ths
            for (step in 0 until 8) {
                val swing = if (step % 2 == 1) 0.07 else 0.0
                val hGain = if (step % 2 == 0) 0.032f else 0.022f
                addHiHat(mix, ((barBeat + step * 0.5 + swing) * beatSec * sr).toInt(), sr, hGain, rng)
            }
        }

        // 6. Subtle Vinyl Crackle & Warm Room Hiss
        var hissState = 0.0f
        for (i in 0 until totalFrames) {
            val w = (rng.nextFloat() * 2f - 1f)
            hissState = hissState * 0.88f + w * 0.12f
            mix[i] += hissState * 0.0085f
            if (rng.nextInt(1900) == 0) {
                val pop = (rng.nextFloat() * 0.06f + 0.02f) * if (rng.nextBoolean()) 1f else -1f
                mix[i] += pop
                if (i + 1 < totalFrames) mix[i + 1] += pop * 0.45f
            }
        }

        // 7. Seamless Circular Dotted-Eighth Tape Echo / Vault Reverb
        val delaySamples = (beatSec * 0.75 * sr).toInt().coerceAtLeast(1)
        val echo = FloatArray(totalFrames)
        var dRead = totalFrames - delaySamples
        var echoLp = 0.0f
        for (pass in 0 until 2) {
            for (i in 0 until totalFrames) {
                val wet = echo[dRead]
                echoLp = echoLp * 0.45f + (mix[i] + wet * 0.36f) * 0.55f
                echo[i] = echoLp
                dRead++
                if (dRead >= totalFrames) dRead = 0
            }
        }
        for (i in 0 until totalFrames) {
            mix[i] += echo[i] * 0.28f
        }

        // 8. Two-Pole Warm Lo-Fi Low-Pass Filter (~2.5 kHz, pre-warmed across seam)
        val alpha = 0.42f
        var lp1 = 0f
        var lp2 = 0f
        val warmStart = (totalFrames - 2048).coerceAtLeast(0)
        for (i in warmStart until totalFrames) {
            lp1 += alpha * (mix[i] - lp1)
            lp2 += alpha * (lp1 - lp2)
        }
        var peak = 0.001f
        for (i in 0 until totalFrames) {
            lp1 += alpha * (mix[i] - lp1)
            lp2 += alpha * (lp1 - lp2)
            // Soft analog tape saturation
            val sat = tanh((lp2 * 1.25f).toDouble()).toFloat()
            mix[i] = sat
            val absVal = kotlin.math.abs(sat)
            if (absVal > peak) peak = absVal
        }

        // 9. Tiny circular boundary smoothing to guarantee zero click at loop wrap
        val seamSamples = 64
        for (k in 0 until seamSamples) {
            val t = k.toFloat() / seamSamples
            val idxEnd = totalFrames - seamSamples + k
            val avg = (mix[idxEnd] * (1f - t) + mix[k] * t)
            mix[idxEnd] = avg
        }

        // 10. Normalize to comfortable background level and convert to 16-bit PCM
        val norm = (0.68f / peak).coerceAtMost(1.8f)
        val pcm = ShortArray(totalFrames)
        for (i in 0 until totalFrames) {
            val v = (mix[i] * norm).coerceIn(-0.98f, 0.98f)
            pcm[i] = (v * Short.MAX_VALUE).toInt().toShort()
        }
        return pcm
    }

    private fun addKick(mix: FloatArray, start: Int, sr: Int, gain: Float) {
        val len = (0.24 * sr).toInt()
        val total = mix.size
        var phase = 0.0
        for (i in 0 until len) {
            val t = i.toDouble() / sr
            val freq = 46.0 + 78.0 * exp(-t * 28.0)
            val env = exp(-t * 14.5) * (t / 0.004).coerceIn(0.0, 1.0)
            val s = sin(phase)
            phase += 2.0 * PI * freq / sr
            mix[(start + i) % total] += (s * env * gain).toFloat()
        }
    }

    private fun addSnare(mix: FloatArray, start: Int, sr: Int, gain: Float, rng: Random) {
        val len = (0.16 * sr).toInt()
        val total = mix.size
        var lp = 0.0
        var prev = 0.0
        var bodyPhase = 0.0
        for (i in 0 until len) {
            val t = i.toDouble() / sr
            val noise = rng.nextDouble() * 2.0 - 1.0
            lp = lp * 0.55 + noise * 0.45
            val bp = lp - prev * 0.65
            prev = lp
            val nEnv = exp(-t * 24.0)
            val bEnv = exp(-t * 36.0)
            val body = sin(bodyPhase) * bEnv * 0.45
            bodyPhase += 2.0 * PI * 172.0 / sr
            val s = bp * nEnv * 0.9 + body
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
            val env = exp(-t * 78.0)
            mix[(start + i) % total] += (hp * env * gain).toFloat()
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

    companion object {
        private const val TAG = "BackgroundMusicManager"
        private const val SAMPLE_RATE = 22_050
        private const val BPM = 74.0
        private const val BARS = 8
        private const val CHUNK_SAMPLES = 4096
        private const val MUSIC_VOLUME = 0.42f
    }
}
