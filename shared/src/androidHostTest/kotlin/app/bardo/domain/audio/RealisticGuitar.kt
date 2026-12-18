package app.bardo.domain.audio

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * A guitar closer to a real one than [GuitarSignal] (2026-12-18), for the string-by-string bench: each
 * string is a sum of partials that are a little sharper the higher they go (a real string is stiff:
 * the k-th partial at k·f0·√(1 + B·k²)), weaker where the pluck point cancels them, and dying faster
 * the higher they are. [phone] is the phone microphone: a steep high-pass (it barely hears the lowest
 * notes) and a bit of room noise ([noise]).
 */
class RealisticGuitar(private val rate: Int, seconds: Double, seed: Int, noise: Double) {
    val random = Random(seed)
    private val sound = DoubleArray((seconds * rate).toInt()) { noise * (random.nextDouble() * 2 - 1) * 1.7 }

    /**
     * Plucks a string at [hz], [atSeconds] in, with [amplitude]. [stiffness] is B above, [pluckPoint] the
     * fraction of the string from the bridge where it is plucked, [decaySeconds] how long the lowest
     * partial takes to fall to about a third.
     */
    fun pluck(
        hz: Double,
        atSeconds: Double,
        amplitude: Double,
        stiffness: Double,
        pluckPoint: Double,
        decaySeconds: Double,
        partials: Int = 24,
    ) {
        val start = (atSeconds * rate).toInt()
        for (k in 1..partials) {
            val partialHz = k * hz * sqrt(1 + stiffness * k * k)
            if (partialHz > rate / 2.2) break
            val level = amplitude * abs(sin(PI * k * pluckPoint)) / k * (0.6 + 0.8 * random.nextDouble())
            val decay = decaySeconds / (1 + 0.25 * k)
            val phase = random.nextDouble() * 2 * PI
            val step = 2 * PI * partialHz / rate
            val n = minOf(sound.size - start, (decay * 7 * rate).toInt())
            for (i in 0 until n) {
                val t = i.toDouble() / rate
                sound[start + i] += level * exp(-t / decay) * minOf(1.0, t / ATTACK_SECONDS) * sin(step * i + phase)
            }
        }
    }

    /** What the phone hears: [sections] Butterworth high-pass stages (12 dB per octave each) at [cutoffHz]. */
    fun phone(cutoffHz: Double, sections: Int): FloatArray {
        var x = sound.copyOf()
        repeat(sections) {
            val w = 2 * PI * cutoffHz / rate
            val alpha = sin(w) / (2 * sqrt(0.5))
            val c = cos(w)
            val a0 = 1 + alpha
            val b0 = (1 + c) / 2 / a0
            val b1 = -(1 + c) / a0
            val a1 = -2 * c / a0
            val a2 = (1 - alpha) / a0
            var x1 = 0.0
            var x2 = 0.0
            var y1 = 0.0
            var y2 = 0.0
            x = DoubleArray(x.size) { i ->
                val y = b0 * x[i] + b1 * x1 + b0 * x2 - a1 * y1 - a2 * y2
                x2 = x1
                x1 = x[i]
                y2 = y1
                y1 = y
                y
            }
        }
        return FloatArray(x.size) { x[it].coerceIn(-1.0, 1.0).toFloat() }
    }

    private companion object {
        const val ATTACK_SECONDS = 0.003
    }
}
