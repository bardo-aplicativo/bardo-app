package app.bardo.domain.audio

import app.bardo.domain.GuitarString
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.sin
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The YIN of the browser and the iPhone, with made-up guitar-like sounds, on every system. */
class YinPitchTest {

    private val rate = 44_100f

    @Test
    fun findsEveryOpenStringOfTheEMinorChord() {
        // Mi menor, da 6ª para a 1ª (CLAUDE.md, section 11): E2, B2, E3, G3, B3, E4.
        for (hz in listOf(82.41, 123.47, 164.81, 196.00, 246.94, 329.63)) {
            val d = YinPitch().analyze(pluck(hz), rate)
            assertTrue(d.isPitched, "$hz Hz should be pitched")
            assertTrue(abs(cents(d.frequencyHz.toDouble(), hz)) < 5, "$hz Hz read as ${d.frequencyHz}")
            assertTrue(d.probability >= PitchDefaults.MIN_PROBABILITY, "$hz Hz: confidence ${d.probability}")
        }
    }

    @Test
    fun theStandardTuningNotesComeOutRight() {
        for (string in GuitarString.entries) {
            val hz = string.openFrequencyHz
            val reading = SlidingPitchAnalyzer.toReading(YinPitch().analyze(pluck(hz), rate), PitchDefaults.MIN_PROBABILITY, PitchDefaults.SILENCE_RMS)
            val heard = reading.frequencyHz
            assertTrue(heard != null && abs(cents(heard, hz)) < 5, "${string.name}: $hz Hz read as $heard")
        }
    }

    @Test
    fun silenceIsNoNote() {
        val reading = SlidingPitchAnalyzer.toReading(YinPitch().analyze(FloatArray(2048), rate), PitchDefaults.MIN_PROBABILITY, PitchDefaults.SILENCE_RMS)
        assertNull(reading.frequencyHz)
        assertEquals(PitchDefaults.SILENCE_DB, reading.levelDb)
    }

    @Test
    fun aVerySoftNoteCountsAsSilence() {
        val soft = pluck(196.0, amplitude = 0.005f)
        val reading = SlidingPitchAnalyzer.toReading(YinPitch().analyze(soft, rate), PitchDefaults.MIN_PROBABILITY, PitchDefaults.SILENCE_RMS)
        assertNull(reading.frequencyHz)
    }

    @Test
    fun noiseIsNoNote() {
        var seed = 12345L
        val noise = FloatArray(2048) {
            seed = (seed * 1103515245 + 12345) and 0x7fffffff
            (seed / 0x7fffffff.toFloat()) * 2f - 1f
        }
        val reading = SlidingPitchAnalyzer.toReading(YinPitch().analyze(noise, rate), PitchDefaults.MIN_PROBABILITY, PitchDefaults.SILENCE_RMS)
        assertNull(reading.frequencyHz)
    }

    @Test
    fun theSlidingWindowGivesOneReadingPerHop() {
        val analyzer = SlidingPitchAnalyzer(rate)
        val sound = pluck(110.0, samples = 4096)
        val first = analyzer.add(sound.copyOfRange(0, 1024))
        assertEquals(1, first.size)
        // Half the window is still empty: the reading may or may not have a note, but it must not crash.
        val readings = analyzer.add(sound.copyOfRange(1024, 4096))
        assertEquals(3, readings.size)
        val last = readings.last().frequencyHz
        assertTrue(last != null && abs(cents(last, 110.0)) < 5, "read $last")
        // Samples that do not complete a hop give no reading yet.
        assertEquals(0, analyzer.add(FloatArray(500)).size)
        assertEquals(1, analyzer.add(FloatArray(524)).size)
    }

    /** A plucked string: the note plus weaker harmonics, like a guitar. */
    private fun pluck(hz: Double, samples: Int = 2048, amplitude: Float = 0.5f): FloatArray = FloatArray(samples) { i ->
        val t = i / rate.toDouble()
        val v = sin(2 * PI * hz * t) + 0.5 * sin(4 * PI * hz * t) + 0.25 * sin(6 * PI * hz * t)
        (amplitude * v / 1.75).toFloat()
    }

    private fun cents(heard: Double, expected: Double) = 1200 * ln(heard / expected) / ln(2.0)
}
