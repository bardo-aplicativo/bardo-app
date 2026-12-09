package app.bardo.domain.audio

import app.bardo.domain.ChordCatalog
import app.bardo.domain.GuitarString
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The peaks of a sound and the whole-chord check, the same on Android, iPhone and the browser. */
class SpectrumPeaksTest {
    private val rate = 44_100

    private fun tones(vararg notes: Pair<Double, Double>, seconds: Double = 0.35, noise: Double = 0.0): FloatArray {
        val random = Random(3)
        return FloatArray((seconds * rate).toInt()) { i ->
            var x = notes.sumOf { (hz, amplitude) -> amplitude * sin(2 * PI * hz * i / rate) }
            if (noise > 0) x += noise * random.nextDouble(-1.0, 1.0)
            x.toFloat()
        }
    }

    @Test
    fun `two notes a semitone apart are both found to within a few cents`() {
        val g3 = GuitarString.THIRD.openFrequencyHz
        val gSharp3 = GuitarString.THIRD.frequencyAt(1)
        val peaks = SpectrumPeaks.find(tones(g3 to 0.3, gSharp3 to 0.15), rate)
        for (note in listOf(g3, gSharp3)) {
            assertTrue(peaks.any { abs(StringChecker.cents(it.frequencyHz, note)) < 3 }, "$note in $peaks")
        }
        assertEquals(2, peaks.size, "$peaks")
    }

    @Test
    fun `noise alone gives no peaks`() {
        assertTrue(SpectrumPeaks.find(tones(noise = 0.2), rate).isEmpty())
    }

    @Test
    fun `the Mi menor notes with their harmonics are right and with a G sharp they are wrong`() {
        val em = ChordCatalog.E_MINOR
        fun strum(vararg extra: Double): List<SpectralPeak> {
            val notes = em.playOrder.map { it.expectedFrequencyHz } + extra.toList()
            val partials = notes.flatMap { note -> (1..3).map { k -> note * k to 0.08 / k } }
            return SpectrumPeaks.find(tones(*partials.toTypedArray()), rate)
        }
        assertEquals(StrumCheck.Correct, ChordStrumChecker.check(em, strum()))
        val wrong = ChordStrumChecker.check(em, strum(GuitarString.THIRD.frequencyAt(1)))
        assertTrue(wrong is StrumCheck.Wrong && wrong.extraNotesHz.isNotEmpty(), "$wrong")
        assertEquals(StrumCheck.NotHeard, ChordStrumChecker.check(em, emptyList()))
    }
}
