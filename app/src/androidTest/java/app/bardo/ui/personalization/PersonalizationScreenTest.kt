package app.bardo.ui.personalization

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.bardo.R
import app.bardo.tutoring.personalization.PersonalizationAnswers
import app.bardo.tutoring.personalization.SelfReportedLevel
import app.bardo.ui.theme.BardoTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Goes through "Personalizando o Bardo" on a real Android screen, tapping like a student. */
@RunWith(AndroidJUnit4::class)
class PersonalizationScreenTest {

    @get:Rule
    val rule = createComposeRule()

    private fun text(id: Int) = InstrumentationRegistry.getInstrumentation().targetContext.getString(id)

    private fun tap(id: Int) {
        rule.onNodeWithText(text(id)).performClick()
        rule.waitForIdle()
    }

    /** The real state logic, without the ViewModel: answers end up in [saved]. */
    private fun showQuestionnaire(saved: MutableList<PersonalizationAnswers>) = rule.setContent {
        var state by remember { mutableStateOf(PersonalizationUiState()) }
        BardoTheme {
            PersonalizationScreen(
                state = state,
                onStart = { state = state.start() },
                onExperience = { state = state.withExperience(it) },
                onLevel = { state = state.withLevel(it) },
                onGoal = { state = state.withGoal(it) },
                onDailyTime = { state = state.withDailyTime(it) },
                onWeeklyDays = { state = state.withWeeklyDays(it) },
                onReminder = { wants -> state.answersWith(wants)?.let(saved::add) },
                onBack = { state.previous()?.let { state = it } },
            )
        }
    }

    @Test
    fun answeringEveryQuestionReachesTheReminder() {
        val saved = mutableListOf<PersonalizationAnswers>()
        showQuestionnaire(saved)

        rule.onNodeWithText(text(R.string.personalization_intro_title)).assertIsDisplayed()
        tap(R.string.personalization_intro_start)
        rule.onNodeWithText(text(R.string.personalization_experience_title)).assertIsDisplayed()
        tap(R.string.personalization_experience_never)
        // "Nunca toquei" skips "Qual é o seu nível?" (Figma "Fluxos", part 2).
        rule.onNodeWithText(text(R.string.personalization_goal_title)).assertIsDisplayed()
        tap(R.string.personalization_goal_chords)
        tap(R.string.personalization_daily_15_to_30_minutes)
        tap(R.string.personalization_weekly_every_day)
        rule.onNodeWithText(text(R.string.personalization_reminder_question)).assertIsDisplayed()
        assertTrue(saved.isEmpty())

        tap(R.string.personalization_reminder_yes)
        assertEquals(1, saved.size)
        assertTrue(saved.single().wantsReminder)
        assertEquals(SelfReportedLevel.BEGINNER, saved.single().level)
    }

    @Test
    fun theArrowGoesBackOneQuestion() {
        showQuestionnaire(mutableListOf())
        tap(R.string.personalization_intro_start)
        tap(R.string.personalization_experience_sometimes)
        rule.onNodeWithText(text(R.string.personalization_level_title)).assertIsDisplayed()

        rule.onNodeWithContentDescription(text(R.string.back)).performClick()
        rule.waitForIdle()
        rule.onNodeWithText(text(R.string.personalization_experience_title)).assertIsDisplayed()
    }

    @Test
    fun sayingNoToTheReminderIsKept() {
        val saved = mutableListOf<PersonalizationAnswers>()
        showQuestionnaire(saved)
        tap(R.string.personalization_intro_start)
        tap(R.string.personalization_experience_often)
        tap(R.string.personalization_level_intermediate)
        tap(R.string.personalization_goal_songs)
        tap(R.string.personalization_daily_not_sure)
        tap(R.string.personalization_weekly_one_day)
        tap(R.string.personalization_reminder_no)
        assertFalse(saved.single().wantsReminder)
    }
}
