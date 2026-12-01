package app.bardo.ui.tuner

import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.bardo.R
import app.bardo.domain.GuitarString
import app.bardo.domain.tuning.TunerState
import app.bardo.ui.theme.BardoTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** The four Figma states of the tuner and the choice of string, on a real Android screen. */
@RunWith(AndroidJUnit4::class)
class TunerScreenTest {

    @get:Rule
    val rule = createComposeRule()

    private fun text(id: Int, vararg args: Any) =
        InstrumentationRegistry.getInstrumentation().targetContext.getString(id, *args)

    private val chosen = mutableListOf<GuitarString>()

    private fun show(state: TunerState, hasMic: Boolean = true) = rule.setContent {
        BardoTheme {
            TunerScreen(
                state = state, hasMic = hasMic, micDenied = false,
                onBack = {}, onSelect = { chosen += it }, onAllowMic = {}, onHowTo = {}, onPractice = {},
            )
        }
    }

    @Test
    fun withoutSoundItAsksToPlayTheString() {
        show(TunerState(GuitarString.FOURTH))
        rule.onNodeWithText(text(R.string.tuner_play_string, text(R.string.tuner_string_4))).assertExists()
        rule.onNodeWithText(text(R.string.tuner_practice)).assertDoesNotExist()
    }

    @Test
    fun aHighStringAsksToGoDown() {
        show(TunerState(GuitarString.FOURTH, cents = 30.0))
        rule.onNodeWithText(text(R.string.tuner_go_down)).assertExists()
    }

    @Test
    fun aLowStringAsksToGoUp() {
        show(TunerState(GuitarString.FOURTH, cents = -30.0))
        rule.onNodeWithText(text(R.string.tuner_go_up)).assertExists()
    }

    @Test
    fun aTunedStringShowsIssoMesmoAndPraticar() {
        show(TunerState(GuitarString.FOURTH, cents = 2.0))
        rule.onNodeWithText(text(R.string.tuner_in_tune)).assertExists()
        rule.onNodeWithText(text(R.string.tuner_practice)).assertExists()
    }

    @Test
    fun theStringBeingTunedIsSelectedAndAPegChoosesAnother() {
        show(TunerState(GuitarString.FOURTH))
        rule.onNodeWithContentDescription(text(R.string.tuner_peg_description, 4, text(R.string.tuner_string_4))).assertIsSelected()
        rule.onNodeWithContentDescription(text(R.string.tuner_peg_description, 2, text(R.string.tuner_string_2))).performClick()
        assertEquals(listOf(GuitarString.SECOND), chosen)
    }

    @Test
    fun withoutMicrophoneItExplainsWhy() {
        show(TunerState(), hasMic = false)
        rule.onNodeWithText(text(R.string.tuner_mic_needed)).assertExists()
        rule.onNodeWithText(text(R.string.practice_mic_allow)).assertExists()
    }
}
