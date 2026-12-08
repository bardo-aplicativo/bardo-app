package app.bardo.domain.audio

import kotlin.math.log10

/**
 * Turns the microphone's stream of samples into [PitchReading]s, the same way TarsosPitchDetector does
 * on Android: a window of [bufferSize] samples that slides by [hopSize] new samples, analyzed with
 * YIN and filtered by confidence and silence. Used where TarsosDSP does not run (browser, iPhone).
 * Protected zone (CLAUDE.md, section 7).
 */
class SlidingPitchAnalyzer(
    private val sampleRate: Float,
    private val bufferSize: Int = PitchDefaults.BUFFER_SIZE,
    private val hopSize: Int = PitchDefaults.HOP_SIZE,
    private val minProbability: Float = PitchDefaults.MIN_PROBABILITY,
    private val silenceRms: Float = PitchDefaults.SILENCE_RMS,
    private val yin: YinPitch = YinPitch(),
) {
    init {
        require(hopSize in 1..bufferSize) { "hopSize must be between 1 and bufferSize" }
    }

    private val window = FloatArray(bufferSize)
    private val pending = FloatArray(hopSize)
    private var pendingCount = 0

    /**
     * Adds new samples (in -1..1) and returns one reading for every [hopSize] samples completed,
     * oldest first. Usually the microphone hands exactly [hopSize] samples, giving one reading.
     */
    fun add(samples: FloatArray, count: Int = samples.size): List<PitchReading> {
        val readings = ArrayList<PitchReading>(1)
        for (i in 0 until count) {
            pending[pendingCount++] = samples[i]
            if (pendingCount == hopSize) {
                window.copyInto(window, 0, hopSize, bufferSize)
                pending.copyInto(window, bufferSize - hopSize)
                pendingCount = 0
                readings += toReading(yin.analyze(window, sampleRate), minProbability, silenceRms)
            }
        }
        return readings
    }

    /** Forgets the old samples (the microphone was closed and opened again). */
    fun reset() {
        window.fill(0f)
        pendingCount = 0
    }

    companion object {
        /** The same filter as TarsosPitchDetector.toReading on Android. */
        fun toReading(d: PitchDiagnostics, minProbability: Float, silenceRms: Float): PitchReading {
            val hasNote = d.isPitched && d.frequencyHz > 0f &&
                d.probability >= minProbability && d.rms >= silenceRms
            return PitchReading(
                frequencyHz = if (hasNote) d.frequencyHz.toDouble() else null,
                levelDb = if (d.rms > 0f) 20.0 * log10(d.rms.toDouble()) else PitchDefaults.SILENCE_DB,
            )
        }
    }
}
