package app.bardo.tutoring.lesson

import android.content.Context
import app.bardo.learner.lesson.LessonProgressStore
import app.bardo.learner.lesson.LessonProgressStores
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * "Concluir aula" (decided on 2026-12-01): the student taps the button on the last screen of
 * lesson 1 or 2. Only marks the lesson as completed: it never touches the BKT (CLAUDE.md, section 11).
 */
class CompleteLessonUseCase(private val store: LessonProgressStore) {

    suspend operator fun invoke(lesson: LessonId) = withContext(Dispatchers.IO) {
        require(lesson != LessonId.LESSON_3) { "lesson 3 is completed by the practice, not by a button" }
        store.markCompleted(lesson.number)
    }

    companion object {
        fun forAccount(context: Context, email: String) = CompleteLessonUseCase(LessonProgressStores.forAccount(context, email))
    }
}
