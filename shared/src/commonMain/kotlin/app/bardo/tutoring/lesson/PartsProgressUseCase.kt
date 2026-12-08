package app.bardo.tutoring.lesson

import app.bardo.learner.lesson.LessonProgressStore
import app.bardo.learner.lesson.LessonProgressStores
import app.bardo.learner.lesson.TutorialProgressStore
import app.bardo.concurrency.ioDispatcher
import kotlinx.coroutines.withContext

/**
 * Reads and records the progress of "Partes do violão" ([PartsProgress]), on the phone. When the
 * third star is earned, lesson 1 counts as completed, like "Concluir aula" did before.
 */
class PartsProgressUseCase(
    private val tutorials: TutorialProgressStore,
    private val lessons: LessonProgressStore,
) {
    suspend fun load(): PartsProgress = withContext(ioDispatcher) { PartsProgress.fromMarks(tutorials.marks()) }

    /** The video of [tutorial] played to the end. */
    suspend fun videoWatched(tutorial: PartsTutorial): PartsProgress = record(PartsProgress.markWatched(tutorial))

    /** The exercise of [tutorial] was answered right. */
    suspend fun exerciseDone(tutorial: PartsTutorial): PartsProgress = record(PartsProgress.markExerciseDone(tutorial))

    private suspend fun record(mark: String) = withContext(ioDispatcher) {
        tutorials.add(mark)
        val progress = PartsProgress.fromMarks(tutorials.marks())
        if (progress.moduleOneDone) lessons.markCompleted(LessonId.LESSON_1.number)
        progress
    }

    companion object {
        fun forAccount(email: String) = PartsProgressUseCase(
            LessonProgressStores.tutorialsForAccount(email),
            LessonProgressStores.forAccount(email),
        )
    }
}
