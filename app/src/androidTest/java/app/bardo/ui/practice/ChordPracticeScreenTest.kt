package app.bardo.ui.practice

import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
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
import org.junit.rules.Timeout
import org.junit.runner.RunWith

/** The six strings of Mi menor, played into a pretend microphone, shown on a real Android screen. */
@RunWith(AndroidJUnit4::class)
class ChordPracticeScreenTest {

    /** A stuck test fails after 2 minutes instead of holding the whole run until the CI gives up. */
    @get:Rule(order = 0)
    val timeout: Timeout = Timeout.seconds(120)

    @get:Rule(order = 1)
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
    private var band = MasteryLevel.LEARNING
    private val practice = ChordPracticeController(em, mic, CoroutineScope(Dispatchers.Main), recordAttempt = { band })

    private fun pluck(hz: Double?) {
        mic.listener!!.onReading(PitchReading(null, -60.0))
        if (hz == null) repeat(25) { mic.listener!!.onReading(PitchReading(null, -20.0)) }
        else repeat(6) { mic.listener?.onReading(PitchReading(hz, -20.0)) } // a string rings for a while; the mic may close at the end
        rule.waitForIdle()
    }

    private var videoAsked = 0
    private var helpAsked = 0
    private var paused = false

    private fun show() {
        rule.setContent {
            BardoTheme {
                val state by practice.state.collectAsState()
                ChordPracticeScreen(
                    state = state, hasMic = true, micDenied = false, onAllowMic = {},
                    onNext = practice::next, onRepeat = practice::repeat, onSkip = practice::skip,
                    onTryAgain = { practice.restart(); practice.start() },
                    onWatchVideo = { videoAsked++ },
                    paused = paused,
                    onPause = { paused = true; practice.pause() },
                    onNeedHelp = { helpAsked++; practice.dismissHelp() },
                    onKeepTrying = practice::dismissHelp,
                )
            }
        }
        rule.runOnIdle { practice.start() }
    }

    private fun neck() = rule.onNodeWithContentDescription(text(R.string.practice_string_name, 6, "Mi"), substring = true)

    @Test
    fun theNeckShowsTheStringsFromSixthToFirstWithTheOpenOnesMarked() {
        show()
        neck().assertIsDisplayed()
        val description = neck().fetchSemanticsNode().config[androidx.compose.ui.semantics.SemanticsProperties.ContentDescription].single()
        val sixth = text(R.string.practice_string_name, 6, "Mi") + ", " + text(R.string.practice_string_open)
        val fifth = text(R.string.practice_string_name, 5, "Si") + ", " + text(R.string.practice_string_fretted, 2, 2)
        val fourth = text(R.string.practice_string_name, 4, "Mi") + ", " + text(R.string.practice_string_fretted, 2, 3)
        listOf(sixth, fifth, fourth).forEach { assertEquals(it, true, description.contains(it)) }
        assertEquals(4, Regex(Regex.escape(text(R.string.practice_string_open))).findAll(description).count())
        rule.onNodeWithText(text(R.string.practice_play_now, 6), substring = true).performScrollTo().assertIsDisplayed()
        rule.onNodeWithText(text(R.string.practice_listening)).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun reverOVideoGoesBackToTheVideo() {
        show()
        rule.onNodeWithText(text(R.string.practice_watch_video)).performClick()
        assertEquals(1, videoAsked)
    }

    @Test
    fun eachStringSaysWhatCameOutAndTheLessonEndsWithTheBand() {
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
            if (i == 1) rule.onNodeWithText(text(R.string.practice_feedback_muted)).performScrollTo().assertIsDisplayed()
            if (i == 5) neck().assertExists().also {
                val description = it.fetchSemanticsNode().config[androidx.compose.ui.semantics.SemanticsProperties.ContentDescription].single()
                assertEquals(5, Regex(Regex.escape(text(R.string.practice_feedback_correct))).findAll(description).count())
                assertEquals(true, description.contains(text(R.string.practice_short_muted)))
            }
            rule.onNodeWithText(text(R.string.practice_next)).performScrollTo().performClick()
        }
        rule.onNodeWithText(text(R.string.lesson_complete_title_retry)).performScrollTo().assertIsDisplayed()
        rule.onNodeWithText(text(R.string.practice_summary, 5, 6)).performScrollTo().assertIsDisplayed()
        rule.onNodeWithText(text(R.string.practice_summary_wrong)).performScrollTo().assertIsDisplayed()
        rule.onNodeWithText(text(R.string.mastery_band_learning)).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun sixRightStringsEndTheLessonAsConcluded() {
        band = MasteryLevel.MASTERED
        show()
        em.playOrder.forEach { string ->
            pluck(string.expectedFrequencyHz)
            rule.onNodeWithText(text(R.string.practice_next)).performScrollTo().performClick()
        }
        rule.onNodeWithText(text(R.string.lesson_complete_title)).performScrollTo().assertIsDisplayed()
        rule.onNodeWithText(text(R.string.lesson_complete_mastered, "Em", "Mi menor")).performScrollTo().assertIsDisplayed()
        rule.onNodeWithText(text(R.string.mastery_band_mastered)).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun theScreenSaysWhatTheFigmaSaysAndShowsWhereTheFingersGo() {
        show()
        rule.onNodeWithText(text(R.string.practice_headline_listening)).performScrollTo().assertIsDisplayed()
        val fingers = text(
            R.string.practice_place_fingers,
            text(R.string.practice_place_finger_item, 2, 5, 2) + text(R.string.practice_and) + text(R.string.practice_place_finger_item, 3, 4, 2),
        )
        rule.onNodeWithText(fingers).performScrollTo().assertIsDisplayed()
        pluck(em.playOrder[0].expectedFrequencyHz)
        rule.onNodeWithText(text(R.string.practice_headline_correct)).performScrollTo().assertIsDisplayed()
        rule.onNodeWithText(text(R.string.practice_next)).performScrollTo().performClick()
        pluck(null)
        rule.onNodeWithText(text(R.string.practice_headline_not_heard)).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun threeWrongResultsInARowOfferHelp() {
        show()
        pluck(null)
        rule.onNodeWithText(text(R.string.practice_repeat)).performScrollTo().performClick()
        pluck(null)
        rule.onNodeWithText(text(R.string.practice_help_title)).assertDoesNotExist()
        rule.onNodeWithText(text(R.string.practice_repeat)).performScrollTo().performClick()
        pluck(null)
        rule.onNodeWithText(text(R.string.practice_help_title)).performScrollTo().assertIsDisplayed()
        rule.onNodeWithText(text(R.string.practice_help_need_help)).performScrollTo().performClick()
        assertEquals(1, helpAsked)
        rule.onNodeWithText(text(R.string.practice_help_title)).assertDoesNotExist()
    }

    @Test
    fun pausarClosesTheMicrophone() {
        show()
        rule.onNodeWithText(text(R.string.guided_pause)).performScrollTo().performClick()
        rule.waitForIdle()
        assertEquals(true, paused)
        assertEquals(null, mic.listener)
    }
}
