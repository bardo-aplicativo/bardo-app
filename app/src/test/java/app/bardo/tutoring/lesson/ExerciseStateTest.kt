package app.bardo.tutoring.lesson

import app.bardo.tutoring.lesson.ExerciseState.Phase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExerciseStateTest {

    @Test
    fun `Cavalete is the right answer`() {
        assertEquals(listOf(PartsExerciseAnswer.BRIDGE), PartsExerciseAnswer.entries.filter { it.correct })
    }

    @Test
    fun `a right answer shows its colour, then Isso mesmo`() {
        val showing = ExerciseState().choose(PartsExerciseAnswer.BRIDGE)
        assertEquals(Phase.SHOWING_ANSWER, showing.phase)
        assertTrue(showing.isRight)
        assertEquals(Phase.FEEDBACK, showing.showFeedback().phase)
    }

    @Test
    fun `a wrong answer can be tried again`() {
        val feedback = ExerciseState().choose(PartsExerciseAnswer.ROSETTE).showFeedback()
        assertFalse(feedback.isRight)
        assertEquals(ExerciseState(), feedback.retry())
    }

    @Test
    fun `a second tap while the colour shows changes nothing`() {
        val showing = ExerciseState().choose(PartsExerciseAnswer.ROSETTE)
        assertEquals(showing, showing.choose(PartsExerciseAnswer.BRIDGE))
    }

    @Test
    fun `the card only comes after an answer`() {
        assertEquals(ExerciseState(), ExerciseState().showFeedback())
    }
}
