package com.tourisain.tiaoy.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.os.Handler
import android.os.Looper
import android.os.Process
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * A sample-accurate metronome. Clicks are synthesised at the audio sample level
 * so tempo changes never accumulate scheduling drift.
 */
class MetronomeEngine(context: Context) {

    @Volatile private var running = false
    @Volatile private var bpm = 120
    @Volatile private var beatsPerBar = 4

    private val handler = Handler(Looper.getMainLooper())
    private val audioManager =
        context.applicationContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val audioAttributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_MEDIA)
        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
        .build()
    private val focusListener = AudioManager.OnAudioFocusChangeListener { }
    private var focusRequest: AudioFocusRequest? = null

    private var thread: Thread? = null

    @Volatile
    private var track: AudioTrack? = null

    val isRunning: Boolean get() = running

    fun start(
        initialBpm: Int,
        initialBeatsPerBar: Int,
        onBeat: (Int) -> Unit,
        onError: (String) -> Unit = {}
    ) {
        if (running) return
        bpm = initialBpm.coerceIn(20, 320)
        beatsPerBar = initialBeatsPerBar.coerceIn(1, 12)
        requestAudioFocus()
        running = true
        thread = Thread({ audioLoop(onBeat, onError) }, "TiaoyMetronome").apply {
            priority = Thread.MAX_PRIORITY
            start()
        }
    }

    fun updateTempo(value: Int) {
        bpm = value.coerceIn(20, 320)
    }

    fun updateBeatsPerBar(value: Int) {
        beatsPerBar = value.coerceIn(1, 12)
    }

    fun stop() {
        if (!running && thread == null) return
        running = false
        try {
            track?.pause()
            track?.flush()
            track?.stop()
        } catch (_: Exception) {
        }
        thread?.join(600)
        thread = null
        abandonAudioFocus()
    }

    private fun requestAudioFocus() {
        try {
            val request = focusRequest ?: AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                .setAudioAttributes(audioAttributes)
                .setOnAudioFocusChangeListener(focusListener)
                .build()
                .also { focusRequest = it }
            audioManager.requestAudioFocus(request)
        } catch (_: Exception) {
        }
    }

    private fun abandonAudioFocus() {
        try {
            focusRequest?.let { audioManager.abandonAudioFocusRequest(it) }
        } catch (_: Exception) {
        }
        focusRequest = null
    }

    private fun audioLoop(onBeat: (Int) -> Unit, onError: (String) -> Unit) {
        Process.setThreadPriority(Process.THREAD_PRIORITY_AUDIO)

        val nativeRate = AudioTrack.getNativeOutputSampleRate(AudioManager.STREAM_MUSIC)
        val rates = linkedSetOf<Int>().apply {
            if (nativeRate > 0) add(nativeRate)
            add(48000)
            add(44100)
        }

        var audioTrack: AudioTrack? = null
        var sampleRate = 48000
        for (rate in rates) {
            if (rate < 8000 || rate > 192000) continue
            val minBuffer = AudioTrack.getMinBufferSize(
                rate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            if (minBuffer <= 0) continue
            val bufferSize = max(minBuffer, rate / 20 * 2)
            val created = try {
                AudioTrack.Builder()
                    .setAudioAttributes(audioAttributes)
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(rate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(bufferSize)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            } catch (_: Exception) {
                null
            }
            if (created != null && created.state == AudioTrack.STATE_INITIALIZED) {
                audioTrack = created
                sampleRate = rate
                break
            }
            try {
                created?.release()
            } catch (_: Exception) {
            }
        }

        if (audioTrack == null) {
            running = false
            abandonAudioFocus()
            handler.post { onError("Audio output unavailable") }
            return
        }

        track = audioTrack
        try {
            audioTrack.setVolume(1f)
            audioTrack.play()
        } catch (_: Exception) {
            running = false
            audioTrack.release()
            track = null
            abandonAudioFocus()
            handler.post { onError("Audio output unavailable") }
            return
        }

        val accent = makeClick(sampleRate, 1760.0, 1.0)
        val normal = makeClick(sampleRate, 1174.0, 0.70)
        val block = ShortArray(512)

        var framePosition = 0L
        var beatIndex = 0
        var interval = 60.0 * sampleRate / bpm
        var nextBeatAt = 0.0
        var lastBeatAt = 0.0
        var click: ShortArray? = null
        var clickPosition = 0

        try {
            while (running) {
                val targetInterval = 60.0 * sampleRate / bpm
                if (abs(targetInterval - interval) > 0.01) {
                    interval = targetInterval
                    nextBeatAt = lastBeatAt + interval
                    if (nextBeatAt < framePosition) nextBeatAt = framePosition.toDouble()
                }

                for (i in block.indices) {
                    if (framePosition >= nextBeatAt) {
                        lastBeatAt = framePosition.toDouble()
                        nextBeatAt += interval
                        click = if (beatIndex % beatsPerBar == 0) accent else normal
                        clickPosition = 0
                        val currentBeat = beatIndex
                        beatIndex++
                        handler.post { if (running) onBeat(currentBeat) }
                    }

                    var value = 0f
                    val currentClick = click
                    if (currentClick != null && clickPosition < currentClick.size) {
                        value = currentClick[clickPosition] / 32768f
                        clickPosition++
                    }
                    block[i] = (value * 32767f)
                        .toInt()
                        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                        .toShort()
                    framePosition++
                }

                val written = audioTrack.write(
                    block,
                    0,
                    block.size,
                    AudioTrack.WRITE_BLOCKING
                )
                if (written < 0) {
                    if (running) {
                        running = false
                        abandonAudioFocus()
                        handler.post { onError("Audio output interrupted") }
                    }
                    break
                }
            }
        } finally {
            try {
                audioTrack.stop()
            } catch (_: Exception) {
            }
            audioTrack.release()
            if (track === audioTrack) track = null
        }
    }

    private fun makeClick(sampleRate: Int, frequency: Double, amplitude: Double): ShortArray {
        val count = (sampleRate * 0.085).toInt()
        val result = ShortArray(count)
        var noiseState = 0x1234567
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val attack = min(1.0, t / 0.0012)
            val envelope = attack * exp(-t * 42.0)
            val body = sin(2.0 * PI * frequency * t) * 0.80 +
                sin(2.0 * PI * frequency * 0.5 * t) * 0.16
            noiseState = noiseState * 1103515245 + 12345
            val noise = ((noiseState ushr 16) and 0x7fff) / 32768.0 - 0.5
            val transient = noise * exp(-t * 210.0) * 0.34
            result[i] = ((body + transient) * envelope * amplitude * 32767.0)
                .toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
        }
        return result
    }
}