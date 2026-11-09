package app.bardo.domain.audio

import app.bardo.domain.ChordCatalog
import app.bardo.domain.GuitarString
import app.bardo.domain.StringTarget
import kotlin.math.pow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StringCheckerTest {

    private fun play(target: StringTarget.Play, heardHz: Double?) =
        StringChecker.check(target, PitchReading(heardHz, levelDb = -20.0))

    private fun shift(hz: Double, cents: Double) = hz * 2.0.pow(cents / 1200.0)

    private fun errorType(result: StringCheckResult) = (result as StringCheckResult.Wrong).type

    // A minor, 4th string, 2nd fret: E3 (164.81 Hz)
    private val amFourth = ChordCatalog.A_MINOR.playOrder.first { it.string == GuitarString.FOURTH }

    @Test
    fun `exact note is correct`() {
        assertTrue(play(amFourth, amFourth.expectedFrequencyHz) is StringCheckResult.Correct)
    }

    @Test
    fun `slightly out of tune within tolerance is still correct`() {
        assertTrue(play(amFourth, shift(amFourth.expectedFrequencyHz, 20.0)) is StringCheckResult.Correct)
    }

    @Test
    fun `half a fret off is almost`() {
        assertEquals(StringErrorType.ALMOST, errorType(play(amFourth, shift(amFourth.expectedFrequencyHz, -60.0))))
    }

    @Test
    fun `open string when it should be pressed`() {
        assertEquals(StringErrorType.OPEN_STRING, errorType(play(amFourth, GuitarString.FOURTH.openFrequencyHz)))
    }

    @Test
    fun `different note`() {
        assertEquals(StringErrorType.OTHER_NOTE, errorType(play(amFourth, 196.0)))
    }

    @Test
    fun `no clear note means muted`() {
        val result = play(amFourth, null)
        assertEquals(StringErrorType.MUTED, errorType(result))
        assertEquals(null, (result as StringCheckResult.Wrong).heardHz)
    }

    @Test
    fun `6th string heard one octave up counts as correct`() {
        val emSixth = ChordCatalog.E_MINOR.playOrder.first { it.string == GuitarString.SIXTH }
        assertTrue(play(emSixth, emSixth.expectedFrequencyHz * 2) is StringCheckResult.Correct)
    }

    @Test
    fun `octave tolerance is only for the 6th string`() {
        val amFifth = ChordCatalog.A_MINOR.playOrder.first { it.string == GuitarString.FIFTH }
        assertEquals(StringErrorType.OTHER_NOTE, errorType(play(amFifth, amFifth.expectedFrequencyHz * 2)))
    }
}
