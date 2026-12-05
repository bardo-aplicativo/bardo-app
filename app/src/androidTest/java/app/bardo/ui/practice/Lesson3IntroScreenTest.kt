package app.bardo.ui.practice

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.bardo.R
import app.bardo.ui.theme.BardoTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Lesson 3 opens on the Mi menor video and asks "Agora vamos para a prática?" before the practice. */
@RunWith(AndroidJUnit4::class)
class Lesson3IntroScreenTest {

    @get:Rule
    val rule = createComposeRule()

    private fun text(id: Int) = InstrumentationRegistry.getInstrumentation().targetContext.getString(id)

    @Test
    fun goingToPracticeAsksFirstAndVoltarStaysOnTheVideo() {
        val asking = mutableStateOf(false)
        var continued = 0
        rule.setContent {
            BardoTheme {
                Lesson3IntroScreen(
                    askingToPractice = asking.value,
                    onGoToPractice = { asking.value = true },
                    onStay = { asking.value = false },
                    onContinue = { continued++ },
                    onExit = {},
                )
            }
        }
        rule.onNodeWithText(text(R.string.lesson3_go_to_practice)).performScrollTo().performClick()
        rule.onNodeWithText(text(R.string.lesson3_ready_title)).assertIsDisplayed()
        rule.onNodeWithText(text(R.string.lesson3_ready_stay)).performClick()
        rule.waitForIdle()
        assertEquals(false, asking.value)

        rule.onNodeWithText(text(R.string.lesson3_go_to_practice)).performScrollTo().performClick()
        rule.onNodeWithText(text(R.string.lesson3_ready_continue)).performClick()
        assertEquals(1, continued)
    }
}
