package app.bardo.ui.sound

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Process

/**
 * Android: every sound of the app goes through one output ([SoundMixer]), mixed as it plays. One
 * output instead of one per sound: Android gives each app a limited number of them, and a single
 * stream keeps the track and the chord in step.
 */
actual fun loadSoundClip(samples: FloatArray, sampleRate: Int): SoundClip =
    MixerClip(resample(samples, sampleRate, SoundMixer.SAMPLE_RATE))

actual fun unlockSound() = Unit

private class MixerClip(private val samples: FloatArray) : SoundClip {
    override fun play(volume: Float) = SoundMixer.play(samples, volume)
}

/** [samples] at [to] samples per second (straight lines between the samples; the files are already at [to]). */
internal fun resample(samples: FloatArray, from: Int, to: Int): FloatArray {
    if (from == to || samples.isEmpty()) return samples
    val ratio = from.toDouble() / to
    return FloatArray((samples.size / ratio).toInt()) { i ->
        val x = i * ratio
        val k = x.toInt().coerceAtMost(samples.size - 1)
        val next = (k + 1).coerceAtMost(samples.size - 1)
        (samples[k] + (samples[next] - samples[k]) * (x - k)).toFloat()
    }
}

/**
 * The app's single sound output: a thread that adds up the sounds playing now and writes them, in
 * short pieces (about 12 ms), to one streaming [AudioTrack]. It closes the output after a few
 * seconds of quiet and opens it again on the next sound. A phone without sound just stays quiet.
 */
private object SoundMixer {
    const val SAMPLE_RATE = 22_050

    /** One piece written at a time: how long a new sound can wait to start. */
    private const val CHUNK_FRAMES = 256

    /** Quiet this long, the output closes. */
    private const val IDLE_CLOSE_SECONDS = 4

    private class Voice(val samples: FloatArray, val volume: Float) {
        var at = 0
    }

    private val lock = Object()
    private val voices = mutableListOf<Voice>()
    private var thread: Thread? = null

    fun play(samples: FloatArray, volume: Float) {
        synchronized(lock) {
            voices += Voice(samples, volume)
            if (thread == null) thread = Thread(::run, "bardo-sound").apply { isDaemon = true; start() }
        }
    }

    private fun run() {
        Process.setThreadPriority(Process.THREAD_PRIORITY_URGENT_AUDIO)
        val track = openTrack()
        if (track == null) {
            synchronized(lock) { voices.clear(); thread = null }
            return
        }
        val chunk = FloatArray(CHUNK_FRAMES)
        var quietChunks = 0
        val closeAfter = IDLE_CLOSE_SECONDS * SAMPLE_RATE / CHUNK_FRAMES
        try {
            track.play()
            while (true) {
                synchronized(lock) {
                    if (voices.isEmpty() && quietChunks >= closeAfter) {
                        thread = null
                        return
                    }
                    chunk.fill(0f)
                    val each = voices.iterator()
                    while (each.hasNext()) {
                        val v = each.next()
                        val n = minOf(CHUNK_FRAMES, v.samples.size - v.at)
                        for (i in 0 until n) chunk[i] += v.samples[v.at + i] * v.volume
                        v.at += n
                        if (v.at >= v.samples.size) each.remove()
                    }
                    quietChunks = if (voices.isEmpty()) quietChunks + 1 else 0
                }
                for (i in chunk.indices) chunk[i] = chunk[i].coerceIn(-1f, 1f)
                if (track.write(chunk, 0, CHUNK_FRAMES, AudioTrack.WRITE_BLOCKING) < 0) break
            }
        } catch (e: Exception) {
            // the output was lost (another app took the audio); the next sound opens it again
        } finally {
            synchronized(lock) { if (thread === Thread.currentThread()) { voices.clear(); thread = null } }
            try { track.stop() } catch (e: IllegalStateException) { }
            track.release()
        }
    }

    private fun openTrack(): AudioTrack? = try {
        val format = AudioFormat.Builder()
            .setEncoding(AudioFormat.ENCODING_PCM_FLOAT)
            .setSampleRate(SAMPLE_RATE)
            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
            .build()
        val minBytes = AudioTrack.getMinBufferSize(SAMPLE_RATE, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_FLOAT)
        AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build(),
            )
            .setAudioFormat(format)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .setPerformanceMode(AudioTrack.PERFORMANCE_MODE_LOW_LATENCY)
            .setBufferSizeInBytes(maxOf(minBytes, CHUNK_FRAMES * 4 * 4))
            .build()
            .takeIf { it.state == AudioTrack.STATE_INITIALIZED }
    } catch (e: Exception) {
        null
    }
}
