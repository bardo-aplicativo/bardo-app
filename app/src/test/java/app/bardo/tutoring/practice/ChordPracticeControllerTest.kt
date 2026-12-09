package app.bardo.tutoring.practice

import app.bardo.domain.ChordCatalog
import app.bardo.domain.GuitarString
import app.bardo.domain.audio.MicrophoneError
import app.bardo.domain.audio.PitchDetector
import app.bardo.domain.audio.PitchReading
import app.bardo.learner.ChordAttempt
import app.bardo.tutoring.MasteryLevel
import app.bardo.tutoring.practice.ChordPracticeState.Phase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Lesson 3: Mi menor, string by string, with a pretend microphone. */
class ChordPracticeControllerTest {

    /** Pretend microphone: the test plays readings into it. */
    private class FakeMic : PitchDetector {
        var listener: PitchDetector.Listener? = null
        var starts = 0
        override fun start(listener: PitchDetector.Listener) { this.listener = listener; starts++ }
        override fun stop() { listener = null }
        fun play(vararg readings: PitchReading) = readings.forEach { listener?.onReading(it) }
    }

    private val em = ChordCatalog.E_MINOR
    private val mic = FakeMic()
    private val recorded = mutableListOf<ChordAttempt>()
    private val practice = ChordPracticeController(
        chord = em,
        detector = mic,
        scope = CoroutineScope(Dispatchers.Unconfined),
        recordAttempt = { recorded += it; MasteryLevel.NOT_MASTERED },
        clock = { 1234L },
    )

    private val quiet = PitchReading(null, -60.0)

    /** The student plucks the current string and the microphone hears [hz] (null: no clear note). */
    private fun pluck(hz: Double?) {
        mic.play(quiet)
        // A string rings for a while: the listener waits for a steady note after the attack.
        if (hz == null) repeat(25) { mic.play(PitchReading(null, -20.0)) } else repeat(6) { mic.play(PitchReading(hz, -20.0)) }
    }

    private fun expected(i: Int) = em.playOrder[i].expectedFrequencyHz
    private val state get() = practice.state.value

    @Test
    fun `the strings come from the 6th to the 1st with the open ones marked`() {
        assertEquals(listOf(6, 5, 4, 3, 2, 1), state.strings.map { it.stringNumber })
        assertEquals(listOf(true, false, false, true, true, true), state.strings.map { it.isOpen })
        assertEquals(listOf(null, 2, 3, null, null, null), state.strings.map { it.finger })
        assertEquals(listOf("Mi", "Si", "Mi", "Sol", "Si", "Mi"), state.strings.map { it.noteName })
        assertEquals("Em", state.chordSymbol)
        assertEquals(Phase.IDLE, state.phase)
    }

    @Test
    fun `six right strings give a correct attempt`() {
        practice.start()
        assertEquals(Phase.LISTENING, state.phase)
        for (i in 0 until 6) {
            assertEquals(i, state.currentIndex)
            pluck(expected(i))
            assertEquals(Phase.SHOWING_RESULT, state.phase)
            assertEquals(StringFeedback.CORRECT, state.strings[i].feedback)
            practice.next()
        }
        assertEquals(Phase.FINISHED, state.phase)
        assertEquals(6, state.summary!!.correctStrings)
        assertTrue(state.summary!!.correctAttempt)
        assertEquals(MasteryLevel.NOT_MASTERED, state.summary!!.level)
        assertTrue(recorded.single().isCorrect)
        assertNull(mic.listener) // microphone closed at the end
    }

    @Test
    fun `each string says what came out`() {
        practice.start()
        pluck(expected(0) * 2)                          // 6th string, octave above: accepted
        practice.next()
        pluck(null)                                     // 5th: no clear note
        practice.next()
        pluck(GuitarString.FOURTH.openFrequencyHz)      // 4th: finger missing, open string sounded
        practice.next()
        pluck(expected(3) * 1.2)                        // 3rd: another note
        practice.next()
        pluck(expected(4))
        practice.next()
        pluck(expected(5))
        practice.next()
        assertEquals(
            listOf(StringFeedback.CORRECT, StringFeedback.MUTED, StringFeedback.OPEN_STRING, StringFeedback.OTHER_NOTE, StringFeedback.CORRECT, StringFeedback.CORRECT),
            state.strings.map { it.feedback },
        )
        assertEquals(3, state.summary!!.correctStrings)
        assertFalse(recorded.single().isCorrect)
    }

    @Test
    fun `silence gives no result and the screen keeps listening`() {
        practice.start()
        repeat(300) { mic.play(quiet) }
        assertEquals(Phase.LISTENING, state.phase)
        assertNull(state.strings[0].feedback)
    }

    @Test
    fun `repeating a string keeps the first result for the BKT`() {
        practice.start()
        pluck(null)                       // 6th muted
        practice.repeat()
        assertEquals(Phase.LISTENING, state.phase)
        pluck(expected(0))                // now right
        assertEquals(StringFeedback.CORRECT, state.strings[0].feedback)
        assertTrue(state.strings[0].repeated)
        repeat(5) { practice.next(); pluck(expected(state.currentIndex!!)) }
        practice.next()
        val sixth = recorded.single().strings.first()
        assertTrue(sixth.repeated)
        assertFalse(recorded.single().isCorrect) // a repeat makes the attempt wrong (CLAUDE.md, section 5)
    }

    @Test
    fun `skipping a string moves on and makes the attempt wrong`() {
        practice.start()
        practice.skip()
        assertEquals(1, state.currentIndex)
        assertTrue(state.strings[0].skipped)
        repeat(5) { pluck(expected(state.currentIndex!!)); practice.next() }
        assertEquals(5, state.summary!!.correctStrings)
        assertFalse(recorded.single().isCorrect)
    }

    @Test
    fun `pausing closes the microphone and starting goes on from the same string`() {
        practice.start()
        pluck(expected(0)); practice.next()
        practice.pause()
        assertNull(mic.listener)
        assertEquals(Phase.IDLE, state.phase)
        practice.start()
        assertEquals(1, state.currentIndex)
        assertEquals(Phase.LISTENING, state.phase)
        pluck(expected(1))
        assertEquals(StringFeedback.CORRECT, state.strings[1].feedback)
    }

    @Test
    fun `try again starts a new attempt from the 6th string`() {
        practice.start()
        repeat(6) { pluck(expected(state.currentIndex!!)); practice.next() }
        practice.start()
        practice.restart()
        assertEquals(0, state.currentIndex)
        assertTrue(state.strings.all { it.feedback == null })
        assertNull(state.summary)
    }

    @Test
    fun `a busy microphone shows the error and trying again goes on from the same string`() {
        practice.start()
        pluck(expected(0)); practice.next()
        mic.listener!!.onError(MicrophoneError.MIC_BUSY)
        assertEquals(MicrophoneError.MIC_BUSY, state.micError)
        assertEquals(Phase.IDLE, state.phase)
        practice.start()
        assertNull(state.micError)
        assertEquals(Phase.LISTENING, state.phase)
        assertEquals(1, state.currentIndex)
        pluck(expected(1))
        assertEquals(StringFeedback.CORRECT, state.strings[1].feedback)
    }

    @Test
    fun `a denied microphone is reported as such`() {
        practice.start()
        mic.listener!!.onError(MicrophoneError.PERMISSION_DENIED)
        assertEquals(MicrophoneError.PERMISSION_DENIED, state.micError)
    }

    @Test
    fun `three results in a row that are not right offer help, and a right one counts from zero`() {
        practice.start()
        pluck(null)                       // 6th muted
        assertFalse(state.needsHelp)
        practice.repeat(); pluck(null)    // again
        assertFalse(state.needsHelp)
        practice.repeat(); pluck(expected(0)) // right: counts from zero
        assertFalse(state.needsHelp)
        practice.next()
        pluck(null); practice.repeat(); pluck(null); practice.repeat()
        assertFalse(state.needsHelp)
        pluck(GuitarString.FIFTH.openFrequencyHz) // 3rd wrong result in a row on the 5th string
        assertTrue(state.needsHelp)
        assertEquals(ChordPracticeController.WRONG_IN_A_ROW_FOR_HELP, 3)
    }

    @Test
    fun `dismissing the help counts again from zero and try again clears it`() {
        practice.start()
        pluck(null); practice.repeat(); pluck(null); practice.repeat(); pluck(null)
        assertTrue(state.needsHelp)
        practice.dismissHelp()
        assertFalse(state.needsHelp)
        practice.repeat(); pluck(null)
        assertFalse(state.needsHelp) // one wrong after the dismissal
        practice.repeat(); pluck(null); practice.repeat(); pluck(null)
        assertTrue(state.needsHelp)
        practice.restart()
        assertFalse(state.needsHelp)
    }
}
