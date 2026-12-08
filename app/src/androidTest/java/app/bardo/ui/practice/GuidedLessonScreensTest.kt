package app.bardo.ui.practice

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.bardo.R
import app.bardo.tutoring.MasteryLevel
import app.bardo.tutoring.lesson.ChordDemo
import app.bardo.tutoring.lesson.GuidedLessonStage
import app.bardo.tutoring.lesson.PlayAlong
import app.bardo.tutoring.lesson.StepPlayback
import app.bardo.tutoring.practice.PracticeStringState
import app.bardo.ui.theme.BardoTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.Timeout
import org.junit.runner.RunWith

/** The stages of the guided lesson 3 that do not use the microphone, on a real Android screen. */
@RunWith(AndroidJUnit4::class)
class GuidedLessonScreensTest {

    /** A stuck test fails after 2 minutes instead of holding the whole run until the CI gives up. */
    @get:Rule(order = 0)
    val timeout: Timeout = Timeout.seconds(120)

    @get:Rule(order = 1)
    val rule = createComposeRule()

    private fun text(id: Int, vararg args: Any) =
        InstrumentationRegistry.getInstrumentation().targetContext.getString(id, *args)

    private val eMinor = listOf(
        PracticeStringState(6, 0, null, "Mi"),
        PracticeStringState(5, 2, 2, "Si"),
        PracticeStringState(4, 2, 3, "Mi"),
        PracticeStringState(3, 0, null, "Sol"),
        PracticeStringState(2, 0, null, "Si"),
        PracticeStringState(1, 0, null, "Mi"),
    )

    private var calls = mutableListOf<String>()

    @Test
    fun theBarSaysWhichStageThisIsAndMovesBothWays() {
        rule.setContent {
            BardoTheme { GuidedLessonBar(GuidedLessonStage.FINGER_PLACEMENT, onPrevious = { calls += "previous" }, onNext = { calls += "next" }) }
        }
        rule.onNodeWithText(text(R.string.guided_stage_of, 3, 7, text(R.string.guided_stage_fingers))).assertIsDisplayed()
        rule.onNodeWithText(text(R.string.guided_previous)).performClick()
        rule.onNodeWithText(text(R.string.guided_next)).performClick()
        assertEquals(listOf("previous", "next"), calls)
    }

    @Test
    fun theFirstStageHasNoPreviousButton() {
        rule.setContent { BardoTheme { GuidedLessonBar(GuidedLessonStage.OBJECTIVE, onPrevious = null, onNext = {}) } }
        rule.onNodeWithText(text(R.string.guided_previous)).assertDoesNotExist()
        rule.onNodeWithText(text(R.string.guided_next)).assertIsDisplayed()
    }

    @Test
    fun theObjectiveListsTheLessonAndStartsIt() {
        rule.setContent { BardoTheme { LessonObjectiveScreen(onStart = { calls += "start" }, onExit = {}) } }
        rule.onNodeWithText(text(R.string.guided_objective_item_fingers)).performScrollTo().assertIsDisplayed()
        rule.onNodeWithText(text(R.string.guided_objective_start)).performScrollTo().performClick()
        assertEquals(listOf("start"), calls)
    }

    /**
     * The demonstration, step by step. The clock is not used: the test moves the steps itself
     * (each step's time and the buttons' rules are in StepPlaybackTest and ChordDemoTest).
     */
    @Test
    fun theDemonstrationStartsPausesAndRepeatsSlowly() {
        val steps = ChordDemo.steps(eMinor)
        var playback by mutableStateOf(StepPlayback(steps.size))
        rule.setContent {
            BardoTheme {
                FingerPlacementContent(
                    eMinor, playback,
                    onPlay = { playback = playback.play() },
                    onPause = { playback = playback.pause() },
                    onRestart = { playback = playback.restart() },
                    onDone = { calls += "done" }, onExit = {},
                )
            }
        }
        rule.onNodeWithText(text(R.string.guided_fingers_intro)).performScrollTo().assertIsDisplayed()
        rule.onNodeWithText(fingerText()).assertIsDisplayed()

        rule.onNodeWithText(text(R.string.guided_start)).performScrollTo().performClick()
        rule.onNodeWithText(text(R.string.guided_fingers_place, 2, 2, 5)).assertIsDisplayed()

        playback = playback.tick()
        rule.onNodeWithText(text(R.string.guided_fingers_place, 3, 2, 4)).assertIsDisplayed()

        rule.onNodeWithText(text(R.string.guided_pause)).performScrollTo().performClick()
        assertEquals(false, playback.playing)
        rule.onNodeWithText(text(R.string.guided_resume)).performScrollTo().performClick()
        playback = playback.tick()
        rule.onNodeWithText(text(R.string.guided_fingers_play, 6, "Mi")).assertIsDisplayed()

        rule.onNodeWithText(text(R.string.guided_restart)).performScrollTo().performClick()
        rule.onNodeWithText(text(R.string.guided_fingers_place, 2, 2, 5)).assertIsDisplayed()

        repeat(steps.size) { playback = playback.tick() }
        rule.onNodeWithText(text(R.string.guided_fingers_done)).assertIsDisplayed()

        rule.onNodeWithText(text(R.string.guided_fingers_ready)).performScrollTo().performClick()
        assertEquals(listOf("done"), calls)
    }

    /** The play-along, beat by beat, without the clock (as above). */
    @Test
    fun thePlayAlongCountsInThenAsksForAStrumOnEveryBeat() {
        var playback by mutableStateOf(StepPlayback(PlayAlong.TOTAL_BEATS))
        rule.setContent {
            BardoTheme {
                PlayAlongContent(
                    eMinor, playback,
                    onPlay = { playback = playback.play() },
                    onPause = { playback = playback.pause() },
                    onRestart = { playback = playback.restart() },
                    onDone = { calls += "done" }, onExit = {},
                )
            }
        }
        rule.onNodeWithText(text(R.string.guided_play_along_not_evaluated)).performScrollTo().assertIsDisplayed()

        rule.onNodeWithText(text(R.string.guided_start)).performScrollTo().performClick()
        rule.onNodeWithText(text(R.string.guided_play_along_count_in, 1)).assertIsDisplayed()

        repeat(PlayAlong.BEATS_PER_BAR) { playback = playback.tick() }
        rule.onNodeWithText(text(R.string.guided_play_along_strum, 1)).assertIsDisplayed()
        rule.onNodeWithText(text(R.string.guided_play_along_bar, 1, PlayAlong.PLAYING_BARS)).performScrollTo().assertIsDisplayed()
        rule.onNodeWithContentDescription(text(R.string.guided_play_along_beat, 1, PlayAlong.BEATS_PER_BAR)).assertExists()

        repeat(PlayAlong.TOTAL_BEATS) { playback = playback.tick() }
        rule.onNodeWithText(text(R.string.guided_play_along_done)).assertIsDisplayed()

        rule.onNodeWithText(text(R.string.guided_continue)).performScrollTo().performClick()
        assertEquals(listOf("done"), calls)
    }

    @Test
    fun theSummaryShowsTheBandAndOffersToContinueOrRepeat() {
        rule.setContent {
            BardoTheme {
                LessonSummaryScreen("Em", MasteryLevel.LEARNING, onRepeatLesson = { calls += "repeat" }, onContinue = { calls += "continue" }, onExit = {})
            }
        }
        rule.onNodeWithText(text(R.string.guided_summary_band, "Em", text(R.string.mastery_band_learning))).performScrollTo().assertIsDisplayed()
        rule.onNodeWithText(text(R.string.guided_summary_continue)).performScrollTo().performClick()
        rule.onNodeWithText(text(R.string.guided_summary_repeat)).performScrollTo().performClick()
        assertEquals(listOf("continue", "repeat"), calls)
    }

    @Test
    fun withoutAnAttemptTheSummaryDoesNotMakeUpABand() {
        rule.setContent { BardoTheme { LessonSummaryScreen("Em", null, onRepeatLesson = {}, onContinue = {}, onExit = {}) } }
        rule.onNodeWithText(text(R.string.guided_summary_no_attempt)).performScrollTo().assertIsDisplayed()
    }

    private fun fingerText() = text(
        R.string.practice_place_fingers,
        text(R.string.practice_place_finger_item, 2, 5, 2) + text(R.string.practice_and) + text(R.string.practice_place_finger_item, 3, 4, 2),
    )
}
