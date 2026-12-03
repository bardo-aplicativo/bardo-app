package app.bardo.ui.onboarding

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.bardo.R
import app.bardo.ui.theme.BardoTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** The welcome screens move on only with "Avançar" (decided on 2026-12-03). */
@RunWith(AndroidJUnit4::class)
class OnboardingScreenTest {

    @get:Rule
    val rule = createComposeRule()

    private fun text(id: Int) = InstrumentationRegistry.getInstrumentation().targetContext.getString(id)

    private var finished = 0

    private fun show() = rule.setContent { BardoTheme { OnboardingScreen(onFinished = { finished++ }) } }

    @Test
    fun swipingSidewaysDoesNotMoveOn() {
        show()
        rule.onNodeWithText(text(R.string.onboarding_1_title)).assertIsDisplayed()
        rule.onRoot().performTouchInput { swipeLeft() }
        rule.waitForIdle()
        rule.onNodeWithText(text(R.string.onboarding_1_title)).assertIsDisplayed()
        assertEquals(0, finished)
    }

    @Test
    fun tappingTheTextDoesNotMoveOn() {
        show()
        rule.onNodeWithText(text(R.string.onboarding_1_title)).performClick()
        rule.waitForIdle()
        rule.onNodeWithText(text(R.string.onboarding_1_title)).assertIsDisplayed()
    }

    @Test
    fun avancarGoesThroughTheThreeScreensAndThenToSignUp() {
        show()
        rule.onNodeWithText(text(R.string.onboarding_next)).assertIsDisplayed().performClick()
        rule.waitForIdle()
        rule.onNodeWithText(text(R.string.onboarding_2_title), substring = true).assertIsDisplayed()
        rule.onNodeWithText(text(R.string.onboarding_next)).performClick()
        rule.waitForIdle()
        rule.onNodeWithText(text(R.string.onboarding_3_title), substring = true).assertIsDisplayed()
        assertEquals(0, finished)
        rule.onNodeWithText(text(R.string.onboarding_next)).performClick()
        rule.waitForIdle()
        assertEquals(1, finished)
    }
}
