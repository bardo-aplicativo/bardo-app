package app.bardo.domain.audio

import app.bardo.domain.GuitarString
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Single notes plucked one after the other, as in a melody that plays along in time. The sound is
 * synthesized ([GuitarSignal]) and goes through [NoteOnsetListener] as the microphone's raw sound does.
 */
class NoteOnsetScenariosTest {

    private fun listen(signal: GuitarSignal): List<NoteOnset> {
        val notes = mutableListOf<NoteOnset>()
        val listener = NoteOnsetListener { notes += it }
        val audio = signal.asPhoneHearsIt()
        val hop = PitchDefaults.HOP_SIZE
        var i = 0
        while (i + hop <= audio.size) {
            listener.onSamples(audio.copyOfRange(i, i + hop), hop, signal.sampleRate)
            i += hop
        }
        return notes
    }

    private fun cents(a: Double, b: Double) = StringChecker.cents(a, b)

    @Test
    fun aMelodyGivesEachNoteAtItsTime() {
        // Ode à alegria, the start: E E F G (4th string, frets 2, 2, 3; 3rd string open), one per second.
        val melody = listOf(
            GuitarString.FOURTH.frequencyAt(2), GuitarString.FOURTH.frequencyAt(2),
            GuitarString.FOURTH.frequencyAt(3), GuitarString.THIRD.frequencyAt(0),
        )
        val signal = GuitarSignal(seconds = 5.0)
        melody.forEachIndexed { i, hz -> signal.pluck(hz, 0.5 + i, amplitude = 0.3, sustainSeconds = 2.0) }
        val heard = listen(signal)

        assertEquals(4, heard.size, "$heard")
        heard.forEachIndexed { i, note ->
            assertTrue(abs(note.atSeconds - (0.5 + i)) < 0.03, "note $i at ${note.atSeconds}")
            assertTrue(abs(cents(note.frequencyHz!!, melody[i])) < 30, "note $i heard ${note.frequencyHz}, expected ${melody[i]}")
        }
    }

    @Test
    fun aWrongFretGivesTheNoteThatWasPlayed() {
        val signal = GuitarSignal(seconds = 2.0)
        signal.pluck(GuitarString.SECOND.frequencyAt(1), 0.5) // C4 where the melody may ask for B3
        val note = listen(signal).single()
        assertTrue(abs(cents(note.frequencyHz!!, GuitarString.SECOND.frequencyAt(1))) < 30)
    }

    @Test
    fun aKnockIsAPluckWithoutANote() {
        val signal = GuitarSignal(seconds = 2.0)
        signal.thud(0.5, amplitude = 0.3)
        val heard = listen(signal)
        assertTrue(heard.size <= 1)
        heard.forEach { assertNull(it.frequencyHz) }
    }

    @Test
    fun quickNotesAreStillTold() {
        // Half a second apart (eighth notes at 60 beats per minute).
        val notes = listOf(GuitarString.THIRD.frequencyAt(0), GuitarString.THIRD.frequencyAt(2), GuitarString.SECOND.frequencyAt(0))
        val signal = GuitarSignal(seconds = 3.0)
        notes.forEachIndexed { i, hz -> signal.pluck(hz, 0.5 + i * 0.5, amplitude = 0.3, sustainSeconds = 2.0) }
        val heard = listen(signal)
        assertEquals(3, heard.size, "$heard")
        heard.forEachIndexed { i, n -> assertTrue(abs(cents(n.frequencyHz!!, notes[i])) < 30, "note $i heard ${n.frequencyHz}") }
    }
}
