package app.bardo.domain.audio

import app.bardo.domain.GuitarString
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TarsosPitchDetectorTest {

    private fun diagnostics(
        hz: Float = 110f,
        probability: Float = 0.95f,
        isPitched: Boolean = true,
        rms: Float = 0.1f,
    ) = PitchDiagnostics(hz, probability, isPitched, rms, processingMs = 1.0)

    private fun toReading(d: PitchDiagnostics) = TarsosPitchDetector.toReading(
        d,
        TarsosPitchDetector.DEFAULT_MIN_PROBABILITY,
        TarsosPitchDetector.DEFAULT_SILENCE_RMS,
    )

    // --- Filter from the raw TarsosDSP result to the PitchReading the app uses ---

    @Test
    fun `clear note keeps its frequency`() {
        assertEquals(110.0, toReading(diagnostics()).frequencyHz!!, 0.001)
    }

    @Test
    fun `low confidence counts as no note`() {
        assertNull(toReading(diagnostics(probability = 0.5f)).frequencyHz)
    }

    @Test
    fun `silence counts as no note`() {
        assertNull(toReading(diagnostics(rms = 0.001f)).frequencyHz)
    }

    @Test
    fun `TarsosDSP -1 counts as no note`() {
        assertNull(toReading(diagnostics(hz = -1f, isPitched = false)).frequencyHz)
    }

    @Test
    fun `level is reported in decibels`() {
        assertEquals(-20.0, toReading(diagnostics(rms = 0.1f)).levelDb, 0.01)
        assertEquals(TarsosPitchDetector.SILENCE_DB, toReading(diagnostics(rms = 0f)).levelDb, 0.0)
    }

    // --- The real TarsosDSP algorithm, fed with a synthetic sound instead of the microphone ---

    /** 2048 samples (the detector's window) of a pure tone at [hz]. */
    private fun sine(hz: Double, sampleRate: Int = 44_100, size: Int = 2048) =
        FloatArray(size) { i -> (0.5 * sin(2 * PI * hz * i / sampleRate)).toFloat() }

    @Test
    fun `YIN detects every open string from a synthetic tone`() {
        val detector = TarsosPitchDetector.run { PitchAlgorithm.YIN.toTarsos() }.getDetector(44_100f, 2048)
        GuitarString.entries.forEach { string ->
            val result = detector.getPitch(sine(string.openFrequencyHz))
            assertTrue("string ${string.number}: no note detected", result.isPitched)
            val cents = StringChecker.cents(result.pitch.toDouble(), string.openFrequencyHz)
            assertTrue("string ${string.number}: off by $cents cents", abs(cents) < 10)
        }
    }
}
