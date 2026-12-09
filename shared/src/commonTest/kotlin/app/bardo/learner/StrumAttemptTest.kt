package app.bardo.learner

import app.bardo.domain.ChordCatalog
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** A pass in time is one attempt, right with 80% of the beats right and in time (decided in 2026-12-09). */
class StrumAttemptTest {
    @Test
    fun `13 of 16 beats is right and 12 is not`() {
        assertTrue(StrumAttempt(16, 13).isCorrect)
        assertFalse(StrumAttempt(16, 12).isCorrect)
        assertTrue(StrumAttempt(5, 4).isCorrect)
    }

    @Test
    fun `a chord attempt in time follows the pass with no strings`() {
        val right = ChordAttempt("e_minor", emptyList(), 0L, strums = StrumAttempt(16, 16))
        val wrong = ChordAttempt("e_minor", emptyList(), 0L, strums = StrumAttempt(16, 3))
        assertTrue(right.isCorrect)
        assertFalse(wrong.isCorrect)
        val record = AttemptRecord.from(right, ChordCatalog.E_MINOR)
        assertTrue(record.correct)
        assertEquals(emptyList(), record.strings)
    }

    @Test
    fun `an attempt string by string with no strings is still not right`() {
        assertFalse(ChordAttempt("e_minor", emptyList(), 0L).isCorrect)
    }
}
