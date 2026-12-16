package app.bardo.tutoring.guided

import kotlin.math.pow
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Each note waits for its pitch: three readings in a row within 40 cents (the team's PraticaGuia). */
class PhrasePracticeTest {
    private val melody = GuidedPhrases.A_MAJOR.melody
    private val practice = PhrasePractice(melody)

    private fun cents(hz: Double, c: Double) = hz * 2.0.pow(c / 1200)

    @Test
    fun silenceNoiseAndWrongNotesNeverCount() {
        listOf(null, 0.0, Double.NaN, 440.0, 230.0, 220.0, null, 220.0, 220.0)
            .forEachIndexed { i, hz -> assertFalse(practice.onReading(hz, i * 60L), "reading $i") }
        // too long after the last reading: the count starts again
        assertFalse(practice.onReading(220.0, 900))
        assertEquals(0, practice.index)
    }

    @Test
    fun a3At220HzCountsAfterThreeReadingsInARow() {
        assertFalse(practice.onReading(220.0, 0))
        assertFalse(practice.onReading(220.0, 60))
        assertTrue(practice.onReading(220.0, 120)) // equal readings in a row all count
        assertEquals(1, practice.index)
    }

    @Test
    fun theToleranceIs40Cents() {
        listOf(0L, 60L, 120L).forEach { practice.onReading(cents(220.0, 39.0), it) }
        assertEquals(1, practice.index)
        practice.goTo(0)
        listOf(0L, 60L, 120L).forEach { practice.onReading(cents(220.0, -45.0), it) }
        assertEquals(0, practice.index)
    }

    @Test
    fun readingsTooCloseTogetherAreSkippedAndOldOnesDoNotJoinNewOnes() {
        assertFalse(practice.onReading(220.0, 0))
        assertFalse(practice.onReading(220.0, 10)) // skipped
        assertFalse(practice.onReading(220.0, 60))
        assertFalse(practice.onReading(220.0, 400)) // a gap: starts again
        assertFalse(practice.onReading(220.0, 460))
        assertTrue(practice.onReading(220.0, 520))
    }

    @Test
    fun theRestOfARightNoteIsNotHeardAsTheNextOne() {
        listOf(0L, 60L, 120L).forEach { practice.onReading(220.0, it) }
        val b3 = melody.notes[1].frequencyHz
        assertFalse(practice.onReading(b3, 200)) // still within the quiet time
        listOf(300L, 360L).forEach { assertFalse(practice.onReading(b3, it)) }
        assertTrue(practice.onReading(b3, 420))
        assertEquals(2, practice.index)
    }

    @Test
    fun theWholePhraseEndsOnTheLastNote() {
        melody.notes.forEachIndexed { i, note ->
            val at = i * 500L
            assertEquals(i, practice.index)
            assertFalse(practice.finished)
            assertFalse(practice.onReading(note.frequencyHz, at))
            assertFalse(practice.onReading(note.frequencyHz, at + 10))
            assertFalse(practice.onReading(note.frequencyHz, at + 60))
            assertTrue(practice.onReading(note.frequencyHz, at + 120))
        }
        assertTrue(practice.finished)
        assertFalse(practice.onReading(220.0, 20_000))
    }

    @Test
    fun goingToANoteWaitsForThatNote() {
        practice.goTo(5)
        assertEquals(5, practice.index)
        practice.goTo(99)
        assertEquals(22, practice.index)
        practice.goTo(-3)
        assertEquals(0, practice.index)
    }
}
