package app.bardo.tutoring.rhythm

import app.bardo.domain.GuitarString
import app.bardo.domain.audio.StrumCheck
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Strums matched to beats, 0.15 s either side (decided in 2026-12-09). */
class StrumScorerTest {
    private val beats = listOf(4.0, 5.0, 6.0, 7.0)
    private fun scorer() = StrumScorer(beats, beatSeconds = 1.0)
    private val wrong = StrumCheck.Wrong(listOf(207.7), listOf(GuitarString.THIRD))

    @Test
    fun `within 150 ms of the beat is in time and further is early or late`() {
        val s = scorer()
        assertEquals(0, s.strum(4.14, StrumCheck.Correct))
        assertEquals(1, s.strum(4.84, StrumCheck.Correct))
        assertEquals(2, s.strum(6.2, StrumCheck.Correct))
        assertEquals(3, s.strum(6.87, wrong))
        assertEquals(listOf(BeatResult.RIGHT, BeatResult.EARLY, BeatResult.LATE, BeatResult.WRONG_CHORD), s.beats)
        assertEquals(1, s.onTimeAndRight)
        assertTrue(s.done)
    }

    @Test
    fun `the first strum of a beat decides it and strums far from any beat are ignored`() {
        val s = scorer()
        s.strum(5.3, StrumCheck.Correct)               // late for beat 2
        assertNull(s.strum(5.02, StrumCheck.Correct))   // same beat: ignored
        assertNull(s.strum(1.0, StrumCheck.Correct))    // during the bar to get ready
        assertNull(s.strum(9.0, StrumCheck.Correct))    // after the last beat
        assertEquals(BeatResult.LATE, s.beats[1])
    }

    @Test
    fun `a beat with no strum is missed only once its check could no longer arrive`() {
        val s = scorer()
        s.passTime(4.0 + StrumTiming.TOLERANCE_SECONDS + StrumTiming.RESULT_DELAY_SECONDS - 0.01)
        assertEquals(BeatResult.PENDING, s.beats[0])
        s.passTime(4.0 + StrumTiming.TOLERANCE_SECONDS + StrumTiming.RESULT_DELAY_SECONDS + 0.01)
        assertEquals(BeatResult.MISSED, s.beats[0])
        assertEquals(BeatResult.PENDING, s.beats[1])
    }
}
