package app.bardo.tutoring.lesson

import app.bardo.learner.lesson.LessonProgressStore
import app.bardo.learner.lesson.TutorialProgressStore
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PartsProgressUseCaseTest {

    private class MemoryTutorials : TutorialProgressStore {
        val all = mutableSetOf<String>()
        override fun marks() = all.toSet()
        override fun add(mark: String) { all += mark }
    }

    private class MemoryLessons : LessonProgressStore {
        val all = mutableSetOf<Int>()
        override fun completed() = all.toSet()
        override fun markCompleted(number: Int) { all += number }
    }

    private val tutorials = MemoryTutorials()
    private val lessons = MemoryLessons()
    private val useCase = PartsProgressUseCase(tutorials, lessons)

    @Test
    fun `records what the student did and reads it back`() = runBlocking {
        useCase.videoWatched(PartsTutorial.BODY)
        val p = useCase.exerciseDone(PartsTutorial.BODY)
        assertEquals(1, p.stars)
        assertEquals(p, useCase.load())
    }

    @Test
    fun `the third star completes lesson 1`() = runBlocking {
        useCase.videoWatched(PartsTutorial.BODY)
        useCase.exerciseDone(PartsTutorial.BODY)
        useCase.videoWatched(PartsTutorial.HEAD_AND_NECK)
        assertEquals(emptySet<Int>(), lessons.all)
        useCase.videoWatched(PartsTutorial.SUPPORT)
        assertTrue(LessonId.LESSON_1.number in lessons.all)
    }
}
