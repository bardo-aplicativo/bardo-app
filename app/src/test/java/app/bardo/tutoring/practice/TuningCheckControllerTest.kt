package app.bardo.tutoring.practice

import app.bardo.domain.GuitarString
import app.bardo.domain.audio.MicrophoneError
import app.bardo.domain.audio.PitchDetector
import app.bardo.domain.audio.PitchReading
import app.bardo.tutoring.practice.TuningCheckState.Phase
import kotlin.math.pow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Lesson 3, step 2: the six open strings before the chord (CLAUDE.md, section 11). */
class TuningCheckControllerTest {

    private class FakeMic : PitchDetector {
        var listener: PitchDetector.Listener? = null
        override fun start(listener: PitchDetector.Listener) { this.listener = listener }
        override fun stop() { listener = null }
    }

    private val mic = FakeMic()
    private val check = TuningCheckController(mic)
    private val state get() = check.state.value

    private fun open(number: Int) = GuitarString.entries.first { it.number == number }.openFrequencyHz
    private fun shift(hz: Double, cents: Double) = hz * 2.0.pow(cents / 1200.0)

    /** The student plucks the current string and the microphone hears [hz] (null: no clear note). */
    private fun pluck(hz: Double?) {
        mic.listener!!.onReading(PitchReading(null, -60.0))
        if (hz == null) repeat(25) { mic.listener!!.onReading(PitchReading(null, -20.0)) }
        else repeat(6) { mic.listener?.onReading(PitchReading(hz, -20.0)) } // a string rings for a while; the mic may close at the end
    }

    private fun currentNumber() = state.current!!.stringNumber

    @Test
    fun `the six open strings come from the 6th to the 1st`() {
        assertEquals(listOf(6, 5, 4, 3, 2, 1), state.strings.map { it.stringNumber })
        assertEquals(listOf("Mi", "Lá", "Ré", "Sol", "Si", "Mi"), state.strings.map { it.noteName })
        assertEquals(Phase.IDLE, state.phase)
    }

    @Test
    fun `six strings in tune pass and close the microphone`() {
        check.start()
        repeat(6) { pluck(open(currentNumber())) }
        assertEquals(Phase.PASSED, state.phase)
        assertTrue(state.strings.all { it.status == TuningStatus.IN_TUNE })
        assertNull(mic.listener)
    }

    @Test
    fun `within 30 cents is in tune and the octave of the 6th string counts`() {
        check.start()
        pluck(open(6) * 2)                  // 6th: octave above
        pluck(shift(open(5), 25.0))         // 5th: 25 cents sharp
        repeat(4) { pluck(open(currentNumber())) }
        assertEquals(Phase.PASSED, state.phase)
    }

    @Test
    fun `out of tune strings are listed and nothing goes on`() {
        check.start()
        pluck(open(6))
        pluck(shift(open(5), -60.0))        // 5th: 60 cents flat
        pluck(open(4))
        pluck(shift(open(3), 150.0))        // 3rd: way off
        pluck(open(2))
        pluck(open(1))
        assertEquals(Phase.NEEDS_TUNING, state.phase)
        assertEquals(listOf(5, 3), state.outOfTune.map { it.stringNumber })
        check.start()                       // no skipping: start does not move on
        assertEquals(Phase.NEEDS_TUNING, state.phase)
    }

    @Test
    fun `checking again plays only the strings that were out of tune`() {
        check.start()
        pluck(open(6)); pluck(shift(open(5), -60.0)); repeat(4) { pluck(open(currentNumber())) }
        check.checkAgain()
        assertEquals(Phase.LISTENING, state.phase)
        assertEquals(5, currentNumber())
        pluck(open(5))
        assertEquals(Phase.PASSED, state.phase)
    }

    @Test
    fun `a pluck without a clear note asks for the same string again`() {
        check.start()
        pluck(null)
        assertEquals(6, currentNumber())
        assertTrue(state.noClearNote)
        assertEquals(TuningStatus.NOT_CHECKED, state.strings[0].status)
        pluck(open(6))
        assertEquals(5, currentNumber())
        assertFalse(state.noClearNote)
    }

    @Test
    fun `silence gives no result`() {
        check.start()
        repeat(300) { mic.listener!!.onReading(PitchReading(null, -60.0)) }
        assertEquals(Phase.LISTENING, state.phase)
        assertEquals(6, currentNumber())
    }

    @Test
    fun `pausing closes the microphone and starting goes on from the same string`() {
        check.start()
        pluck(open(6))
        check.pause()
        assertNull(mic.listener)
        check.start()
        assertEquals(5, currentNumber())
        assertEquals(Phase.LISTENING, state.phase)
    }

    @Test
    fun `a busy microphone shows the error and trying again goes on from the same string`() {
        check.start()
        pluck(open(6))
        mic.listener!!.onError(MicrophoneError.MIC_BUSY)
        assertEquals(MicrophoneError.MIC_BUSY, state.micError)
        assertEquals(Phase.IDLE, state.phase)
        check.start()
        assertNull(state.micError)
        assertEquals(Phase.LISTENING, state.phase)
        assertEquals(5, currentNumber())
    }
}
