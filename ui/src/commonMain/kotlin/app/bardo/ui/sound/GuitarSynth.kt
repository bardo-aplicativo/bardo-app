package app.bardo.ui.sound

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.random.Random

/**
 * A plucked guitar string made by the app (Karplus-Strong: a burst of noise that goes round a short
 * delay, losing its highs a little at every turn), for the reference sound of the lessons
 * (CLAUDE.md, section 11, revised in 2026-12-10).
 *
 * **Provisional:** the team will send recordings of a real guitar. Until then the app makes the
 * sound itself, so the lesson needs no sound file and no new library. Swap it only here.
 */
object GuitarSynth {
    const val SAMPLE_RATE = 44_100

    /** How long one strum sounds, fading at the end. */
    const val STRUM_SECONDS = 3.0

    /** Between one string and the next in a strum down, as a hand going over them. */
    const val STRUM_SPREAD_SECONDS = 0.018

    /** The loudest point of the sound, out of 1. */
    private const val PEAK = 0.8f

    /**
     * The strings at [frequenciesHz], lowest first, strummed down together; each string a little
     * after the one before ([STRUM_SPREAD_SECONDS]).
     */
    fun strum(frequenciesHz: List<Double>, seconds: Double = STRUM_SECONDS): FloatArray {
        val out = FloatArray((seconds * SAMPLE_RATE).toInt())
        frequenciesHz.forEachIndexed { i, hz ->
            // the lower strings a little louder, as a strum down that starts on them
            addPluck(out, hz, startSample = (i * STRUM_SPREAD_SECONDS * SAMPLE_RATE).toInt(), amplitude = 1.0 - 0.06 * i, seed = i + 1)
        }
        return finish(out)
    }

    /** One string at [frequencyHz], plucked. */
    fun pluck(frequencyHz: Double, seconds: Double = STRUM_SECONDS): FloatArray {
        val out = FloatArray((seconds * SAMPLE_RATE).toInt())
        addPluck(out, frequencyHz, startSample = 0, amplitude = 1.0, seed = 7)
        return finish(out)
    }

    private fun addPluck(out: FloatArray, frequencyHz: Double, startSample: Int, amplitude: Double, seed: Int) {
        // The loop delays by its length plus half a sample (the averaging); the all-pass makes up the fraction.
        val period = SAMPLE_RATE / frequencyHz - 0.5
        val length = floor(period).toInt().coerceAtLeast(2)
        val fraction = (period - length).coerceIn(0.05, 0.95)
        val allPass = (1 - fraction) / (1 + fraction)
        // Lower notes ring longer, as on a guitar: about 4 s for the 6th string, 2 s for the 1st.
        val ringSeconds = 4.0 * (82.0 / frequencyHz).let { min(1.0, max(0.5, it)) }
        val loss = 0.001.pow(1.0 / (ringSeconds * frequencyHz))

        val random = Random(seed)
        val line = DoubleArray(length) { random.nextDouble(-1.0, 1.0) }
        // A softer burst (less hiss), and the pick a fifth of the way along the string.
        for (pass in 0 until 2) for (k in 1 until length) line[k] = 0.5 * (line[k] + line[k - 1])
        val pick = max(1, length / 5)
        val picked = DoubleArray(length) { line[it] - line[(it + length - pick) % length] }
        val mean = picked.average()
        for (k in 0 until length) picked[k] -= mean

        var index = 0
        var previous = 0.0
        var apIn = 0.0
        var apOut = 0.0
        for (n in startSample until out.size) {
            val current = picked[index]
            val averaged = loss * 0.5 * (current + previous)
            previous = current
            val tuned = allPass * averaged + apIn - allPass * apOut
            apIn = averaged
            apOut = tuned
            picked[index] = tuned
            index = (index + 1) % length
            out[n] += (amplitude * current).toFloat()
        }
    }

    /** Scales to [PEAK], with a short fade in (no click) and a fade out at the end. */
    private fun finish(out: FloatArray): FloatArray {
        val loudest = out.maxOf { abs(it) }.takeIf { it > 0f } ?: return out
        val gain = PEAK / loudest
        val fadeIn = (0.002 * SAMPLE_RATE).toInt()
        val fadeOut = (0.4 * SAMPLE_RATE).toInt()
        for (n in out.indices) {
            var g = gain
            if (n < fadeIn) g *= n.toFloat() / fadeIn
            val toEnd = out.size - 1 - n
            if (toEnd < fadeOut) g *= (0.5 - 0.5 * cos(PI * toEnd / fadeOut)).toFloat()
            out[n] *= g
        }
        return out
    }
}
