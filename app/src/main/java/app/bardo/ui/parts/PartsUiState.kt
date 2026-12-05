package app.bardo.ui.parts

import app.bardo.tutoring.lesson.PartsExerciseAnswer
import app.bardo.tutoring.lesson.PartsProgress
import app.bardo.tutoring.lesson.PartsTutorial

/**
 * What "Partes do violão" shows, and which screen comes after which (decided on 2026-12-04):
 *
 * - card or "Assistir" -> video -> "Sua vez!";
 * - "Sua vez!": "Clique aqui" plays the video again; "Estou pronto!" goes to the exercise, or back to
 *   the cards when the tutorial has none;
 * - "Exercícios" -> the exercise; right answer -> "Continuar" -> "Lição Concluída!";
 *   wrong answer -> "Tentar novamente" or "Prefiro rever o conteúdo" (the video);
 * - "Lição Concluída!": "Voltar ao início" (the cards) or "Próxima aula" (the next video).
 *
 * [pages] is the way back: the phone's Back button goes to the page before.
 */
data class PartsUiState(
    val progress: PartsProgress = PartsProgress(),
    val pages: List<PartsPage> = listOf(PartsPage.Module),
    val message: PartsMessage? = null,
) {
    val page: PartsPage get() = pages.last()

    /** A card or its "Assistir". */
    fun watch(tutorial: PartsTutorial) =
        if (progress.isUnlocked(tutorial)) push(PartsPage.Video(tutorial)) else copy(message = PartsMessage.LOCKED)

    /** "Exercícios" of a card. */
    fun exercises(tutorial: PartsTutorial) = when {
        !progress.isUnlocked(tutorial) -> copy(message = PartsMessage.LOCKED)
        !tutorial.hasExercise -> copy(message = PartsMessage.NO_EXERCISES)
        else -> push(PartsPage.Exercise(tutorial))
    }

    /** The video played to the end. */
    fun videoEnded(tutorial: PartsTutorial) = replaceTop(PartsPage.YourTurn(tutorial))

    /** "Clique aqui" on "Sua vez!", or "Prefiro rever o conteúdo". */
    fun watchAgain(tutorial: PartsTutorial) = replaceTop(PartsPage.Video(tutorial))

    /** "Estou pronto!". */
    fun ready(tutorial: PartsTutorial) =
        if (tutorial.hasExercise) replaceTop(PartsPage.Exercise(tutorial)) else toModule()

    fun choose(answer: PartsExerciseAnswer) = updateExercise { it.copy(state = it.state.choose(answer)) }

    fun showFeedback() = updateExercise { it.copy(state = it.state.showFeedback()) }

    /** "Tentar novamente". */
    fun retry() = updateExercise { it.copy(state = it.state.retry()) }

    /** "Continuar" after the right answer. */
    fun exerciseDone(tutorial: PartsTutorial) = replaceTop(PartsPage.Done(tutorial))

    /** "Voltar ao início". */
    fun toModule() = copy(pages = listOf(PartsPage.Module))

    /** "Próxima aula": the video of the next tutorial, if it is open. */
    fun nextLesson(tutorial: PartsTutorial): PartsUiState {
        val next = tutorial.next ?: return toModule()
        return if (progress.isUnlocked(next)) copy(pages = listOf(PartsPage.Module, PartsPage.Video(next))) else toModule()
    }

    /** The phone's Back button; null when leaving "Partes do violão". */
    fun back(): PartsUiState? = if (pages.size <= 1) null else copy(pages = pages.dropLast(1))

    private fun push(page: PartsPage) = copy(pages = pages + page)

    private fun replaceTop(page: PartsPage) = copy(pages = pages.dropLast(1) + page)

    private fun updateExercise(change: (PartsPage.Exercise) -> PartsPage.Exercise): PartsUiState {
        val current = page as? PartsPage.Exercise ?: return this
        return replaceTop(change(current))
    }
}
