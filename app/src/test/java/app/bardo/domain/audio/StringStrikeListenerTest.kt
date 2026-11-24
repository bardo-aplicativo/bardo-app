package app.bardo.domain.audio

import app.bardo.domain.ChordCatalog
import app.bardo.domain.GuitarString
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** One result per pluck, from simulated microphone readings (docs/componentes.md). */
class StringStrikeListenerTest {

    private val em = ChordCatalog.E_MINOR
    private val sixth = em.playOrder.first { it.string == GuitarString.SIXTH }   // E2, open
    private val fifth = em.playOrder.first { it.string == GuitarString.FIFTH }   // B2, fret 2

    private val results = mutableListOf<StringCheckResult>()
    private fun listener(target: app.bardo.domain.StringTarget.Play) = StringStrikeListener(target) { results += it }

    private val quiet = PitchReading(null, -60.0)
    private fun note(hz: Double?, db: Double = -20.0) = PitchReading(hz, db)

    @Test
    fun `a pluck with the right note is correct`() {
        val l = listener(fifth)
        repeat(5) { l.onReading(quiet) }
        l.onReading(note(fifth.expectedFrequencyHz))
        assertEquals(1, results.size)
        assertTrue(results.single() is StringCheckResult.Correct)
    }

    @Test
    fun `silence gives no result`() {
        val l = listener(fifth)
        repeat(200) { l.onReading(quiet) }
        assertTrue(results.isEmpty())
    }

    @Test
    fun `the previous string still ringing is not a pluck, a new rise is`() {
        val l = listener(fifth)
        // Previous string (6th) still sounding and fading: no new rise, no result.
        listOf(-20.0, -22.0, -25.0, -28.0).forEach { l.onReading(note(GuitarString.SIXTH.openFrequencyHz, it)) }
        assertTrue(results.isEmpty())
        // The student plucks the 5th string: the volume rises again.
        l.onReading(note(fifth.expectedFrequencyHz, -15.0))
        assertTrue(results.single() is StringCheckResult.Correct)
    }

    @Test
    fun `the first clear note after the pluck is the one checked`() {
        val l = listener(fifth)
        l.onReading(quiet)
        l.onReading(note(null, -20.0))                         // attack, no clear note yet
        l.onReading(note(GuitarString.FIFTH.openFrequencyHz))  // first clear note: open string
        l.onReading(note(fifth.expectedFrequencyHz))           // ignored
        assertEquals(StringErrorType.OPEN_STRING, (results.single() as StringCheckResult.Wrong).type)
    }

    @Test
    fun `a pluck without a clear note is muted`() {
        val l = listener(fifth)
        l.onReading(quiet)
        repeat(StringStrikeListener.NO_CLEAR_NOTE_READINGS + 1) { l.onReading(note(null, -20.0)) }
        val wrong = results.single() as StringCheckResult.Wrong
        assertEquals(StringErrorType.MUTED, wrong.type)
        assertNull(wrong.heardHz)
    }

    @Test
    fun `the octave above on the 6th string is correct`() {
        val l = listener(sixth)
        l.onReading(quiet)
        l.onReading(note(sixth.expectedFrequencyHz * 2))
        assertTrue(results.single() is StringCheckResult.Correct)
    }

    @Test
    fun `only one result per listener`() {
        val l = listener(fifth)
        l.onReading(quiet)
        l.onReading(note(fifth.expectedFrequencyHz))
        l.onReading(quiet)
        l.onReading(note(fifth.expectedFrequencyHz))
        assertEquals(1, results.size)
    }

    @Test
    fun `the silence limit is the detector's own`() {
        assertEquals(-40.0, StringStrikeListener.SILENCE_DB, 1e-4)
    }
}
