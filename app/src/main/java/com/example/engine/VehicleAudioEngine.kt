package com.example.engine

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

/**
 * Lightweight procedural native AudioTrack synthesizer for engine harmonics, horn,
 * tire screech, indicator clicks, gear shifts, and reward chimes. Zero external MP3 assets required.
 */
class VehicleAudioEngine(private val context: Context) {
    private val sampleRate = 22050
    private var audioTrack: AudioTrack? = null
    @Volatile private var running = false
    private var audioThread: Thread? = null

    @Volatile var engineVolume = 0.65f
    @Volatile var sfxVolume = 0.75f
    @Volatile var musicVolume = 0.45f
    @Volatile var vibrationEnabled = true

    @Volatile private var currentRpm = 900f
    @Volatile private var baseFreq = 62f
    @Volatile private var hornOn = false
    @Volatile private var driftLevel = 0f
    @Volatile private var musicBeatPhase = 0.0
    @Volatile private var muted = true

    private var oneShotTimer = 0f
    private var oneShotFreq = 0f
    private var oneShotType = 0 // 1=shift, 2=crash, 3=chime, 4=tick

    fun updateTelemetry(
        rpm: Float,
        engineBaseFreq: Float,
        hornActive: Boolean,
        drift: Float,
        isPlaying: Boolean
    ) {
        currentRpm = rpm
        baseFreq = engineBaseFreq
        hornOn = hornActive
        driftLevel = drift
        muted = !isPlaying
    }

    fun triggerShift() {
        oneShotType = 1
        oneShotTimer = 0.10f
        oneShotFreq = 95f
        vibrate(20)
    }

    fun triggerCrash(intensity: Float) {
        oneShotType = 2
        oneShotTimer = 0.24f
        oneShotFreq = 70f
        vibrate((30 + intensity * 12).toLong().coerceIn(30, 140))
    }

    fun triggerCoinChime() {
        oneShotType = 3
        oneShotTimer = 0.38f
        oneShotFreq = 880f
        vibrate(35)
    }

    fun triggerIndicatorTick() {
        oneShotType = 4
        oneShotTimer = 0.04f
        oneShotFreq = 1200f
    }

    fun start() {
        if (running) return
        val bufSize = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(2048)

        audioTrack = try {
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
                .setBufferSizeInBytes(bufSize)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
                .apply { play() }
        } catch (_: Exception) {
            null
        } ?: return

        running = true
        audioThread = Thread {
            val chunk = ShortArray(512)
            var engPhase = 0.0
            var engSubPhase = 0.0
            var hornPhaseA = 0.0
            var hornPhaseB = 0.0
            var oneShotPhase = 0.0
            val invSr = 1.0 / sampleRate
            val twoPi = 2.0 * PI

            while (running) {
                if (muted) {
                    chunk.fill(0)
                    try {
                        audioTrack?.write(chunk, 0, chunk.size)
                        Thread.sleep(20)
                    } catch (_: Exception) {
                        break
                    }
                    continue
                }
                for (i in chunk.indices) {
                    // Dynamic engine harmonic synthesis
                    val freq = baseFreq * (0.68 + (currentRpm / 6500.0) * 1.95)
                    engPhase += twoPi * freq * invSr
                    engSubPhase += twoPi * (freq * 0.5) * invSr
                    val engRaw = (sin(engPhase) * 0.45 + sin(engPhase * 2.0) * 0.25 + sin(engSubPhase) * 0.30)
                    var sample = engRaw * (engineVolume * 0.24)

                    // Subtle ambient synth pulse for driving atmosphere
                    if (musicVolume > 0.02f) {
                        musicBeatPhase += invSr
                        val beatPos = musicBeatPhase % 0.5
                        val kickEnv = kotlin.math.exp(-beatPos * 14.0)
                        val bassNote = when (((musicBeatPhase / 2.0).toInt()) % 4) {
                            0 -> 55.0
                            1 -> 65.4
                            2 -> 49.0
                            else -> 61.7
                        }
                        sample += sin(twoPi * bassNote * musicBeatPhase) * kickEnv * musicVolume * 0.09
                    }

                    // Dual-tone Indian car horn
                    if (hornOn) {
                        hornPhaseA += twoPi * 410.0 * invSr
                        hornPhaseB += twoPi * 505.0 * invSr
                        sample += (sin(hornPhaseA) + sin(hornPhaseB)) * 0.20 * sfxVolume
                    }

                    // Tire screech noise on hard drift
                    if (driftLevel > 0.2f) {
                        sample += (Random.nextDouble() * 2.0 - 1.0) * (driftLevel * 0.09 * sfxVolume)
                    }

                    // One-shot SFX
                    if (oneShotTimer > 0f) {
                        oneShotTimer -= invSr.toFloat()
                        when (oneShotType) {
                            1 -> { // Gear shift thud
                                oneShotPhase += twoPi * oneShotFreq * invSr
                                sample += sin(oneShotPhase) * 0.35 * sfxVolume * (oneShotTimer / 0.10f)
                            }
                            2 -> { // Crash thump
                                sample += (Random.nextDouble() * 2.0 - 1.0) * 0.42 * sfxVolume * (oneShotTimer / 0.24f)
                            }
                            3 -> { // Coin/mission chime
                                val f = if (oneShotTimer > 0.19f) 784.0 else 1046.5
                                oneShotPhase += twoPi * f * invSr
                                sample += sin(oneShotPhase) * 0.28 * sfxVolume * (oneShotTimer / 0.38f)
                            }
                            4 -> { // Indicator tick
                                oneShotPhase += twoPi * 1150.0 * invSr
                                sample += sin(oneShotPhase) * 0.16 * sfxVolume * (oneShotTimer / 0.04f)
                            }
                        }
                    }

                    val clamped = (sample * 32767.0).toInt().coerceIn(-32767, 32767)
                    chunk[i] = clamped.toShort()
                }
                try {
                    audioTrack?.write(chunk, 0, chunk.size)
                } catch (_: Exception) {
                    break
                }
            }
        }.apply {
            isDaemon = true
            start()
        }
    }

    fun stop() {
        running = false
        try {
            audioThread?.join(250)
        } catch (_: Exception) {}
        try {
            audioTrack?.pause()
            audioTrack?.flush()
            audioTrack?.release()
        } catch (_: Exception) {}
        audioTrack = null
        audioThread = null
    }

    @Suppress("DEPRECATION")
    fun vibrate(ms: Long) {
        if (!vibrationEnabled) return
        try {
            val vib = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
            } else {
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            } ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vib.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                vib.vibrate(ms)
            }
        } catch (_: Exception) {}
    }
}
