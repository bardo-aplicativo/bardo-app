package app.bardo.domain.audio

import app.bardo.domain.ChordCatalog
import app.bardo.domain.GuitarString
import app.bardo.domain.StringTarget
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * One result per pluck, from simulated microphone readings (docs/componentes.md). The rules were
 * reviewed in 2026-12-09: the string played before, still ringing, made right strings come out
 * wrong and hid softer plucks. The same rules on synthesized guitar sound:
 * shared/src/androidHostTest/.../StringDetectionScenariosTest.kt.
 */
class StringStrikeListenerTest {

    private val em = ChordCatalog.E_MINOR
    private val sixth = em.playOrder.first { it.string == GuitarString.SIXTH }   // E2, open
    private val fifth = em.playOrder.first { it.string == GuitarString.FIFTH }   // B2, fret 2

    private val results = mutableListOf<StringCheckResult>()
    private fun listener(target: StringTarget.Play) = StringStrikeListener(target) { results += it }

    private val quiet = PitchReading(null, -60.0)
    private fun note(hz: Double?, db: Double = -20.0) = PitchReading(hz, db)
    private fun StringStrikeListener.hear(vararg readings: PitchReading) = readings.forEach { onReading(it) }
    private fun StringStrikeListener.hear(times: Int, reading: PitchReading) = repeat(times) { onReading(reading) }

    private val e2 = GuitarString.SIXTH.openFrequencyHz
    private val a2 = GuitarString.FIFTH.openFrequencyHz
    private val b2 get() = fifth.expectedFrequencyHz

    @Test
    fun `a pluck with the right note is correct once the note is steady`() {
        val l = listener(fifth)
        l.hear(5, quiet)
        l.hear(note(b2), note(b2), note(b2)) // the pluck, the attack, the first window after it
        assertTrue(results.isEmpty())
        l.hear(note(b2))                      // second steady reading after the attack
        assertTrue(results.single() is StringCheckResult.Correct)
    }

    @Test
    fun `silence gives no result`() {
        val l = listener(fifth)
        l.hear(200, quiet)
        assertTrue(results.isEmpty())
    }

    @Test
    fun `the previous string still ringing is not a pluck, a new rise is`() {
        val l = listener(fifth)
        // Previous string (6th) still sounding and fading: no new rise, no result.
        listOf(-20.0, -22.0, -25.0, -28.0).forEach { l.onReading(note(e2, it)) }
        assertTrue(results.isEmpty())
        // The student plucks the 5th string: the volume rises again.
        l.hear(4, note(b2, -15.0))
        assertTrue(results.single() is StringCheckResult.Correct)
    }

    @Test
    fun `the old string heard in the attack does not make a right string wrong`() {
        val l = listener(fifth)
        l.hear(note(e2, -20.0), note(e2, -24.0), note(e2, -27.0))  // the 6th string, ringing
        // Before 2026-12-09, the first clear note after the pluck decided: this E2 made it wrong.
        l.hear(note(e2, -18.0), note(e2, -18.0), note(e2, -19.0))
        assertTrue(results.isEmpty())
        l.hear(3, note(b2, -19.0))
        assertTrue(results.single() is StringCheckResult.Correct)
    }

    @Test
    fun `only the old string after a pluck is forgotten, and the next pluck counts`() {
        val l = listener(fifth)
        l.hear(3, note(e2, -25.0))                                  // the 6th string, ringing
        l.hear(note(e2, -18.0))                                     // a rise, but only E2 again
        l.hear(StringStrikeListener.NO_CLEAR_NOTE_READINGS + 1, note(e2, -26.0))
        assertTrue(results.isEmpty())
        l.hear(note(null, -60.0), note(b2, -15.0))
        l.hear(4, note(b2, -15.0))
        assertTrue(results.single() is StringCheckResult.Correct)
    }

    @Test
    fun `a soft pluck hidden by the old string counts when the right note comes out steady`() {
        val l = listener(fifth)
        l.hear(StringStrikeListener.LEARN_READINGS, note(e2, -20.0))   // the 6th string, ringing
        l.hear(3, note(b2, -21.0))                                       // no rise, but steady B2
        assertTrue(results.single() is StringCheckResult.Correct)
    }

    @Test
    fun `a wrong note needs three steady readings, and one stray reading does not decide`() {
        val l = listener(fifth)
        l.hear(quiet, note(a2), note(a2))  // the pluck and the attack
        l.hear(note(a2), note(a2))
        assertTrue(results.isEmpty())
        l.hear(note(a2))
        assertEquals(StringErrorType.OPEN_STRING, (results.single() as StringCheckResult.Wrong).type)

        val right = mutableListOf<StringCheckResult>()
        val other = StringStrikeListener(fifth) { right += it }
        other.hear(quiet, note(b2), note(b2))
        other.hear(note(a2), note(b2), note(b2)) // one stray A2, then the right note
        assertTrue(right.single() is StringCheckResult.Correct)
    }

    @Test
    fun `a pluck without a clear note is muted`() {
        val l = listener(fifth)
        l.hear(quiet)
        l.hear(StringStrikeListener.NO_CLEAR_NOTE_READINGS + 1, note(null, -20.0))
        val wrong = results.single() as StringCheckResult.Wrong
        assertEquals(StringErrorType.MUTED, wrong.type)
        assertNull(wrong.heardHz)
    }

    @Test
    fun `a dead string is muted even with the old string ringing before`() {
        val l = listener(fifth)
        l.hear(3, note(e2, -30.0))
        l.hear(StringStrikeListener.NO_CLEAR_NOTE_READINGS + 1, note(null, -22.0))
        assertEquals(StringErrorType.MUTED, (results.single() as StringCheckResult.Wrong).type)
    }

    @Test
    fun `repeating a string that still rings needs a real new pluck`() {
        val l = listener(fifth)
        l.hear(3, note(b2, -25.0))       // the same string, still ringing from before
        l.hear(4, note(b2, -21.0))       // 4 dB louder: beating, not a new pluck
        assertTrue(results.isEmpty())
        l.hear(4, note(b2, -15.0))       // twice the amplitude: a new pluck
        assertTrue(results.single() is StringCheckResult.Correct)
    }

    @Test
    fun `the octave above on the 6th string is correct`() {
        val l = listener(sixth)
        l.hear(quiet)
        l.hear(4, note(sixth.expectedFrequencyHz * 2))
        assertTrue(results.single() is StringCheckResult.Correct)
    }

    @Test
    fun `only one result per listener`() {
        val l = listener(fifth)
        l.hear(quiet)
        l.hear(4, note(b2))
        l.hear(quiet)
        l.hear(4, note(b2))
        assertEquals(1, results.size)
    }

    @Test
    fun `the silence limit is the detector's own`() {
        assertEquals(-40.0, StringStrikeListener.SILENCE_DB, 1e-4)
    }
}
