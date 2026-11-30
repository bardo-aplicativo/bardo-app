package app.bardo.ui.personalization

import app.bardo.tutoring.personalization.DailyPracticeTime
import app.bardo.tutoring.personalization.GuitarExperience
import app.bardo.tutoring.personalization.LearningGoal
import app.bardo.tutoring.personalization.PersonalizationAnswers
import app.bardo.tutoring.personalization.SelfReportedLevel
import app.bardo.tutoring.personalization.WeeklyPracticeDays
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** The order of the screens, going back, and taps that arrive late. */
class PersonalizationUiStateTest {

    private fun answeredUpToReminder() = PersonalizationUiState()
        .start()
        .withExperience(GuitarExperience.SOMETIMES)
        .withLevel(SelfReportedLevel.BASIC)
        .withGoal(LearningGoal.PLAY_SONGS)
        .withDailyTime(DailyPracticeTime.NOT_SURE_YET)
        .withWeeklyDays(WeeklyPracticeDays.EVERY_DAY)

    @Test
    fun `screens come in the Figma order`() {
        var state = PersonalizationUiState()
        assertEquals(PersonalizationStep.INTRO, state.step)
        state = state.start()
        assertEquals(PersonalizationStep.EXPERIENCE, state.step)
        state = state.withExperience(GuitarExperience.ONCE_OR_TWICE)
        assertEquals(PersonalizationStep.LEVEL, state.step)
        state = state.withLevel(SelfReportedLevel.BEGINNER)
        assertEquals(PersonalizationStep.GOAL, state.step)
        state = state.withGoal(LearningGoal.LEARN_FROM_SCRATCH)
        assertEquals(PersonalizationStep.DAILY_TIME, state.step)
        state = state.withDailyTime(DailyPracticeTime.FROM_1_TO_2_HOURS)
        assertEquals(PersonalizationStep.WEEKLY_DAYS, state.step)
        state = state.withWeeklyDays(WeeklyPracticeDays.ONE_DAY)
        assertEquals(PersonalizationStep.REMINDER, state.step)
    }

    @Test
    fun `the reminder answer completes the answers`() {
        val expected = PersonalizationAnswers(
            experience = GuitarExperience.SOMETIMES,
            level = SelfReportedLevel.BASIC,
            goal = LearningGoal.PLAY_SONGS,
            dailyTime = DailyPracticeTime.NOT_SURE_YET,
            weeklyDays = WeeklyPracticeDays.EVERY_DAY,
            wantsReminder = false,
        )
        assertEquals(expected, answeredUpToReminder().answersWith(wantsReminder = false))
    }

    @Test
    fun `a second tap on an old screen is ignored`() {
        val onLevel = PersonalizationUiState().start().withExperience(GuitarExperience.OFTEN)
        // The experience screen is fading out and gets another tap: nothing changes.
        assertEquals(onLevel, onLevel.withExperience(GuitarExperience.NEVER))
    }

    @Test
    fun `back goes one screen up and keeps the answers`() {
        val back = answeredUpToReminder().previous()!!
        assertEquals(PersonalizationStep.WEEKLY_DAYS, back.step)
        assertEquals(GuitarExperience.SOMETIMES, back.experience)
        // Answering again moves forward again.
        assertEquals(PersonalizationStep.REMINDER, back.withWeeklyDays(WeeklyPracticeDays.ONE_DAY).step)
    }

    @Test
    fun `back on the first screen leaves the questionnaire alone`() {
        assertNull(PersonalizationUiState().previous())
    }

    @Test
    fun `no answers to save before the last screen, nor twice`() {
        assertNull(PersonalizationUiState().start().answersWith(wantsReminder = true))
        assertNull(answeredUpToReminder().copy(saving = true).answersWith(wantsReminder = true))
    }

    @Test
    fun `never played skips the level and starts as a beginner`() {
        val state = PersonalizationUiState().start().withExperience(GuitarExperience.NEVER)
        assertEquals(PersonalizationStep.GOAL, state.step)
        assertEquals(SelfReportedLevel.BEGINNER, state.level)
    }

    @Test
    fun `going back after never played skips the level too`() {
        val onGoal = PersonalizationUiState().start().withExperience(GuitarExperience.NEVER)
        assertEquals(PersonalizationStep.EXPERIENCE, onGoal.previous()!!.step)
    }

    @Test
    fun `changing never played to another answer asks the level again`() {
        val back = PersonalizationUiState().start().withExperience(GuitarExperience.NEVER).previous()!!
        val state = back.withExperience(GuitarExperience.OFTEN)
        assertEquals(PersonalizationStep.LEVEL, state.step)
        assertEquals(PersonalizationStep.GOAL, state.withLevel(SelfReportedLevel.INTERMEDIATE).step)
    }

    @Test
    fun `other answers still go back through the level`() {
        val onGoal = PersonalizationUiState().start()
            .withExperience(GuitarExperience.SOMETIMES)
            .withLevel(SelfReportedLevel.BASIC)
        assertEquals(PersonalizationStep.LEVEL, onGoal.previous()!!.step)
    }
}
