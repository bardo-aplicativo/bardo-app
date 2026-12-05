package app.bardo.ui.parts

import app.bardo.tutoring.lesson.ExerciseState
import app.bardo.tutoring.lesson.PartsExerciseAnswer
import app.bardo.tutoring.lesson.PartsProgress
import app.bardo.tutoring.lesson.PartsTutorial.BODY
import app.bardo.tutoring.lesson.PartsTutorial.HEAD_AND_NECK
import app.bardo.tutoring.lesson.PartsTutorial.SUPPORT
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PartsUiStateTest {

    private val bodyDone = PartsProgress().withWatched(BODY).withExerciseDone(BODY)

    @Test
    fun `the first video, then Sua vez, then the exercise`() {
        var s = PartsUiState().watch(BODY)
        assertEquals(PartsPage.Video(BODY), s.page)
        s = s.videoEnded(BODY)
        assertEquals(PartsPage.YourTurn(BODY), s.page)
        s = s.ready(BODY)
        assertEquals(PartsPage.Exercise(BODY), s.page)
        // Back from the exercise goes to the cards, not to the video.
        assertEquals(PartsPage.Module, s.back()!!.page)
    }

    @Test
    fun `Clique aqui plays the video again`() {
        val s = PartsUiState().watch(BODY).videoEnded(BODY).watchAgain(BODY)
        assertEquals(listOf(PartsPage.Module, PartsPage.Video(BODY)), s.pages)
    }

    @Test
    fun `without an exercise, Estou pronto goes back to the cards`() {
        val s = PartsUiState(progress = bodyDone).watch(HEAD_AND_NECK).videoEnded(HEAD_AND_NECK).ready(HEAD_AND_NECK)
        assertEquals(listOf(PartsPage.Module), s.pages)
    }

    @Test
    fun `a locked tutorial says so and opens nothing`() {
        val s = PartsUiState().watch(HEAD_AND_NECK)
        assertEquals(listOf(PartsPage.Module), s.pages)
        assertEquals(PartsMessage.LOCKED, s.message)
        assertEquals(PartsMessage.LOCKED, PartsUiState().exercises(SUPPORT).message)
    }

    @Test
    fun `only O corpo do violao has exercises`() {
        assertEquals(PartsPage.Exercise(BODY), PartsUiState().exercises(BODY).page)
        assertEquals(PartsMessage.NO_EXERCISES, PartsUiState(progress = bodyDone).exercises(HEAD_AND_NECK).message)
    }

    @Test
    fun `a wrong answer can go back to the video`() {
        val s = PartsUiState().exercises(BODY).choose(PartsExerciseAnswer.BACK).showFeedback()
        assertEquals(ExerciseState.Phase.FEEDBACK, (s.page as PartsPage.Exercise).state.phase)
        assertEquals(PartsPage.Video(BODY), s.watchAgain(BODY).page)
        assertEquals(PartsPage.Exercise(BODY), s.retry().page)
    }

    @Test
    fun `Licao Concluida leads to the start or to the next video`() {
        val done = PartsUiState(progress = bodyDone).exercises(BODY).exerciseDone(BODY)
        assertEquals(PartsPage.Done(BODY), done.page)
        assertEquals(listOf(PartsPage.Module), done.toModule().pages)
        assertEquals(listOf(PartsPage.Module, PartsPage.Video(HEAD_AND_NECK)), done.nextLesson(BODY).pages)
        // Without the star (exercise done, video never watched), the next tutorial stays closed.
        val noStar = PartsUiState().exercises(BODY).exerciseDone(BODY)
        assertEquals(listOf(PartsPage.Module), noStar.nextLesson(BODY).pages)
    }

    @Test
    fun `Back from the cards leaves`() {
        assertNull(PartsUiState().back())
    }
}
