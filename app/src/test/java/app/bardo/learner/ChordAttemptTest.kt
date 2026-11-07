package app.bardo.learner

import app.bardo.domain.GuitarString
import app.bardo.domain.audio.StringCheckResult
import app.bardo.domain.audio.StringErrorType
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChordAttemptTest {

    private val ok = StringCheckResult.Correct(110.0, 110.0)
    private val wrong = StringCheckResult.Wrong(StringErrorType.MUTED, null, 110.0)

    private fun attempt(vararg strings: StringAttempt) = ChordAttempt("a_minor", strings.toList(), 0L)

    private fun s(result: StringCheckResult?, repeated: Boolean = false, skipped: Boolean = false) =
        StringAttempt(GuitarString.FIFTH, result, repeated, skipped)

    @Test
    fun `all strings right the first time is correct`() {
        assertTrue(attempt(s(ok), s(ok), s(ok)).isCorrect)
    }

    @Test
    fun `one wrong string makes the attempt wrong`() {
        assertFalse(attempt(s(ok), s(wrong), s(ok)).isCorrect)
    }

    @Test
    fun `repeating a string makes the attempt wrong even if it ended right`() {
        assertFalse(attempt(s(ok), s(ok, repeated = true)).isCorrect)
    }

    @Test
    fun `skipping a string makes the attempt wrong`() {
        assertFalse(attempt(s(ok), s(null, skipped = true)).isCorrect)
    }

    @Test
    fun `empty attempt is not correct`() {
        assertFalse(attempt().isCorrect)
    }
}
