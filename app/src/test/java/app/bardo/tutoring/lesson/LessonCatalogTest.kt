package app.bardo.tutoring.lesson

import app.bardo.learner.lesson.LessonProgressStore
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The content of lessons 1 and 2 (CLAUDE.md, section 11) and "Concluir aula". */
class LessonCatalogTest {

    @Test
    fun `lesson 1 goes from the parts of the guitar to the posture`() {
        val steps = LessonCatalog.steps(LessonId.LESSON_1)
        assertEquals(LessonStep.PARTS_INTRO, steps.first())
        assertEquals(LessonStep.POSTURE, steps.last())
    }

    @Test
    fun `lesson 2 covers strings, reading the diagram and tuning, in this order`() {
        assertEquals(
            listOf(
                LessonStep.STRINGS_NUMBERS, LessonStep.READING_FRETS, LessonStep.READING_FINGERS,
                LessonStep.READING_OPEN_AND_MUTED, LessonStep.TUNING_WHY, LessonStep.TUNING_HOW,
            ),
            LessonCatalog.steps(LessonId.LESSON_2),
        )
    }

    @Test
    fun `every step belongs to exactly one lesson and lesson 3 has no text steps`() {
        val used = LessonCatalog.steps(LessonId.LESSON_1) + LessonCatalog.steps(LessonId.LESSON_2)
        assertEquals(LessonStep.entries.toSet(), used.toSet())
        assertEquals(used.size, used.toSet().size)
        assertTrue(LessonCatalog.steps(LessonId.LESSON_3).isEmpty())
    }

    private class MemoryStore : LessonProgressStore {
        val done = mutableSetOf<Int>()
        override fun completed() = done.toSet()
        override fun markCompleted(number: Int) { done += number }
    }

    @Test
    fun `completing lesson 1 marks only lesson 1`() = runBlocking {
        val store = MemoryStore()
        CompleteLessonUseCase(store)(LessonId.LESSON_1)
        assertEquals(setOf(1), store.done)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `lesson 3 is not completed by a button`() = runBlocking {
        CompleteLessonUseCase(MemoryStore())(LessonId.LESSON_3)
    }
}
