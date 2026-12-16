package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaPlayer
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Lightweight procedural sound effects & haptic manager.
 * Synthesizes crisp PCM arcade sound clips in memory so zero large audio assets are required
 * and playback works completely offline with negligible latency.
 */
class SoundManager(private val context: Context) {
    var sfxEnabled: Boolean = true
    var vibrationEnabled: Boolean = true

    private val sampleRate = 22050
    private val coinPcm = synthCoinChime()
    private val jumpPcm = synthSweep(220.0, 520.0, 0.14)
    private val landPcm = synthSweep(140.0, 48.0, 0.16)
    private val stuntPcm = synthChord(listOf(523.25, 659.25, 783.99), 0.24)
    private val crashPcm = synthNoiseImpact(0.32)
    private val clickPcm = synthSweep(640.0, 880.0, 0.045)
    private val victoryPcm = synthArpeggio(listOf(523.25, 659.25, 783.99, 1046.50), 0.42)
    private val failPcm = synthArpeggio(listOf(392.0, 311.13, 246.94), 0.36)
    private val boostPcm = synthSweep(300.0, 960.0, 0.20)

    private var engineTrack: AudioTrack? = null
    private var engineThread: Thread? = null
    @Volatile
    private var engineRunning = false
    @Volatile
    private var enginePlaying = false
    @Volatile
    private var targetRpmFactor = 0.2f
    @Volatile
    private var engineIdleHz = 62f
    @Volatile
    private var engineMaxHz = 210f
    @Volatile
    private var harmonic2Gain = 0.35f
    @Volatile
    private var harmonic3Gain = 0.18f
    @Volatile
    private var superchargerWhine = 0f

    fun setEngineProfile(profile: com.example.entities.EngineSoundProfile) {
        engineIdleHz = profile.idleHz
        engineMaxHz = profile.maxHz
        harmonic2Gain = profile.harmonic2Gain
        harmonic3Gain = profile.harmonic3Gain
        superchargerWhine = profile.superchargerWhine
    }

    fun startEngineLoop() {
        if (!sfxEnabled) return
        if (engineRunning) {
            enginePlaying = true
            return
        }
        engineRunning = true
        enginePlaying = true
        engineThread = Thread({
            val bufSamples = 1024
            val minBytes = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
            ).coerceAtLeast(bufSamples * 2)

            val track = try {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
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
                engineRunning = false
                return@Thread
            }

            engineTrack = track
            try {
                track.play()
                val buf = ShortArray(bufSamples)
                var phase = 0.0
                var whinePhase = 0.0
                var smoothRpm = 0.2
                while (engineRunning) {
                    if (!sfxEnabled || !enginePlaying) {
                        buf.fill(0)
                        track.write(buf, 0, buf.size)
                        Thread.sleep(30)
                        continue
                    }
                    smoothRpm += (targetRpmFactor - smoothRpm) * 0.14
                    val baseFreq = engineIdleHz + smoothRpm * (engineMaxHz - engineIdleHz)
                    val whineFreq = 1200.0 + smoothRpm * 2400.0
                    val amp = 1350.0 + smoothRpm * 1650.0
                    for (i in buf.indices) {
                        phase += 2.0 * PI * baseFreq / sampleRate
                        if (phase > 2.0 * PI) phase -= 2.0 * PI
                        whinePhase += 2.0 * PI * whineFreq / sampleRate
                        if (whinePhase > 2.0 * PI) whinePhase -= 2.0 * PI

                        val wave = 0.56 * sin(phase) +
                            harmonic2Gain * sin(phase * 2.0) +
                            harmonic3Gain * sin(phase * 3.0) +
                            (superchargerWhine * smoothRpm) * sin(whinePhase)
                        buf[i] = (wave * amp).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                    }
                    track.write(buf, 0, buf.size)
                }
            } catch (_: Throwable) {
            } finally {
                try {
                    track.stop()
                    track.release()
                } catch (_: Throwable) {}
                engineTrack = null
            }
        }, "MotoRush-EngineAudio").apply {
            isDaemon = true
            start()
        }
    }

    fun updateEngineRpm(speedMps: Float, throttle: Float, isPausedOrEnded: Boolean) {
        if (isPausedOrEnded || !sfxEnabled) {
            enginePlaying = false
            return
        }
        enginePlaying = true
        val speedFactor = (kotlin.math.abs(speedMps) / 28f).coerceIn(0f, 1f)
        targetRpmFactor = (0.15f + speedFactor * 0.55f + throttle * 0.35f).coerceIn(0.15f, 1.0f)
    }

    fun pauseEngineLoop() {
        enginePlaying = false
    }

    fun stopAll() {
        engineRunning = false
        enginePlaying = false
        engineThread = null
    }

    fun playCoin() = playPcmAsync(coinPcm, 0.38f)
    fun playJump() = playPcmAsync(jumpPcm, 0.30f)
    fun playLand(heavy: Boolean = false) {
        playPcmAsync(landPcm, if (heavy) 0.45f else 0.25f)
        if (heavy) vibrate(22L)
    }
    fun playStunt() {
        playPcmAsync(stuntPcm, 0.42f)
        vibrate(28L)
    }
    fun playCrash() {
        playPcmAsync(crashPcm, 0.55f)
        vibrate(95L)
    }
    fun playClick() = playPcmAsync(clickPcm, 0.25f)
    fun playVictory() {
        playPcmAsync(victoryPcm, 0.48f)
        vibrate(45L)
    }
    fun playFail() = playPcmAsync(failPcm, 0.40f)
    fun playBoost() {
        playPcmAsync(boostPcm, 0.36f)
        vibrate(30L)
    }

    private fun vibrate(durationMs: Long) {
        if (!vibrationEnabled) return
        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (vibrator?.hasVibrator() == true) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator.vibrate(VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(durationMs)
                }
            }
        } catch (_: Throwable) {}
    }

    private fun playPcmAsync(pcm: ShortArray, volume: Float) {
        if (!sfxEnabled) return
        Thread({
            try {
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(pcm.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                track.write(pcm, 0, pcm.size)
                track.setVolume(volume.coerceIn(0f, 1f))
                track.play()
                val ms = (pcm.size * 1000L / sampleRate) + 40L
                Thread.sleep(ms)
                track.stop()
                track.release()
            } catch (_: Throwable) {}
        }, "MotoRush-SFX").apply {
            isDaemon = true
            start()
        }
    }

    private fun synthCoinChime(): ShortArray {
        val count = (sampleRate * 0.16).toInt()
        return ShortArray(count) { i ->
            val t = i.toDouble() / sampleRate
            val freq = if (t < 0.06) 987.77 else 1318.51
            val env = exp(-t * 18.0)
            (sin(2.0 * PI * freq * t) * env * 18000.0).toInt().toShort()
        }
    }

    private fun synthSweep(f0: Double, f1: Double, durationSec: Double): ShortArray {
        val count = (sampleRate * durationSec).toInt()
        var phase = 0.0
        return ShortArray(count) { i ->
            val p = i.toDouble() / count
            val freq = f0 + (f1 - f0) * p
            phase += 2.0 * PI * freq / sampleRate
            val env = (1.0 - p)
            (sin(phase) * env * 16000.0).toInt().toShort()
        }
    }

    private fun synthChord(freqs: List<Double>, durationSec: Double): ShortArray {
        val count = (sampleRate * durationSec).toInt()
        return ShortArray(count) { i ->
            val t = i.toDouble() / sampleRate
            val env = exp(-t * 7.5)
            var sum = 0.0
            for (f in freqs) sum += sin(2.0 * PI * f * t)
            ((sum / freqs.size) * env * 17000.0).toInt().toShort()
        }
    }

    private fun synthArpeggio(freqs: List<Double>, durationSec: Double): ShortArray {
        val count = (sampleRate * durationSec).toInt()
        val noteLen = count / freqs.size.coerceAtLeast(1)
        return ShortArray(count) { i ->
            val noteIdx = (i / noteLen).coerceIn(0, freqs.lastIndex)
            val localT = (i % noteLen).toDouble() / sampleRate
            val env = exp(-localT * 10.0)
            (sin(2.0 * PI * freqs[noteIdx] * localT) * env * 17000.0).toInt().toShort()
        }
    }

    private fun synthNoiseImpact(durationSec: Double): ShortArray {
        val count = (sampleRate * durationSec).toInt()
        var seed = 1337
        return ShortArray(count) { i ->
            val t = i.toDouble() / sampleRate
            seed = (seed * 1103515245 + 12345) and 0x7fffffff
            val noise = (seed / 1073741824.0) - 1.0
            val thump = sin(2.0 * PI * 75.0 * t)
            val env = exp(-t * 9.0)
            ((noise * 0.65 + thump * 0.35) * env * 22000.0).toInt().toShort()
        }
    }
}
