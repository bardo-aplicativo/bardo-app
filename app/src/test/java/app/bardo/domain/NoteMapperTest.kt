package app.bardo.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Frequency-to-note conversion. Brought from the TarsosDSP test; runs on the computer, no phone needed. */
class NoteMapperTest {

    @Test
    fun `440 Hz is A4 in tune`() {
        val note = NoteMapper.fromFrequency(440.0)!!
        assertEquals("A4", note.label)
        assertEquals("Lá", note.solfege)
        assertEquals(0.0, note.cents, 0.01)
    }

    @Test
    fun `every open string is recognized`() {
        GuitarString.entries.forEach { string ->
            val note = NoteMapper.fromFrequency(string.openFrequencyHz)!!
            assertEquals(string.openNote, note.label)
        }
    }

    @Test
    fun `low E slightly flat shows negative cents`() {
        val note = NoteMapper.fromFrequency(81.0)!!
        assertEquals("E2", note.label)
        assertTrue("expected below, got ${note.cents}", note.cents < -20)
    }

    @Test
    fun `no sound returns null`() {
        assertNull(NoteMapper.fromFrequency(-1.0))
        assertNull(NoteMapper.fromFrequency(0.0))
    }
}
