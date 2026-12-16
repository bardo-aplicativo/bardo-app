package app.bardo.tutoring.guided

import app.bardo.domain.GuitarString
import app.bardo.domain.melody.Technique
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The phrase in A major of the free study, as in the team's package (exercicio.json and Verificar.kt). */
class GuidedPhraseTest {
    private val phrase = GuidedPhrases.A_MAJOR
    private val melody = phrase.melody
    private val notes = melody.notes

    @Test
    fun itHasTwentyThreeNotesInFourBarsAt76Bpm() {
        assertEquals(23, notes.size)
        assertEquals(16.0, melody.endBeat)
        assertEquals(4, melody.bars)
        assertEquals(76, melody.beatsPerMinute)
        assertEquals(12_632L, melody.durationMillis)
    }

    @Test
    fun itStartsAndEndsOnA3At220HzOnTheThirdStringSecondFret() {
        for (note in listOf(notes.first(), notes.last())) {
            assertEquals("A3", note.note.label)
            assertTrue(abs(note.frequencyHz - 220.0) < 0.001)
            assertEquals(GuitarString.THIRD, note.string)
            assertEquals(2, note.fret)
        }
        assertEquals("B3", notes[1].note.label)
        assertEquals("C#4", notes[2].note.label)
    }

    @Test
    fun theNotesFollowEachOtherAndTheSlursStayOnOneString() {
        notes.zipWithNext { a, b ->
            assertEquals(a.endBeat, b.beat)
            if (b.technique == Technique.HAMMER_ON) assertTrue(a.string == b.string && b.fret > a.fret, "hammer-on at ${b.beat}")
            if (b.technique == Technique.PULL_OFF) assertTrue(a.string == b.string && b.fret < a.fret, "pull-off at ${b.beat}")
        }
    }

    @Test
    fun theNoteSoundingIsTheLastOneThatStarted() {
        assertEquals(0, melody.indexAt(0.49))
        assertEquals(1, melody.indexAt(0.5))
        assertEquals(22, melody.indexAt(15.9))
        assertEquals(1, melody.barOf(0))
        assertEquals(2, melody.barOf(6))
        assertEquals(4, melody.barOf(22))
    }

    @Test
    fun theBeatComesFromThePositionOfTheRecording() {
        assertEquals(0.0, phrase.beatAt(0))
        assertEquals(1.0, phrase.beatAt(789), 0.001)
        assertEquals(16.0, phrase.beatAt(60_000))
        val delayed = phrase.copy(audioStartMillis = 500)
        assertEquals(0.0, delayed.beatAt(200)) // before the first note
        assertEquals(1.0, delayed.beatAt(1_289), 0.001)
        assertEquals(1_289L, delayed.positionAt(1.0))
    }

    @Test
    fun aRecordingShorterThanThePhraseEndsEarly() {
        assertFalse(phrase.endsEarly(12_632))
        assertFalse(phrase.endsEarly(12_600))
        assertTrue(phrase.endsEarly(10_000))
        assertTrue(phrase.copy(audioStartMillis = 1_000).endsEarly(12_632))
    }

    @Test
    fun onlyGuitarPitchesAreCompared() {
        assertNull(melody.centsFrom(Double.NaN, 0))
        assertNull(melody.centsFrom(0.0, 0))
        assertNull(melody.centsFrom(5_000.0, 0))
        assertEquals(0.0, melody.centsFrom(220.0, 0)!!, 0.01)
        assertEquals(1200.0, melody.centsFrom(440.0, 0)!!, 0.01)
    }
}
