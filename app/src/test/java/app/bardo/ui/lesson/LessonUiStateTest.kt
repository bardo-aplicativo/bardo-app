package app.bardo.ui.lesson

import app.bardo.tutoring.lesson.LessonCatalog
import app.bardo.tutoring.lesson.LessonId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** "Próximo" and "Voltar" through a lesson, and every step has its text and picture. */
class LessonUiStateTest {

    private val start = LessonUiState(LessonId.LESSON_1, LessonCatalog.steps(LessonId.LESSON_1))

    @Test
    fun `next goes forward until the last screen and back returns`() {
        var s = start
        assertTrue(s.isFirst)
        repeat(10) { s = s.next() }
        assertTrue(s.isLast)
        assertEquals(s.steps.lastIndex, s.index)
        s = s.back()
        assertFalse(s.isLast)
        repeat(10) { s = s.back() }
        assertTrue(s.isFirst)
    }

    @Test
    fun `every step of lessons 1 and 2 has its own title and text`() {
        val all = LessonCatalog.steps(LessonId.LESSON_1) + LessonCatalog.steps(LessonId.LESSON_2)
        assertEquals(all.size, all.map { it.content.title }.toSet().size)
        assertEquals(all.size, all.map { it.content.body }.toSet().size)
    }
}
