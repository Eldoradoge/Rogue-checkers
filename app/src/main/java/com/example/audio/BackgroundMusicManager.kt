package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Process
import android.util.Log
import com.example.game.MusicTrackCatalog
import java.util.LinkedHashMap
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock

/**
 * Streams seamless, skin-themed 16-bit Gothic Lo-Fi loops synthesized by [MusicLoopComposer].
 * Supports instant track switching (including live CD previews in the Reliquary store),
 * lightweight LRU buffer caching, pause/resume on app backgrounding, and zero external assets.
 */
class BackgroundMusicManager {

    private val lock = ReentrantLock()
    private val wakeCondition = lock.newCondition()

    @Volatile
    private var musicEnabled = true

    @Volatile
    private var hostActive = true

    @Volatile
    private var released = false

    @Volatile
    private var activeTrackId = MusicTrackCatalog.tracks.first().id

    @Volatile
    private var trackVersion = 0

    // Keep at most 3 synthesized loops cached (~3.3 MB max)
    private val cache = object : LinkedHashMap<String, ShortArray>(4, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, ShortArray>?): Boolean = size > 3
    }

    private var playbackThread: Thread? = null
    private var audioTrack: AudioTrack? = null

    init {
        startPlaybackThread()
    }

    fun setTrack(trackId: String) {
        val resolved = MusicTrackCatalog.getTrack(trackId).id
        lock.withLock {
            if (activeTrackId == resolved) return
            activeTrackId = resolved
            trackVersion++
            wakeCondition.signalAll()
        }
    }

    fun setEnabled(enabled: Boolean) {
        lock.withLock {
            if (musicEnabled == enabled) return
            musicEnabled = enabled
            wakeCondition.signalAll()
        }
    }

    fun onHostResume() {
        lock.withLock {
            hostActive = true
            wakeCondition.signalAll()
        }
    }

    fun onHostPause() {
        lock.withLock {
            hostActive = false
            wakeCondition.signalAll()
        }
    }

    fun release() {
        val threadToJoin: Thread?
        lock.withLock {
            if (released) return
            released = true
            musicEnabled = false
            hostActive = false
            threadToJoin = playbackThread
            wakeCondition.signalAll()
        }
        try {
            threadToJoin?.join(450)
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
            }

            val chunk = ShortArray(CHUNK_SAMPLES)
            var track: AudioTrack? = null
            var isPlaying = false
            var currentBuffer: ShortArray? = null
            var loadedVersion = -1
            var loadedTrackId = ""
            var frameOffset = 0

            while (true) {
                val targetId: String
                val targetVersion: Int
                lock.withLock {
                    if (released) break
                    if (!musicEnabled || !hostActive) {
                        if (isPlaying) {
                            try {
                                track?.pause()
                                track?.flush()
                            } catch (_: Throwable) {
                            }
                            isPlaying = false
                        }
                        try {
                            wakeCondition.await()
                        } catch (_: InterruptedException) {
                            if (released) break
                        }
                        continue
                    }
                    targetId = activeTrackId
                    targetVersion = trackVersion
                }

                // Synthesize / switch loop seamlessly if the selected track changed
                if (currentBuffer == null || loadedTrackId != targetId || loadedVersion != targetVersion) {
                    val cached = lock.withLock { cache[targetId] }
                    val buffer = cached ?: try {
                        val composed = MusicLoopComposer.synthesize(MusicTrackCatalog.getTrack(targetId))
                        lock.withLock { cache[targetId] = composed }
                        composed
                    } catch (t: Throwable) {
                        Log.w(TAG, "Failed to synthesize track $targetId", t)
                        lock.withLock {
                            if (!released) {
                                try {
                                    wakeCondition.awaitNanos(1_000_000_000L)
                                } catch (_: InterruptedException) {
                                    if (released) break
                                }
                            }
                        }
                        continue
                    }
                    // If user already flicked to another CD while synthesizing, skip straight to newest!
                    val stillCurrent = lock.withLock { activeTrackId == targetId && trackVersion == targetVersion }
                    if (!stillCurrent) continue

                    currentBuffer = buffer
                    loadedTrackId = targetId
                    loadedVersion = targetVersion
                    frameOffset = 0
                    if (isPlaying) {
                        try {
                            track?.pause()
                            track?.flush()
                            track?.play()
                        } catch (_: Throwable) {
                        }
                    }
                }

                if (track == null) {
                    track = createAudioTrack()
                    if (track == null) {
                        lock.withLock {
                            if (!released) {
                                try {
                                    wakeCondition.awaitNanos(1_500_000_000L)
                                } catch (_: InterruptedException) {
                                    if (released) break
                                }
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
                        continue
                    }
                }

                val buf = currentBuffer
                val total = buf.size
                var copied = 0
                while (copied < chunk.size) {
                    val remaining = total - frameOffset
                    val toCopy = minOf(chunk.size - copied, remaining)
                    System.arraycopy(buf, frameOffset, chunk, copied, toCopy)
                    copied += toCopy
                    frameOffset += toCopy
                    if (frameOffset >= total) frameOffset = 0
                }

                try {
                    val written = track.write(chunk, 0, chunk.size)
                    if (written < 0) {
                        releaseTrack()
                        track = null
                        isPlaying = false
                    }
                } catch (_: Throwable) {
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
                MusicLoopComposer.SAMPLE_RATE,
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
                .setSampleRate(MusicLoopComposer.SAMPLE_RATE)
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
            Log.w(TAG, "Unable to create AudioTrack", t)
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

    companion object {
        private const val TAG = "BackgroundMusicManager"
        private const val CHUNK_SAMPLES = 4096
        private const val MUSIC_VOLUME = 0.42f
    }
}
