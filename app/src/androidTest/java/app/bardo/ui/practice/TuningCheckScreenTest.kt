package app.bardo.ui.practice

import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.bardo.R
import app.bardo.domain.GuitarString
import app.bardo.domain.audio.PitchDetector
import app.bardo.domain.audio.PitchReading
import app.bardo.tutoring.practice.TuningCheckController
import app.bardo.ui.theme.BardoTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** The tuning check of lesson 3, with a pretend microphone, on a real Android screen. */
@RunWith(AndroidJUnit4::class)
class TuningCheckScreenTest {

    @get:Rule
    val rule = createComposeRule()

    private fun text(id: Int, vararg args: Any) =
        InstrumentationRegistry.getInstrumentation().targetContext.getString(id, *args)

    private class FakeMic : PitchDetector {
        @Volatile var listener: PitchDetector.Listener? = null
        override fun start(listener: PitchDetector.Listener) { this.listener = listener }
        override fun stop() { listener = null }
    }

    private val mic = FakeMic()
    private val check = TuningCheckController(mic)
    private var continued = 0

    private fun open(number: Int) = GuitarString.entries.first { it.number == number }.openFrequencyHz

    private fun pluck(hz: Double) {
        mic.listener!!.onReading(PitchReading(null, -60.0))
        repeat(6) { mic.listener?.onReading(PitchReading(hz, -20.0)) } // a string rings for a while; the mic may close at the end
        rule.waitForIdle()
    }

    private fun show() {
        rule.setContent {
            BardoTheme {
                val state by check.state.collectAsState()
                TuningCheckScreen(
                    state = state, hasMic = true, micDenied = false, onAllowMic = {},
                    onCheckAgain = check::checkAgain, onContinue = { continued++ },
                )
            }
        }
        rule.runOnIdle { check.start() }
    }

    @Test
    fun anOutOfTuneStringIsShownAndCheckedAgain() {
        show()
        rule.onNodeWithText(text(R.string.tuning_check_play_now, 6)).assertIsDisplayed()
        pluck(open(6))
        pluck(open(5) * 1.05)               // 5th about 85 cents sharp
        listOf(4, 3, 2, 1).forEach { pluck(open(it)) }

        rule.onNodeWithText(text(R.string.tuning_check_out_of_tune)).performScrollTo().assertIsDisplayed()
        assertEquals(5, rule.onAllNodesWithText(text(R.string.tuning_check_in_tune)).fetchSemanticsNodes().size)
        rule.onNodeWithText(text(R.string.tuning_check_again)).performScrollTo().performClick()
        rule.onNodeWithText(text(R.string.tuning_check_play_now, 5)).performScrollTo().assertIsDisplayed()

        pluck(open(5))
        rule.onNodeWithText(text(R.string.tuning_check_passed)).performScrollTo().assertIsDisplayed()
        rule.onNodeWithText(text(R.string.tuning_check_continue)).performScrollTo().performClick()
        assertEquals(1, continued)
    }
}
