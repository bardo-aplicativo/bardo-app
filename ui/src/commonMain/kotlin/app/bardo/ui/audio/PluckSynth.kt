package app.bardo.ui.audio

import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/** One sound of a reference track: a plucked string at [frequencyHz], or a metronome tick when it is null. */
data class PluckEvent(val atSeconds: Double, val frequencyHz: Double?, val gain: Float = 1f)

/**
 * The reference track's mixer. Guitar notes come from the recorded nylon guitar ([GuitarSamples]) once
 * it is read; until then, a plucked-string sound made by the app itself (Karplus-Strong: a burst of noise going round a short
 * delay line that softens a little each turn), so the reference track needs no recording, no file and
 * no new library (CLAUDE.md, section 7). Only to listen to: it never touches the detection.
 */
object PluckSynth {
    /** Enough for the guitar's range and light to hand to the browser. */
    const val SAMPLE_RATE = 22_050

    /** How long each plucked string rings. */
    private const val RING_SECONDS = 1.6

    private const val TICK_SECONDS = 0.04
    private const val TICK_HZ = 1_600.0

    /** All the [events] mixed into one track of [durationSeconds], from −1 to 1. */
    fun render(events: List<PluckEvent>, durationSeconds: Double): FloatArray {
        val total = (durationSeconds * SAMPLE_RATE).roundToInt().coerceAtLeast(1)
        val out = FloatArray(total)
        val random = Random(SEED)
        events.forEach { event ->
            val start = (event.atSeconds * SAMPLE_RATE).roundToInt()
            if (start !in 0 until total) return@forEach
            val hz = event.frequencyHz
            when {
                hz == null -> tick(out, start, event.gain)
                // The recorded guitar once it is read; the made-up one only until then.
                else -> GuitarSamples.noteFor(hz)?.let { (note, speed) -> sample(out, start, note, speed, event.gain) }
                    ?: pluck(out, start, hz, event.gain, random)
            }
        }
        // Keep the loudest part below 1, so strummed chords never clip.
        val peak = out.maxOfOrNull { kotlin.math.abs(it) } ?: 0f
        if (peak > MAX_LEVEL) {
            val scale = MAX_LEVEL / peak
            for (i in out.indices) out[i] *= scale
        }
        return out
    }

    private fun pluck(out: FloatArray, start: Int, hz: Double, gain: Float, random: Random) {
        val period = (SAMPLE_RATE / hz).roundToInt().coerceAtLeast(2)
        val line = FloatArray(period) { random.nextFloat() * 2f - 1f }
        val length = minOf(out.size - start, (RING_SECONDS * SAMPLE_RATE).toInt())
        var index = 0
        for (i in 0 until length) {
            val next = (index + 1) % period
            val sample = line[index]
            // The softening average, a little under 1/2 each so high notes fade faster, like a real string.
            line[index] = (sample + line[next]) * DAMPING
            // A short fade at the end, so the cut is never heard.
            val fade = if (i > length - FADE_SAMPLES) (length - i).toFloat() / FADE_SAMPLES else 1f
            out[start + i] += sample * gain * fade * PLUCK_LEVEL
            index = next
        }
    }

    /** A recorded note, played [speed] times faster (linear interpolation) to reach the pitch. */
    private fun sample(out: FloatArray, start: Int, note: FloatArray, speed: Double, gain: Float) {
        val length = minOf(out.size - start, ((note.size - 1) / speed).toInt())
        for (i in 0 until length) {
            val at = i * speed
            val k = at.toInt()
            val frac = (at - k).toFloat()
            out[start + i] += (note[k] * (1 - frac) + note[k + 1] * frac) * gain * SAMPLE_LEVEL
        }
    }

    private fun tick(out: FloatArray, start: Int, gain: Float) {
        val length = minOf(out.size - start, (TICK_SECONDS * SAMPLE_RATE).toInt())
        for (i in 0 until length) {
            val t = i.toDouble() / SAMPLE_RATE
            out[start + i] += (sin(2 * PI * TICK_HZ * t) * exp(-t * 90.0) * gain * TICK_LEVEL).toFloat()
        }
    }

    private const val SEED = 7
    private const val DAMPING = 0.4985f
    private const val FADE_SAMPLES = 400
    private const val PLUCK_LEVEL = 0.5f
    private const val SAMPLE_LEVEL = 0.45f
    private const val TICK_LEVEL = 0.6
    private const val MAX_LEVEL = 0.9f
}
