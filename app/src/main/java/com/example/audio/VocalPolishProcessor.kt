package com.example.audio

import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.sin
import kotlin.math.tanh

/**
 * Pure-Kotlin offline audio post-processor that removes robotic TTS harshness
 * and gives synthesized rival lines a warmer, anime/visual-novel studio presence:
 *  - Gentle low-pass smoothing to tame metallic digital sibilance
 *  - Subtle soft-clipping harmonic warmth
 *  - Airy two-tap booth reflection (micro-reverb)
 *  - Subtle visual-novel accent sting (sparkling chime vs cheeky pluck)
 *  - Clean peak normalization so voices sit warmly above the music loop
 */
object VocalPolishProcessor {

    private const val HEADER_MIN_SIZE = 44

    fun polishWavInPlace(
        rawFile: File,
        outFile: File,
        speaker: RivalSpeaker,
        combo: Int,
        includeSting: Boolean,
    ): Boolean = runCatching {
        val bytes = rawFile.readBytes()
        if (bytes.size <= HEADER_MIN_SIZE) return false

        val header = parseWavHeader(bytes) ?: return false
        if (header.audioFormat != 1 || header.bitsPerSample != 16 || header.channels !in 1..2) {
            return false
        }

        val sr = header.sampleRate.coerceIn(8000, 48000)
        val channels = header.channels
        val dataBytes = header.dataSize.coerceAtMost(bytes.size - header.dataOffset)
        val totalFrames = dataBytes / (2 * channels)
        if (totalFrames <= 0) return false

        // Downmix to crisp mono Float buffer for uniform processing
        val voice = FloatArray(totalFrames)
        val buf = ByteBuffer.wrap(bytes, header.dataOffset, dataBytes).order(ByteOrder.LITTLE_ENDIAN)
        for (i in 0 until totalFrames) {
            var sum = 0f
            for (c in 0 until channels) {
                sum += buf.short.toFloat() / 32768f
            }
            voice[i] = sum / channels
        }

        // Trim leading/trailing dead air from TTS output for snappier anime pacing
        val trimmed = trimSilence(voice, sr)
        if (trimmed.isEmpty()) return false

        // 1. Gentle one-pole high-cut warmth filter (~6.2 kHz for Player, ~5.4 kHz for Opponent)
        val cutoffHz = if (speaker == RivalSpeaker.PLAYER) 6400f else 5400f
        val rc = 1f / (2f * PI.toFloat() * cutoffHz)
        val dt = 1f / sr.toFloat()
        val alpha = (dt / (rc + dt)).coerceIn(0.05f, 0.95f)
        var lp = 0f
        for (i in trimmed.indices) {
            lp += alpha * (trimmed[i] - lp)
            trimmed[i] = lp
        }

        // 2. Subtle harmonic warmth + gentle compression feel via tanh
        val drive = if (speaker == RivalSpeaker.PLAYER) 1.28f else 1.38f
        val normDrive = tanh(drive.toDouble()).toFloat().coerceAtLeast(0.1f)
        for (i in trimmed.indices) {
            trimmed[i] = tanh((trimmed[i] * drive).toDouble()).toFloat() / normDrive
        }

        // 3. Two-tap short booth reflection so vocals feel lively instead of dry robot-in-a-box
        val d1 = (sr * 0.026).toInt().coerceAtLeast(1)
        val d2 = (sr * 0.051).toInt().coerceAtLeast(1)
        val tail = (sr * 0.14).toInt()
        val sting = if (includeSting) buildAccentSting(sr, speaker, combo) else FloatArray(0)
        val stingOverlap = (sr * 0.04).toInt().coerceAtMost(sting.size)
        val voiceStart = (sting.size - stingOverlap).coerceAtLeast(0)
        val outLen = max(sting.size, voiceStart + trimmed.size + tail)
        val mixed = FloatArray(outLen)

        // Lay down crisp visual-novel accent chime intro
        for (i in sting.indices) {
            mixed[i] += sting[i]
        }

        // Lay down polished vocal + micro-reverb
        for (i in trimmed.indices) {
            val dry = trimmed[i]
            val idx = voiceStart + i
            mixed[idx] += dry
            if (idx + d1 < outLen) mixed[idx + d1] += dry * 0.095f
            if (idx + d2 < outLen) mixed[idx + d2] += dry * 0.052f
        }

        // 4. Tiny de-click fade in/out & soft peak normalization
        val fadeSamples = (sr * 0.008).toInt().coerceAtLeast(1).coerceAtMost(outLen / 4)
        for (i in 0 until fadeSamples) {
            val f = i.toFloat() / fadeSamples
            mixed[i] *= f
            mixed[outLen - 1 - i] *= f
        }

        var peak = 0f
        for (s in mixed) {
            val a = abs(s)
            if (a > peak) peak = a
        }
        val gain = if (peak > 0.01f) (0.88f / peak).coerceAtMost(2.2f) else 1f

        val pcmOut = ByteArrayOutputStream(outLen * 2 + 44)
        val headerBuf = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN)
        headerBuf.put("RIFF".toByteArray(Charsets.US_ASCII))
        headerBuf.putInt(36 + outLen * 2)
        headerBuf.put("WAVE".toByteArray(Charsets.US_ASCII))
        headerBuf.put("fmt ".toByteArray(Charsets.US_ASCII))
        headerBuf.putInt(16)
        headerBuf.putShort(1) // PCM
        headerBuf.putShort(1) // Mono
        headerBuf.putInt(sr)
        headerBuf.putInt(sr * 2)
        headerBuf.putShort(2)
        headerBuf.putShort(16)
        headerBuf.put("data".toByteArray(Charsets.US_ASCII))
        headerBuf.putInt(outLen * 2)
        pcmOut.write(headerBuf.array())

        val sampleBuf = ByteBuffer.allocate(outLen * 2).order(ByteOrder.LITTLE_ENDIAN)
        for (s in mixed) {
            val clamped = (s * gain).coerceIn(-0.98f, 0.98f)
            sampleBuf.putShort((clamped * 32767f).toInt().toShort())
        }
        pcmOut.write(sampleBuf.array())

        outFile.writeBytes(pcmOut.toByteArray())
        true
    }.getOrDefault(false)

    private fun trimSilence(samples: FloatArray, sr: Int): FloatArray {
        val threshold = 0.012f
        val pad = (sr * 0.025).toInt()
        var start = 0
        while (start < samples.size && abs(samples[start]) < threshold) start++
        var end = samples.size - 1
        while (end > start && abs(samples[end]) < threshold) end--
        if (start >= end) return samples
        val s = (start - pad).coerceAtLeast(0)
        val e = (end + pad).coerceAtMost(samples.size - 1)
        return samples.copyOfRange(s, e + 1)
    }

    /**
     * Synthesizes a brief sparkling visual-novel accent sting before each line:
     *  - PLAYER: ascending sweet heart-chime sparkle (brighter on higher combos!)
     *  - OPPONENT: cheeky teasing minor-third double pluck
     */
    private fun buildAccentSting(sr: Int, speaker: RivalSpeaker, combo: Int): FloatArray {
        val durSec = if (speaker == RivalSpeaker.PLAYER) 0.17 else 0.15
        val len = (sr * durSec).toInt()
        val out = FloatArray(len)
        val semiBoost = (combo.coerceIn(0, 8) * 0.5)
        val boost = Math.pow(2.0, semiBoost / 12.0)

        for (i in 0 until len) {
            val t = i.toDouble() / sr
            val sample = if (speaker == RivalSpeaker.PLAYER) {
                val n1 = if (t < 0.09) sin(2.0 * PI * (784.0 * boost) * t) * exp(-t * 28.0) else 0.0
                val t2 = t - 0.055
                val n2 = if (t2 >= 0.0) {
                    (sin(2.0 * PI * (1174.66 * boost) * t2) * 0.75 + sin(2.0 * PI * (1567.98 * boost) * t2) * 0.25) * exp(-t2 * 22.0)
                } else 0.0
                (n1 * 0.65 + n2 * 0.85) * 0.20
            } else {
                val n1 = if (t < 0.085) sin(2.0 * PI * 523.25 * t) * exp(-t * 30.0) else 0.0
                val t2 = t - 0.055
                val n2 = if (t2 >= 0.0) sin(2.0 * PI * 622.25 * t2) * exp(-t2 * 26.0) else 0.0
                (n1 * 0.70 + n2 * 0.75) * 0.18
            }
            out[i] = sample.toFloat()
        }
        return out
    }

    private data class WavHeader(
        val audioFormat: Int,
        val channels: Int,
        val sampleRate: Int,
        val bitsPerSample: Int,
        val dataOffset: Int,
        val dataSize: Int,
    )

    private fun parseWavHeader(bytes: ByteArray): WavHeader? {
        if (bytes.size < HEADER_MIN_SIZE) return null
        val riff = String(bytes, 0, 4, Charsets.US_ASCII)
        val wave = String(bytes, 8, 4, Charsets.US_ASCII)
        if (riff != "RIFF" || wave != "WAVE") return null

        var offset = 12
        var format = 0
        var channels = 0
        var sampleRate = 0
        var bits = 0
        var dataOffset = -1
        var dataSize = 0

        val bb = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        while (offset + 8 <= bytes.size) {
            val id = String(bytes, offset, 4, Charsets.US_ASCII)
            val size = bb.getInt(offset + 4)
            if (size < 0 || offset + 8 + size > bytes.size) break
            when (id) {
                "fmt " -> if (size >= 16) {
                    format = bb.getShort(offset + 8).toInt() and 0xFFFF
                    channels = bb.getShort(offset + 10).toInt() and 0xFFFF
                    sampleRate = bb.getInt(offset + 12)
                    bits = bb.getShort(offset + 22).toInt() and 0xFFFF
                }
                "data" -> {
                    dataOffset = offset + 8
                    dataSize = size
                    break
                }
            }
            offset += 8 + size + (size and 1)
        }
        if (dataOffset < 0 || format == 0 || sampleRate == 0) return null
        return WavHeader(format, channels, sampleRate, bits, dataOffset, dataSize)
    }
}
