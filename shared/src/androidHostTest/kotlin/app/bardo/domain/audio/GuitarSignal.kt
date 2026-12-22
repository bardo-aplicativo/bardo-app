package app.bardo.domain.audio

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Test-only sound of a guitar as a phone hears it, to try the detection without a real guitar:
 * plucked strings made with Karplus-Strong synthesis (a burst of noise that a delay line turns into
 * a ringing string), a phone microphone that hears little below ~100 Hz (CLAUDE.md, section 4) and
 * a little room noise. Every random number comes from [seed], so a test always hears the same sound.
 */
class GuitarSignal(
    val sampleRate: Int = 44_100,
    seconds: Double,
    seed: Int = 1,
    /** Room noise level (RMS, -1..1). */
    noiseRms: Double = 0.0005,
) {
    private val random = Random(seed)
    val samples = DoubleArray((seconds * sampleRate).roundToInt())

    init {
        for (i in samples.indices) samples[i] = noiseRms * gaussian()
    }

    /**
     * Adds one pluck of a string sounding at [frequencyHz], starting at [atSeconds], with peak
     * [amplitude]. [sustainSeconds] is how long the string takes to fade by 60 dB, like a nylon
     * string; [stopAtSeconds] damps it (a hand on the strings) before that.
     */
    fun pluck(
        frequencyHz: Double,
        atSeconds: Double,
        amplitude: Double = 0.3,
        sustainSeconds: Double = 2.5,
        brightness: Double = 0.5,
        stopAtSeconds: Double? = null,
    ): GuitarSignal {
        val period = sampleRate / frequencyHz
        val length = max(2, period.toInt())
        val fraction = period - length // the delay line is a little longer: tune with an all-pass
        val allPass = (1 - fraction) / (1 + fraction)
        val line = DoubleArray(length)
        // The pick: noise, smoothed more for a soft (darker) pluck.
        var smooth = 0.0
        for (i in line.indices) {
            smooth += brightness * (random.nextDouble(-1.0, 1.0) - smooth)
            line[i] = smooth
        }
        val peak = line.maxOf { abs(it) }.takeIf { it > 0 } ?: 1.0
        for (i in line.indices) line[i] *= amplitude / peak

        // Loss per trip around the line so the string fades by 60 dB in sustainSeconds.
        val trips = sustainSeconds * frequencyHz
        val loss = 10.0.pow(-3.0 / trips)
        val start = (atSeconds * sampleRate).roundToInt()
        val end = stopAtSeconds?.let { (it * sampleRate).roundToInt() } ?: samples.size
        var index = 0
        var previous = 0.0
        var allPassState = 0.0
        var damp = 1.0
        for (n in start until minOf(samples.size, start + 12 * sampleRate)) {
            if (n >= end) damp *= 0.995 // fingers on the string: fast fade, no click
            val current = line[index]
            val next = line[(index + 1) % length]
            val averaged = loss * 0.5 * (current + next)
            // First-order all-pass for the fractional part of the period.
            val tuned = allPass * averaged + previous - allPass * allPassState
            previous = averaged
            allPassState = tuned
            line[index] = tuned
            samples[n] += current * damp
            index = (index + 1) % length
            if (damp < 1e-4) break
        }
        return this
    }

    /** A dead thud: the string is pressed so badly that it barely rings (a muted string). */
    fun thud(atSeconds: Double, amplitude: Double = 0.2): GuitarSignal {
        val start = (atSeconds * sampleRate).roundToInt()
        val length = (0.04 * sampleRate).roundToInt()
        for (i in 0 until length) {
            val n = start + i
            if (n >= samples.size) break
            samples[n] += amplitude * random.nextDouble(-1.0, 1.0) * (1 - i.toDouble() / length)
        }
        return this
    }

    /**
     * What the phone microphone hands to the app: little below ~100 Hz (two-pole high-pass), as
     * floats in -1..1.
     */
    fun asPhoneHearsIt(cutoffHz: Double = 100.0): FloatArray {
        val w = 2 * PI * cutoffHz / sampleRate
        val alpha = sin(w) / (2 * sqrt(0.5))
        val cosW = cos(w)
        val a0 = 1 + alpha
        val b0 = (1 + cosW) / 2 / a0
        val b1 = -(1 + cosW) / a0
        val b2 = (1 + cosW) / 2 / a0
        val a1 = -2 * cosW / a0
        val a2 = (1 - alpha) / a0
        var x1 = 0.0; var x2 = 0.0; var y1 = 0.0; var y2 = 0.0
        return FloatArray(samples.size) { i ->
            val x = samples[i]
            val y = b0 * x + b1 * x1 + b2 * x2 - a1 * y1 - a2 * y2
            x2 = x1; x1 = x; y2 = y1; y1 = y
            y.coerceIn(-1.0, 1.0).toFloat()
        }
    }

    private fun gaussian(): Double {
        var sum = 0.0
        repeat(6) { sum += random.nextDouble(-1.0, 1.0) }
        return sum / sqrt(2.0)
    }

    companion object {
        /** Feeds [audio] to the same analysis the browser and the iPhone use and returns its readings. */
        fun readings(audio: FloatArray, sampleRate: Int = 44_100): List<PitchReading> {
            val analyzer = SlidingPitchAnalyzer(sampleRate.toFloat())
            val hop = PitchDefaults.HOP_SIZE
            val readings = ArrayList<PitchReading>()
            var i = 0
            while (i + hop <= audio.size) {
                readings += analyzer.add(audio.copyOfRange(i, i + hop))
                i += hop
            }
            return readings
        }

        /**
         * Gives [listener] what the microphone gives it: each hop of new samples
         * ([PitchDetector.Listener.onSamples]) and then the reading made with it. [listener] is asked
         * again before every hop, so a test can move on to a new listener after a result.
         */
        fun feed(audio: FloatArray, sampleRate: Int = 44_100, listener: () -> PitchDetector.Listener?) {
            val analyzer = SlidingPitchAnalyzer(sampleRate.toFloat())
            val hop = PitchDefaults.HOP_SIZE
            var i = 0
            while (i + hop <= audio.size) {
                val samples = audio.copyOfRange(i, i + hop)
                listener()?.onSamples(samples, hop, sampleRate)
                for (reading in analyzer.add(samples)) listener()?.onReading(reading)
                i += hop
            }
        }

        /** The time in seconds at which reading [index] (from [readings]) is delivered. */
        fun secondsOf(index: Int, sampleRate: Int = 44_100): Double =
            (index + 1).toDouble() * PitchDefaults.HOP_SIZE / sampleRate
    }
}
