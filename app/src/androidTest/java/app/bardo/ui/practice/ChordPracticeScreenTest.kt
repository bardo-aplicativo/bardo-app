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
import app.bardo.domain.ChordCatalog
import app.bardo.domain.audio.PitchDetector
import app.bardo.domain.audio.PitchReading
import app.bardo.tutoring.MasteryLevel
import app.bardo.tutoring.practice.ChordPracticeController
import app.bardo.ui.theme.BardoTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** The six strings of Mi menor, played into a pretend microphone, shown on a real Android screen. */
@RunWith(AndroidJUnit4::class)
class ChordPracticeScreenTest {

    @get:Rule
    val rule = createComposeRule()

    private fun text(id: Int, vararg args: Any) =
        InstrumentationRegistry.getInstrumentation().targetContext.getString(id, *args)

    private class FakeMic : PitchDetector {
        @Volatile var listener: PitchDetector.Listener? = null
        override fun start(listener: PitchDetector.Listener) { this.listener = listener }
        override fun stop() { listener = null }
    }

    private val em = ChordCatalog.E_MINOR
    private val mic = FakeMic()
    private val practice = ChordPracticeController(em, mic, CoroutineScope(Dispatchers.Main), recordAttempt = { MasteryLevel.LEARNING })

    private fun pluck(hz: Double?) {
        mic.listener!!.onReading(PitchReading(null, -60.0))
        if (hz == null) repeat(25) { mic.listener!!.onReading(PitchReading(null, -20.0)) }
        else mic.listener!!.onReading(PitchReading(hz, -20.0))
        rule.waitForIdle()
    }

    private fun show() {
        rule.setContent {
            BardoTheme {
                val state by practice.state.collectAsState()
                ChordPracticeScreen(
                    state = state, hasMic = true, micDenied = false, onAllowMic = {},
                    onNext = practice::next, onRepeat = practice::repeat, onSkip = practice::skip,
                    onTryAgain = { practice.restart(); practice.start() },
                )
            }
        }
        rule.runOnIdle { practice.start() }
    }

    @Test
    fun theStringsShowFromSixthToFirstWithTheOpenOnesMarked() {
        show()
        rule.onNodeWithText(text(R.string.practice_string_name, 6, "Mi")).performScrollTo().assertIsDisplayed()
        rule.onNodeWithText(text(R.string.practice_string_fretted, 2, 2)).performScrollTo().assertIsDisplayed()
        rule.onNodeWithText(text(R.string.practice_string_fretted, 2, 3)).performScrollTo().assertIsDisplayed()
        assertEquals(4, rule.onAllNodesWithText(text(R.string.practice_string_open)).fetchSemanticsNodes().size)
        rule.onNodeWithText(text(R.string.practice_play_now, 6)).performScrollTo().assertIsDisplayed()
        rule.onNodeWithText(text(R.string.practice_listening)).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun theMiMenorVideoStartsClosed() {
        show()
        rule.onNodeWithText(text(R.string.practice_video_show)).assertIsDisplayed()
        assertEquals(0, rule.onAllNodesWithText(text(R.string.practice_video_mic_paused)).fetchSemanticsNodes().size)
    }

    @Test
    fun eachStringSaysWhatCameOutAndTheSummaryShowsTheBand() {
        show()
        val heard = listOf(
            em.playOrder[0].expectedFrequencyHz * 2,  // 6th: octave above, accepted
            null,                                     // 5th: muted
            em.playOrder[2].expectedFrequencyHz,
            em.playOrder[3].expectedFrequencyHz,
            em.playOrder[4].expectedFrequencyHz,
            em.playOrder[5].expectedFrequencyHz,
        )
        heard.forEachIndexed { i, hz ->
            pluck(hz)
            if (i == 1) rule.onNodeWithText(text(R.string.practice_feedback_muted)).assertIsDisplayed()
            rule.onNodeWithText(text(R.string.practice_next)).performScrollTo().performClick()
        }
        assertEquals(5, rule.onAllNodesWithText(text(R.string.practice_feedback_correct)).fetchSemanticsNodes().size)
        rule.onNodeWithText(text(R.string.practice_short_muted)).assertIsDisplayed()
        rule.onNodeWithText(text(R.string.practice_summary, 5, 6)).performScrollTo().assertIsDisplayed()
        rule.onNodeWithText(text(R.string.practice_summary_wrong)).performScrollTo().assertIsDisplayed()
        rule.onNodeWithText(text(R.string.mastery_band_learning)).performScrollTo().assertIsDisplayed()
    }
}
