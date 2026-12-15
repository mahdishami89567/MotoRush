package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Lightweight procedural arcade synthwave backing track for MotoRush.
 * Plays an energetic 128 BPM bass + arpeggio groove when musicEnabled is true.
 */
class MusicManager {
    @Volatile
    var musicEnabled: Boolean = true
        set(value) {
            field = value
            if (!value) pause() else if (isActive) resume()
        }

    @Volatile
    private var isActive = false
    @Volatile
    private var isPaused = false
    private var worker: Thread? = null

    private val sampleRate = 22050
    private val patternFreqs = doubleArrayOf(
        110.0, 110.0, 164.81, 110.0,
        130.81, 130.81, 196.00, 130.81,
        146.83, 146.83, 220.00, 146.83,
        98.00, 98.00, 146.83, 196.00,
    )

    fun start() {
        isActive = true
        isPaused = false
        if (!musicEnabled || worker != null) return
        worker = Thread({
            val stepSamples = (sampleRate * 0.14).toInt()
            val minBytes = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
            ).coerceAtLeast(stepSamples * 2)

            val track = try {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBytes)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            } catch (_: Throwable) {
                worker = null
                return@Thread
            }

            try {
                track.play()
                val buf = ShortArray(stepSamples)
                var step = 0
                while (isActive) {
                    if (!musicEnabled || isPaused) {
                        buf.fill(0)
                        track.write(buf, 0, buf.size)
                        Thread.sleep(60)
                        continue
                    }
                    val bassFreq = patternFreqs[step % patternFreqs.size]
                    val leadFreq = bassFreq * 4.0
                    for (i in buf.indices) {
                        val t = i.toDouble() / sampleRate
                        val env = exp(-t * 11.0)
                        val bass = sin(2.0 * PI * bassFreq * t) * 0.65
                        val lead = if (step % 2 == 0) sin(2.0 * PI * leadFreq * t) * 0.25 else 0.0
                        val sample = ((bass + lead) * env * 4800.0).toInt()
                            .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                        buf[i] = sample
                    }
                    track.write(buf, 0, buf.size)
                    step++
                }
            } catch (_: Throwable) {
            } finally {
                try {
                    track.stop()
                    track.release()
                } catch (_: Throwable) {}
                worker = null
            }
        }, "MotoRush-Music").apply {
            isDaemon = true
            start()
        }
    }

    fun pause() {
        isPaused = true
    }

    fun resume() {
        isPaused = false
        if (isActive && musicEnabled && worker == null) {
            start()
        }
    }

    fun stop() {
        isActive = false
        isPaused = true
        worker = null
    }
}
