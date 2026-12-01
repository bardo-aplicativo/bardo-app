package app.bardo.domain.tuning

import app.bardo.domain.GuitarString
import kotlin.math.pow
import org.junit.Assert.assertEquals
import org.junit.Test

class StringTuningTest {

    private fun hz(string: GuitarString, cents: Double) = string.openFrequencyHz * 2.0.pow(cents / 1200)

    @Test
    fun `a string right on its note is 0 cents off and in tune`() {
        assertEquals(0.0, StringTuning.centsOff(146.8324, GuitarString.FOURTH), 0.01)
        assertEquals(TuningStatus.IN_TUNE, StringTuning.statusOf(0.0))
    }

    @Test
    fun `above and below the note`() {
        assertEquals(20.0, StringTuning.centsOff(hz(GuitarString.FOURTH, 20.0), GuitarString.FOURTH), 0.01)
        assertEquals(TuningStatus.ABOVE, StringTuning.statusOf(20.0))
        assertEquals(TuningStatus.BELOW, StringTuning.statusOf(-20.0))
    }

    @Test
    fun `the limit of the box still counts as tuned`() {
        assertEquals(TuningStatus.IN_TUNE, StringTuning.statusOf(StringTuning.IN_TUNE_CENTS))
        assertEquals(TuningStatus.IN_TUNE, StringTuning.statusOf(-StringTuning.IN_TUNE_CENTS))
        assertEquals(TuningStatus.ABOVE, StringTuning.statusOf(StringTuning.IN_TUNE_CENTS + 0.1))
    }

    @Test
    fun `the 6th string heard one octave up counts as its own note`() {
        val octaveUp = hz(GuitarString.SIXTH, 1200.0 - 15.0)
        assertEquals(-15.0, StringTuning.centsOff(octaveUp, GuitarString.SIXTH), 0.01)
    }

    @Test
    fun `the octave rule is only for the 6th string`() {
        val octaveUp = hz(GuitarString.FIFTH, 1200.0)
        assertEquals(1200.0, StringTuning.centsOff(octaveUp, GuitarString.FIFTH), 0.01)
    }
}
