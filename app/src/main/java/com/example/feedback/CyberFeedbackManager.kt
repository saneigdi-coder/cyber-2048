package com.example.feedback

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.sin

interface FeedbackController {
    fun onMove(soundEnabled: Boolean)
    fun onMerge(mergedValue: Int, soundEnabled: Boolean, vibrationEnabled: Boolean)
    fun onWin2048(soundEnabled: Boolean, vibrationEnabled: Boolean)
    fun onGameOver(soundEnabled: Boolean, vibrationEnabled: Boolean)
    fun onButtonClick(soundEnabled: Boolean, vibrationEnabled: Boolean)
    fun release()
}

class CyberFeedbackManager(context: Context) : FeedbackController {

    private val appContext = context.applicationContext
    private val audioExecutor = Executors.newSingleThreadExecutor { r ->
        Thread(r, "CyberAudioThread").apply { isDaemon = true }
    }

    private val vibrator: Vibrator? = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            manager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }.getOrNull()

    private val sampleRate = 22050

    // Pre-synthesized crisp PCM buffers
    private val moveBuffer: ShortArray by lazy { synthesizeMoveSweep() }
    private val clickBuffer: ShortArray by lazy { synthesizeClick() }
    private val winBuffer: ShortArray by lazy { synthesizeWinArpeggio() }
    private val gameOverBuffer: ShortArray by lazy { synthesizeGameOver() }
    private val mergeBuffers: Map<Int, ShortArray> by lazy {
        listOf(4, 8, 16, 32, 64, 128, 256, 512, 1024, 2048, 4096).associateWith { value ->
            synthesizeMergeChime(value)
        }
    }

    @Volatile
    private var released = false

    override fun onMove(soundEnabled: Boolean) {
        if (soundEnabled) playPcm(moveBuffer)
    }

    override fun onMerge(mergedValue: Int, soundEnabled: Boolean, vibrationEnabled: Boolean) {
        if (soundEnabled) {
            val key = mergeBuffers.keys.filter { it <= mergedValue }.maxOrNull() ?: 4
            playPcm(mergeBuffers[key] ?: mergeBuffers.getValue(4))
        }
        if (vibrationEnabled) {
            when {
                mergedValue >= 512 -> vibratePattern(longArrayOf(0, 18, 24, 24), intArrayOf(0, 180, 0, 235))
                mergedValue >= 128 -> vibrateOneShot(22L, 195)
                else -> vibrateOneShot(13L, 130)
            }
        }
    }

    override fun onWin2048(soundEnabled: Boolean, vibrationEnabled: Boolean) {
        if (soundEnabled) playPcm(winBuffer)
        if (vibrationEnabled) {
            vibratePattern(
                longArrayOf(0, 24, 45, 28, 45, 42),
                intArrayOf(0, 180, 0, 210, 0, 255),
            )
        }
    }

    override fun onGameOver(soundEnabled: Boolean, vibrationEnabled: Boolean) {
        if (soundEnabled) playPcm(gameOverBuffer)
        if (vibrationEnabled) vibrateOneShot(32L, 160)
    }

    override fun onButtonClick(soundEnabled: Boolean, vibrationEnabled: Boolean) {
        if (soundEnabled) playPcm(clickBuffer)
        if (vibrationEnabled) vibrateOneShot(9L, 95)
    }

    override fun release() {
        released = true
        audioExecutor.shutdownNow()
    }

    private fun playPcm(samples: ShortArray) {
        if (released || samples.isEmpty()) return
        runCatching {
            audioExecutor.execute {
                if (released) return@execute
                runCatching {
                    val byteCount = samples.size * 2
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
                        .setBufferSizeInBytes(byteCount)
                        .setTransferMode(AudioTrack.MODE_STATIC)
                        .build()

                    track.write(samples, 0, samples.size)
                    track.play()
                    val durationMs = (samples.size * 1000L) / sampleRate + 40L
                    Thread.sleep(durationMs)
                    track.stop()
                    track.release()
                }
            }
        }
    }

    private fun vibrateOneShot(durationMs: Long, amplitude: Int) {
        val vib = vibrator ?: return
        runCatching {
            if (!vib.hasVibrator()) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val safeAmp = if (vib.hasAmplitudeControl()) amplitude.coerceIn(1, 255) else VibrationEffect.DEFAULT_AMPLITUDE
                vib.vibrate(VibrationEffect.createOneShot(durationMs, safeAmp))
            } else {
                @Suppress("DEPRECATION")
                vib.vibrate(durationMs)
            }
        }
    }

    private fun vibratePattern(timings: LongArray, amplitudes: IntArray) {
        val vib = vibrator ?: return
        runCatching {
            if (!vib.hasVibrator()) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                if (vib.hasAmplitudeControl()) {
                    vib.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
                } else {
                    vib.vibrate(VibrationEffect.createWaveform(timings, -1))
                }
            } else {
                @Suppress("DEPRECATION")
                vib.vibrate(timings, -1)
            }
        }
    }

    private fun synthesizeMoveSweep(): ShortArray {
        val durationSec = 0.048
        val count = (sampleRate * durationSec).toInt()
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / count
            val freq = 210.0 + 140.0 * t
            phase += 2.0 * PI * freq / sampleRate
            val env = sin(PI * t) * exp(-4.5 * t)
            val sample = sin(phase) * env * 0.14
            out[i] = (sample * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    private fun synthesizeClick(): ShortArray {
        val durationSec = 0.022
        val count = (sampleRate * durationSec).toInt()
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / count
            val env = exp(-9.0 * t)
            val sample = (sin(2.0 * PI * 980.0 * i / sampleRate) * 0.65 +
                sin(2.0 * PI * 1470.0 * i / sampleRate) * 0.35) * env * 0.16
            out[i] = (sample * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    private fun synthesizeMergeChime(value: Int): ShortArray {
        val tier = (ln(value.coerceAtLeast(4).toDouble()) / ln(2.0)).toInt() - 2 // 0 for 4, 1 for 8, ...
        val isHigh = value >= 128
        val durationSec = if (isHigh) 0.17 else 0.105
        val count = (sampleRate * durationSec).toInt()
        val out = ShortArray(count)

        val pentatonic = doubleArrayOf(392.0, 440.0, 493.88, 587.33, 659.25, 783.99, 880.0, 987.77, 1174.66, 1318.5)
        val baseFreq = pentatonic[tier.coerceIn(0, pentatonic.lastIndex)]
        val fifthFreq = baseFreq * 1.498
        val subFreq = baseFreq * 0.5

        for (i in 0 until count) {
            val t = i.toDouble() / count
            val attack = (i / (sampleRate * 0.005)).coerceAtMost(1.0)
            val decay = exp(if (isHigh) -4.2 * t else -6.2 * t)
            val env = attack * decay

            val timeSec = i.toDouble() / sampleRate
            var wave = sin(2.0 * PI * baseFreq * timeSec) * 0.62 +
                sin(2.0 * PI * fifthFreq * timeSec) * 0.24
            if (isHigh) {
                wave += sin(2.0 * PI * subFreq * timeSec) * 0.28 * exp(-3.0 * t)
            }
            val gain = if (isHigh) 0.24 else 0.20
            val sample = wave * env * gain
            out[i] = (sample * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    private fun synthesizeWinArpeggio(): ShortArray {
        val notes = doubleArrayOf(523.25, 659.25, 783.99, 1046.50)
        val noteDur = 0.095
        val tailDur = 0.22
        val totalCount = (sampleRate * (notes.size * noteDur + tailDur)).toInt()
        val out = DoubleArray(totalCount)

        notes.forEachIndexed { idx, freq ->
            val startIdx = (idx * noteDur * sampleRate).toInt()
            val len = ((noteDur + tailDur) * sampleRate).toInt()
            for (j in 0 until len) {
                val pos = startIdx + j
                if (pos >= totalCount) break
                val t = j.toDouble() / len
                val attack = (j / (sampleRate * 0.006)).coerceAtMost(1.0)
                val env = attack * exp(-4.8 * t)
                val timeSec = j.toDouble() / sampleRate
                val sample = (sin(2.0 * PI * freq * timeSec) * 0.65 +
                    sin(2.0 * PI * freq * 1.5 * timeSec) * 0.25) * env * 0.22
                out[pos] += sample
            }
        }

        return ShortArray(totalCount) { idx ->
            (out[idx].coerceIn(-0.95, 0.95) * Short.MAX_VALUE).toInt().toShort()
        }
    }

    private fun synthesizeGameOver(): ShortArray {
        val notes = doubleArrayOf(349.23, 293.66, 220.0)
        val noteDur = 0.10
        val tailDur = 0.14
        val totalCount = (sampleRate * (notes.size * noteDur + tailDur)).toInt()
        val out = DoubleArray(totalCount)

        notes.forEachIndexed { idx, freq ->
            val startIdx = (idx * noteDur * sampleRate).toInt()
            val len = ((noteDur + tailDur) * sampleRate).toInt()
            for (j in 0 until len) {
                val pos = startIdx + j
                if (pos >= totalCount) break
                val t = j.toDouble() / len
                val attack = (j / (sampleRate * 0.006)).coerceAtMost(1.0)
                val env = attack * exp(-5.0 * t)
                val timeSec = j.toDouble() / sampleRate
                out[pos] += sin(2.0 * PI * freq * timeSec) * env * 0.18
            }
        }

        return ShortArray(totalCount) { idx ->
            (out[idx].coerceIn(-0.95, 0.95) * Short.MAX_VALUE).toInt().toShort()
        }
    }
}
