package app.bardo.domain.audio

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.log10
import kotlin.math.max

/** One frequency that stands out in a stretch of sound, and how loud it is (in dB, 0 = full scale). */
data class SpectralPeak(val frequencyHz: Double, val levelDb: Double)

/**
 * Finds the frequencies that stand out in a stretch of sound: every string of a chord gives a peak
 * at its note and more at its harmonics (2×, 3×…). Protected zone (CLAUDE.md, section 7).
 *
 * The sound is smoothed at the ends (Hann window) and padded with silence, so a peak's frequency can be
 * read between the FFT steps (a parabola through the three loudest points), well under a semitone.
 * Only peaks that stand out from the sound around them count ([PROMINENCE_DB]).
 */
object SpectrumPeaks {
    /** Frequencies outside this range are ignored: below, the phone barely hears; above, only harmonics. */
    const val LOWEST_HZ = 70.0
    const val HIGHEST_HZ = 1500.0

    /** Peaks quieter than the loudest by more than this are left out (noise). */
    const val RANGE_DB = 50.0

    /**
     * PROVISIONAL. A peak must stand this much above the sound around it ([AROUND_HZ] each side):
     * a string gives a narrow, tall peak; noise (a muted string, the room) only gives low bumps.
     */
    const val PROMINENCE_DB = 12.0
    const val AROUND_HZ = 25.0

    fun find(samples: FloatArray, sampleRate: Int, from: Int = 0, count: Int = samples.size - from): List<SpectralPeak> {
        var size = 1
        while (size < count * 2) size = size shl 1 // at least twice as long: the rest is silence
        val re = DoubleArray(size)
        val im = DoubleArray(size)
        for (i in 0 until count) {
            val hann = 0.5 - 0.5 * cos(2 * PI * i / (count - 1))
            re[i] = samples[from + i] * hann
        }
        Fft.transform(re, im)

        // Full scale sine (amplitude 1) gives 0 dB: the Hann window halves the amplitude.
        val scale = 4.0 / count
        val db = DoubleArray(size / 2) { k ->
            val magnitude = kotlin.math.sqrt(re[k] * re[k] + im[k] * im[k]) * scale
            20 * log10(max(magnitude, 1e-12))
        }
        val binHz = sampleRate.toDouble() / size
        val first = max(2, (LOWEST_HZ / binHz).toInt())
        val last = minOf(db.size - 3, (HIGHEST_HZ / binHz).toInt())
        if (first >= last) return emptyList()

        var loudest = Double.NEGATIVE_INFINITY
        for (k in first..last) if (db[k] > loudest) loudest = db[k]
        val peaks = ArrayList<SpectralPeak>()
        for (k in first..last) {
            val y = db[k]
            if (y < loudest - RANGE_DB) continue
            if (y <= db[k - 1] || y < db[k + 1] || y <= db[k - 2] || y < db[k + 2]) continue
            if (y - around(db, k, (AROUND_HZ / binHz).toInt()) < PROMINENCE_DB) continue
            val before = db[k - 1]
            val after = db[k + 1]
            val curve = before - 2 * y + after
            val offset = if (curve != 0.0) 0.5 * (before - after) / curve else 0.0
            peaks += SpectralPeak((k + offset) * binHz, y - 0.25 * (before - after) * offset)
        }
        return peaks
    }

    /** The typical level (median) around bin [k]: the sound a peak stands out from. */
    private fun around(db: DoubleArray, k: Int, width: Int): Double {
        val from = max(0, k - width)
        val to = minOf(db.size - 1, k + width)
        val values = DoubleArray(to - from + 1) { db[from + it] }
        values.sort()
        return values[values.size / 2]
    }
}
