package com.example.game

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

enum class Waveform {
    SINE,
    SQUARE,
    SAWTOOTH,
    TRIANGLE
}

enum class ClickSoundProfile(
    val toneType: Int,
    val durationMs: Int
) {
    CRISP_ACK(ToneGenerator.TONE_PROP_ACK, 30),
    SOFT_BEEP(ToneGenerator.TONE_PROP_BEEP, 25),
    DUAL_CHIME(ToneGenerator.TONE_PROP_BEEP2, 35),
    RETRO_DTMF(ToneGenerator.TONE_DTMF_1, 28),
    HI_PULSE(ToneGenerator.TONE_SUP_PIP, 25);

    companion object {
        fun fromName(raw: String?): ClickSoundProfile =
            entries.firstOrNull { it.name == raw } ?: CRISP_ACK
    }
}

class SoundEngine(context: Context) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    @OptIn(ExperimentalCoroutinesApi::class)
    private val toneDispatcher = Dispatchers.IO.limitedParallelism(1)
    private val cleanupScope = CoroutineScope(SupervisorJob() + toneDispatcher)

    @Volatile
    var soundEnabled: Boolean = true

    @Volatile
    var clickSoundProfile: ClickSoundProfile = ClickSoundProfile.CRISP_ACK

    private val sampleRate = 44100
    private val masterGain = 0.4

    private val clickPcmMap by lazy {
        mapOf(
            ClickSoundProfile.CRISP_ACK to renderNote(Waveform.SQUARE, 900.0, 900.0, 30, 0.25),
            ClickSoundProfile.SOFT_BEEP to renderNote(Waveform.SINE, 760.0, 760.0, 25, 0.25),
            ClickSoundProfile.DUAL_CHIME to renderNote(Waveform.TRIANGLE, 1120.0, 1280.0, 35, 0.25),
            ClickSoundProfile.RETRO_DTMF to renderNote(Waveform.SQUARE, 697.0, 1209.0, 28, 0.22),
            ClickSoundProfile.HI_PULSE to renderNote(Waveform.SINE, 1480.0, 1480.0, 25, 0.24)
        )
    }
    private val wordDonePcm by lazy {
        concat(
            renderNote(Waveform.SINE, 660.0, 660.0, 70, 0.5),
            renderNote(Waveform.SINE, 990.0, 990.0, 70, 0.5)
        )
    }
    private val errorPcm by lazy { renderNote(Waveform.SAWTOOTH, 160.0, 110.0, 150, 0.4) }
    private val bonusPcm by lazy {
        concat(
            renderNote(Waveform.TRIANGLE, 1047.0, 1047.0, 60, 0.45),
            renderNote(Waveform.TRIANGLE, 1319.0, 1319.0, 60, 0.45),
            renderNote(Waveform.TRIANGLE, 1568.0, 1568.0, 60, 0.45),
            renderNote(Waveform.TRIANGLE, 2093.0, 2093.0, 60, 0.45)
        )
    }
    private val tickPcm by lazy { renderNote(Waveform.SINE, 1200.0, 1200.0, 40, 0.2) }
    private val countdownTickPcm by lazy { renderNote(Waveform.SINE, 520.0, 520.0, 120, 0.45) }
    private val countdownGoPcm by lazy { renderNote(Waveform.SINE, 880.0, 880.0, 250, 0.45) }
    private val gameOverPcm by lazy {
        concat(
            renderNote(Waveform.SQUARE, 523.0, 523.0, 150, 0.35),
            renderNote(Waveform.SQUARE, 392.0, 392.0, 150, 0.35),
            renderNote(Waveform.SQUARE, 262.0, 262.0, 150, 0.35)
        )
    }
    private val unlockPcm by lazy {
        concat(
            renderNote(Waveform.TRIANGLE, 523.0, 523.0, 80, 0.45),
            renderNote(Waveform.TRIANGLE, 659.0, 659.0, 80, 0.45),
            renderNote(Waveform.TRIANGLE, 784.0, 784.0, 80, 0.45),
            renderNote(Waveform.TRIANGLE, 1047.0, 1047.0, 80, 0.45),
            renderNote(Waveform.TRIANGLE, 1319.0, 1319.0, 80, 0.45),
            renderNote(Waveform.TRIANGLE, 1568.0, 1568.0, 400, 0.45)
        )
    }
    private val buttonTapPcm by lazy { renderNote(Waveform.SINE, 600.0, 600.0, 20, 0.3) }

    private val toneLock = Any()
    private var toneGenerator: ToneGenerator? = null
    @Volatile
    private var released: Boolean = false

    private fun ensureToneGeneratorLocked(): ToneGenerator? {
        if (released) return null
        if (toneGenerator == null) {
            toneGenerator = try {
                ToneGenerator(AudioManager.STREAM_MUSIC, 65)
            } catch (_: Throwable) {
                null
            }
        }
        return toneGenerator
    }

    fun warmUp() {
        scope.launch(Dispatchers.Default) {
            // Defer warm-up past initial window launch so audio HAL and waveform synthesis
            // do not compete with the first rendered frame.
            delay(500L)
            if (released) return@launch
            clickPcmMap
            wordDonePcm
            errorPcm
            bonusPcm
            tickPcm
            countdownTickPcm
            countdownGoPcm
            gameOverPcm
            unlockPcm
            buttonTapPcm
            if (released) return@launch
            scope.launch(toneDispatcher) {
                synchronized(toneLock) {
                    ensureToneGeneratorLocked()
                }
            }
        }
    }

    fun click() {
        val profile = clickSoundProfile
        playToneOrFallback(profile.toneType, profile.durationMs) {
            clickPcmMap[profile] ?: clickPcmMap.getValue(ClickSoundProfile.CRISP_ACK)
        }
    }

    fun previewClick(profile: ClickSoundProfile) {
        playToneOrFallback(profile.toneType, profile.durationMs) {
            clickPcmMap[profile] ?: clickPcmMap.getValue(ClickSoundProfile.CRISP_ACK)
        }
    }

    fun wordDone() = playPcm { wordDonePcm }
    fun error() = playToneOrFallback(ToneGenerator.TONE_PROP_NACK, 150) { errorPcm }
    fun bonus() = playPcm { bonusPcm }
    fun tick() = playPcm { tickPcm }
    fun countdown(n: Int) = playPcm { if (n == 0) countdownGoPcm else countdownTickPcm }
    fun gameOver() = playPcm { gameOverPcm }
    fun unlock() = playPcm { unlockPcm }
    fun buttonTap() = playPcm { buttonTapPcm }

    fun stopActiveTone() {
        if (released) return
        scope.launch(toneDispatcher) {
            synchronized(toneLock) {
                try {
                    toneGenerator?.stopTone()
                } catch (_: Throwable) {
                }
            }
        }
    }

    private fun playToneOrFallback(
        toneType: Int,
        durationMs: Int,
        fallbackProvider: () -> ShortArray
    ) {
        if (!soundEnabled || released) return
        scope.launch(toneDispatcher) {
            if (!soundEnabled || released) return@launch
            val played = synchronized(toneLock) {
                val gen = ensureToneGeneratorLocked() ?: return@synchronized false
                try {
                    gen.stopTone()
                    gen.startTone(toneType, durationMs)
                } catch (_: Throwable) {
                    false
                }
            }
            if (!played) {
                playPcm(fallbackProvider)
            }
        }
    }

    fun release() {
        released = true
        scope.cancel()
        cleanupScope.launch {
            synchronized(toneLock) {
                try {
                    toneGenerator?.stopTone()
                    toneGenerator?.release()
                } catch (_: Throwable) {
                } finally {
                    toneGenerator = null
                }
            }
        }
    }

    fun vibrate() {
        if (!soundEnabled || released) return
        scope.launch {
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    val vm = appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                    vm?.defaultVibrator?.vibrate(
                        VibrationEffect.createOneShot(40L, VibrationEffect.DEFAULT_AMPLITUDE)
                    )
                } else {
                    @Suppress("DEPRECATION")
                    val vibrator = appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        vibrator?.vibrate(
                            VibrationEffect.createOneShot(40L, VibrationEffect.DEFAULT_AMPLITUDE)
                        )
                    } else {
                        @Suppress("DEPRECATION")
                        vibrator?.vibrate(40L)
                    }
                }
            } catch (_: Throwable) {
            }
        }
    }

    private fun playPcm(pcmProvider: () -> ShortArray) {
        if (!soundEnabled || released) return
        scope.launch {
            if (!soundEnabled || released) return@launch
            var track: AudioTrack? = null
            try {
                val pcm = pcmProvider()
                if (pcm.isEmpty() || !soundEnabled || released) return@launch
                val byteCount = pcm.size * 2
                val minBuf = AudioTrack.getMinBufferSize(
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                )
                if (minBuf <= 0) return@launch
                track = AudioTrack.Builder()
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
                    .setBufferSizeInBytes(minBuf.coerceAtLeast(byteCount))
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()

                track.write(pcm, 0, pcm.size)
                track.play()
                val durationMs = (pcm.size * 1000L) / sampleRate + 60L
                delay(durationMs)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
            } finally {
                try {
                    track?.stop()
                } catch (_: Throwable) {
                }
                try {
                    track?.release()
                } catch (_: Throwable) {
                }
            }
        }
    }

    private fun renderNote(
        waveform: Waveform,
        startFreq: Double,
        endFreq: Double,
        durationMs: Int,
        volume: Double
    ): ShortArray {
        val totalSamples = (sampleRate * durationMs) / 1000
        if (totalSamples <= 0) return ShortArray(0)
        val out = ShortArray(totalSamples)
        var phase = 0.0
        val fadeSamples = (sampleRate * 2) / 1000 // 2ms gentle attack to prevent pop
        val safeVol = volume.coerceAtLeast(0.002)
        for (i in 0 until totalSamples) {
            val t = i.toDouble() / totalSamples
            val freq = startFreq + (endFreq - startFreq) * t
            phase += freq / sampleRate
            phase -= kotlin.math.floor(phase)

            val raw = when (waveform) {
                Waveform.SINE -> sin(2.0 * PI * phase)
                Waveform.SQUARE -> if (phase < 0.5) 1.0 else -1.0
                Waveform.SAWTOOTH -> 2.0 * phase - 1.0
                Waveform.TRIANGLE -> 1.0 - 4.0 * kotlin.math.abs(phase - 0.5)
            }

            // Exponential ramp from `volume` to `0.001` over note length
            val expEnv = safeVol * (0.001 / safeVol).pow(t)
            val attackEnv = if (i < fadeSamples && fadeSamples > 0) i.toDouble() / fadeSamples else 1.0
            val sample = raw * expEnv * attackEnv * masterGain
            out[i] = (sample.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).roundToInt().toShort()
        }
        return out
    }

    private fun concat(vararg arrays: ShortArray): ShortArray {
        val total = arrays.sumOf { it.size }
        val result = ShortArray(total)
        var offset = 0
        for (arr in arrays) {
            arr.copyInto(result, offset)
            offset += arr.size
        }
        return result
    }
}
