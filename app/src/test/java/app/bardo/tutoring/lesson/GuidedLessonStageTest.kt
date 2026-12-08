package app.bardo.tutoring.lesson

import app.bardo.tutoring.lesson.GuidedLessonStage.DEMONSTRATION
import app.bardo.tutoring.lesson.GuidedLessonStage.FINGER_PLACEMENT
import app.bardo.tutoring.lesson.GuidedLessonStage.GUIDED_PRACTICE
import app.bardo.tutoring.lesson.GuidedLessonStage.OBJECTIVE
import app.bardo.tutoring.lesson.GuidedLessonStage.PLAY_ALONG
import app.bardo.tutoring.lesson.GuidedLessonStage.RESULT
import app.bardo.tutoring.lesson.GuidedLessonStage.SUMMARY
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** The order of the guided lesson 3. */
class GuidedLessonStageTest {

    @Test
    fun `seven stages, the result right after the guided practice and before the play-along`() {
        assertEquals(listOf(OBJECTIVE, DEMONSTRATION, FINGER_PLACEMENT, GUIDED_PRACTICE, RESULT, PLAY_ALONG, SUMMARY), GuidedLessonStage.entries)
        assertEquals(7, GuidedLessonStage.COUNT)
        assertEquals(1, OBJECTIVE.number)
        assertEquals(7, SUMMARY.number)
    }

    @Test
    fun `with an attempt, next and previous walk every stage`() {
        val forward = generateSequence(OBJECTIVE) { GuidedLessonStage.next(it, hasResult = true) }.toList()
        assertEquals(GuidedLessonStage.entries, forward)
        val back = generateSequence(SUMMARY) { GuidedLessonStage.previous(it, hasResult = true) }.toList()
        assertEquals(GuidedLessonStage.entries.reversed(), back)
    }

    @Test
    fun `without an attempt the result is skipped both ways`() {
        assertEquals(PLAY_ALONG, GuidedLessonStage.next(GUIDED_PRACTICE, hasResult = false))
        assertEquals(GUIDED_PRACTICE, GuidedLessonStage.previous(PLAY_ALONG, hasResult = false))
    }

    @Test
    fun `nothing before the objective and nothing after the summary`() {
        assertNull(GuidedLessonStage.previous(OBJECTIVE, hasResult = true))
        assertNull(GuidedLessonStage.next(SUMMARY, hasResult = true))
    }
}
