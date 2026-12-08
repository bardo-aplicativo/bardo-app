package app.bardo.domain.audio

import kotlin.math.sqrt

/**
 * The YIN pitch algorithm in plain Kotlin, for the systems where TarsosDSP (Java) does not run: the
 * browser and, later, the iPhone (CLAUDE.md, section 16). Android keeps TarsosDSP.
 *
 * It follows TarsosDSP's Yin step by step (difference, cumulative mean normalized difference,
 * absolute threshold, parabolic interpolation), with the same threshold, so both give the same
 * answers for the same window. Protected zone (CLAUDE.md, section 7).
 *
 * @param threshold TarsosDSP's default (0.20): the dip of the normalized difference must go below it.
 */
class YinPitch(private val threshold: Double = DEFAULT_THRESHOLD) {

    /** Analyzes one [window] of samples in -1..1, recorded at [sampleRate] Hz. */
    fun analyze(window: FloatArray, sampleRate: Float): PitchDiagnostics {
        val half = window.size / 2
        val yin = DoubleArray(half)

        // 1. Difference function.
        for (tau in 0 until half) {
            var sum = 0.0
            for (i in 0 until half) {
                val delta = (window[i] - window[i + tau]).toDouble()
                sum += delta * delta
            }
            yin[tau] = sum
        }

        // 2. Cumulative mean normalized difference.
        yin[0] = 1.0
        var runningSum = 0.0
        for (tau in 1 until half) {
            runningSum += yin[tau]
            yin[tau] = if (runningSum == 0.0) 1.0 else yin[tau] * tau / runningSum
        }

        // 3. Absolute threshold: the first dip below the threshold, followed to its bottom.
        var tau = 2
        var probability = 0.0
        while (tau < half) {
            if (yin[tau] < threshold) {
                while (tau + 1 < half && yin[tau + 1] < yin[tau]) tau++
                probability = 1.0 - yin[tau]
                break
            }
            tau++
        }
        val pitched = tau < half && yin[tau] < threshold && probability <= 1.0

        // 4. Parabolic interpolation around the dip, for a frequency between two samples.
        val frequency = if (pitched) (sampleRate / betterTau(yin, tau)).toFloat() else -1f

        var sumSquares = 0.0
        for (s in window) sumSquares += s.toDouble() * s
        return PitchDiagnostics(
            frequencyHz = frequency,
            probability = if (pitched) probability.toFloat() else 0f,
            isPitched = pitched,
            rms = sqrt(sumSquares / window.size).toFloat(),
            processingMs = 0.0,
        )
    }

    private fun betterTau(yin: DoubleArray, tau: Int): Double {
        val x0 = if (tau < 1) tau else tau - 1
        val x2 = if (tau + 1 < yin.size) tau + 1 else tau
        return when {
            x0 == tau -> if (yin[tau] <= yin[x2]) tau.toDouble() else x2.toDouble()
            x2 == tau -> if (yin[tau] <= yin[x0]) tau.toDouble() else x0.toDouble()
            else -> {
                val s0 = yin[x0]
                val s1 = yin[tau]
                val s2 = yin[x2]
                tau + (s2 - s0) / (2 * (2 * s1 - s2 - s0))
            }
        }
    }

    companion object {
        const val DEFAULT_THRESHOLD = 0.20
    }
}
