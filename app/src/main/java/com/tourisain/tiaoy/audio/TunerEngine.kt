package com.tourisain.tiaoy.audio

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Handler
import android.os.Looper
import android.os.Process
import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Monophonic pitch capture for acoustic instruments.
 *
 * Audio is captured at 44.1 kHz, averaged to 22.05 kHz, and analysed with a
 * YIN-style cumulative mean normalised difference function. Results are
 * smoothed with a short median filter before reaching the UI.
 */
class TunerEngine {

    data class Reading(
        val frequency: Double,
        val level: Float
    )

    private val handler = Handler(Looper.getMainLooper())
    private val recentFrequencies = ArrayDeque<Double>()

    @Volatile
    private var running = false

    @Volatile
    private var record: AudioRecord? = null

    private var thread: Thread? = null
    private var silentFrames = 0

    val isRunning: Boolean get() = running

    @SuppressLint("MissingPermission")
    fun start(onReading: (Reading?) -> Unit, onError: (String) -> Unit = {}) {
        if (running) return
        running = true
        silentFrames = 0
        recentFrequencies.clear()
        thread = Thread({ captureLoop(onReading, onError) }, "TiaoyPitch").apply {
            priority = Thread.MAX_PRIORITY
            start()
        }
    }

    fun stop() {
        if (!running && thread == null) return
        running = false
        try {
            record?.stop()
        } catch (_: Exception) {
        }
        thread?.join(500)
        thread = null
        // The capture thread owns the AudioRecord and releases it on exit.
    }

    @SuppressLint("MissingPermission")
    private fun captureLoop(onReading: (Reading?) -> Unit, onError: (String) -> Unit) {
        Process.setThreadPriority(Process.THREAD_PRIORITY_AUDIO)

        fun fail(message: String) {
            if (running) {
                running = false
                handler.post { onError(message) }
            }
            post(null, onReading)
        }

        val requestedRate = 44100
        val minBytes = AudioRecord.getMinBufferSize(
            requestedRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )
        if (minBytes <= 0) {
            fail("MICROPHONE UNAVAILABLE")
            return
        }

        val bufferBytes = maxOf(minBytes * 2, 16384)
        // MIC is the most reliable source across phones. UNPROCESSED is often
        // extremely quiet or unavailable, which makes a tuner appear deaf.
        var audioRecord = openRecord(requestedRate, MediaRecorder.AudioSource.MIC, bufferBytes)
        if (audioRecord == null) {
            audioRecord = openRecord(
                requestedRate,
                MediaRecorder.AudioSource.VOICE_RECOGNITION,
                bufferBytes
            )
        }
        if (audioRecord == null) {
            fail("MICROPHONE UNAVAILABLE")
            return
        }

        val sampleRate = audioRecord.sampleRate.takeIf { it > 0 } ?: requestedRate

        record = audioRecord
        try {
            audioRecord.startRecording()
        } catch (_: Exception) {
            audioRecord.release()
            record = null
            fail("MICROPHONE UNAVAILABLE")
            return
        }

        val chunk = ShortArray(4096)
        var filled = 0
        try {
            while (running) {
                val read = try {
                    audioRecord.read(chunk, filled, chunk.size - filled, AudioRecord.READ_BLOCKING)
                } catch (_: Exception) {
                    -1
                }
                if (read < 0) {
                    if (running) {
                        running = false
                        handler.post { onError("MICROPHONE LOST") }
                    }
                    break
                }
                if (read == 0) continue
                filled += read
                if (filled == chunk.size) {
                    val result = analyse(chunk, sampleRate)
                    publish(result, onReading)
                    filled = 0
                }
            }
        } finally {
            try {
                audioRecord.stop()
            } catch (_: Exception) {
            }
            audioRecord.release()
            if (record === audioRecord) record = null
        }
    }

    @SuppressLint("MissingPermission")
    private fun openRecord(sampleRate: Int, source: Int, bufferBytes: Int): AudioRecord? {
        return try {
            val created = AudioRecord.Builder()
                .setAudioSource(source)
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_IN_MONO)
                        .build()
                )
                .setBufferSizeInBytes(bufferBytes)
                .build()
            if (created.state == AudioRecord.STATE_INITIALIZED) {
                created
            } else {
                created.release()
                null
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun publish(result: Detection?, onReading: (Reading?) -> Unit) {
        if (result == null) {
            silentFrames++
            if (silentFrames >= 2) {
                recentFrequencies.clear()
                post(null, onReading)
            }
            return
        }
        silentFrames = 0

        // A large jump means a new string; do not drag the old median across it.
        val last = recentFrequencies.lastOrNull()
        if (last != null && abs(1200.0 * ln(result.frequency / last) / ln(2.0)) > 90.0) {
            recentFrequencies.clear()
        }
        recentFrequencies.addLast(result.frequency)
        while (recentFrequencies.size > 3) recentFrequencies.removeFirst()

        val sorted = recentFrequencies.sorted()
        val median = sorted[sorted.size / 2]
        post(Reading(median, result.level), onReading)
    }

    private fun post(reading: Reading?, onReading: (Reading?) -> Unit) {
        handler.post { onReading(reading) }
    }

    private data class Detection(
        val frequency: Double,
        val level: Float
    )

    private fun analyse(samples: ShortArray, sampleRate: Int): Detection? {
        val count = samples.size / 2
        val x = FloatArray(count)
        var mean = 0.0
        for (i in 0 until count) {
            val value = (samples[i * 2].toInt() + samples[i * 2 + 1].toInt()) / 65536.0
            x[i] = value.toFloat()
            mean += value
        }
        mean /= count

        var energy = 0.0
        for (i in 0 until count) {
            val centered = x[i] - mean.toFloat()
            x[i] = centered
            energy += centered * centered
        }
        val rms = sqrt(energy / count)
        if (rms < 0.0009) return null

        // Bring very quiet microphones up to a consistent analysis level. Pitch
        // is amplitude independent; this only prevents the detector from
        // treating a quiet instrument as silence.
        val gain = (0.18 / rms).coerceIn(1.0, 20.0)
        if (gain > 1.0) {
            for (i in 0 until count) x[i] = (x[i] * gain).toFloat()
        }

        val effectiveRate = sampleRate / 2.0
        val minLag = maxOf(16, (effectiveRate / 1400.0).roundToInt())
        val maxLag = min((effectiveRate / 32.0).roundToInt(), count * 3 / 4)
        val window = count - maxLag
        if (window < 800 || maxLag <= minLag) return null

        val difference = FloatArray(maxLag + 2)
        for (tau in 1..maxLag) {
            var sum = 0.0
            var index = 0
            while (index < window) {
                val delta = x[index] - x[index + tau]
                sum += delta * delta
                index++
            }
            difference[tau] = sum.toFloat()
        }

        val cmnd = FloatArray(maxLag + 2)
        cmnd[0] = 1f
        var runningSum = 0.0
        for (tau in 1..maxLag) {
            runningSum += difference[tau]
            cmnd[tau] = if (runningSum <= 1e-12) {
                1f
            } else {
                (difference[tau] * tau / runningSum).toFloat()
            }
        }

        var tau = -1
        var probe = minLag
        while (probe <= maxLag) {
            if (cmnd[probe] < 0.16f) {
                while (probe + 1 <= maxLag && cmnd[probe + 1] < cmnd[probe]) probe++
                tau = probe
                break
            }
            probe++
        }
        if (tau < 0) {
            var best = minLag
            for (t in minLag..maxLag) if (cmnd[t] < cmnd[best]) best = t
            if (cmnd[best] < 0.30f) tau = best
        }
        if (tau <= 0 || tau >= maxLag) return null

        val y0 = cmnd[tau - 1]
        val y1 = cmnd[tau]
        val y2 = cmnd[tau + 1]
        val denominator = 2f * (2f * y1 - y0 - y2)
        val shift = if (abs(denominator) < 1e-6f) 0f else (y2 - y0) / denominator
        val refined = tau + shift.coerceIn(-0.5f, 0.5f)
        val frequency = effectiveRate / refined
        if (frequency < 32.0 || frequency > 1400.0) return null

        val level = (rms * 9.0).toFloat().coerceIn(0f, 1f)
        return Detection(frequency, level)
    }
}
