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
import app.bardo.tutoring.lesson.ChordLessonCatalog
import app.bardo.tutoring.practice.PracticeStrings
import androidx.compose.runtime.CompositionLocalProvider
import app.bardo.tutoring.lesson.GuidedLessonStage
import app.bardo.tutoring.lesson.StepPlayback
import app.bardo.tutoring.practice.PracticeStringState
import app.bardo.tutoring.rhythm.BeatResult
import app.bardo.tutoring.rhythm.TimedStrumState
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
        rule.onNodeWithText(text(R.string.guided_objective_item_fingers, "2" + text(R.string.practice_and) + "3")).performScrollTo().assertIsDisplayed()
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
        rule.onNodeWithText(text(R.string.guided_fingers_done, "Mi menor")).assertIsDisplayed()

        rule.onNodeWithText(text(R.string.guided_fingers_ready)).performScrollTo().performClick()
        assertEquals(listOf("done"), calls)
    }

    private fun timed(phase: TimedStrumState.Phase, beats: List<BeatResult> = List(16) { BeatResult.PENDING }, summary: TimedStrumState.Summary? = null) =
        TimedStrumState(chordSymbol = "Em", phase = phase, beats = beats, summary = summary)

    private fun setTimed(state: TimedStrumState, hasMic: Boolean = true) = rule.setContent {
        BardoTheme {
            TimedStrumScreen(
                state = state,
                strumBeatSeconds = (4 until 20).map { it.toDouble() },
                songSeconds = { 0.5 },
                hasMic = hasMic,
                micDenied = false,
                onAllowMic = { calls += "mic" },
                onStart = { calls += "start" },
                onStop = { calls += "stop" },
                onTryAgain = { calls += "again" },
                onDone = { calls += "done" },
                onExit = {},
            )
        }
    }

    /** The lesson in time, before it starts: it says it is evaluated and "Começar" starts it. */
    @Test
    fun theChordInTimeSaysItIsEvaluatedAndStartsOnCommand() {
        setTimed(timed(TimedStrumState.Phase.READY))
        rule.onNodeWithText(text(R.string.timed_strum_evaluated)).performScrollTo().assertIsDisplayed()
        rule.onNodeWithContentDescription(text(R.string.timed_strum_lane_description, "Em")).assertExists()
        rule.onNodeWithText(text(R.string.timed_strum_start)).performScrollTo().performClick()
        assertEquals(listOf("start"), calls)
    }

    @Test
    fun withoutTheMicrophoneTheChordInTimeAsksForIt() {
        setTimed(timed(TimedStrumState.Phase.READY), hasMic = false)
        rule.onNodeWithText(text(R.string.timed_strum_mic_needed)).performScrollTo().assertIsDisplayed()
        rule.onNodeWithText(text(R.string.practice_mic_allow)).performScrollTo().performClick()
        assertEquals(listOf("mic"), calls)
    }

    /** While playing: the count to get ready, the beats so far and "Parar". */
    @Test
    fun whilePlayingTheChordInTimeCountsInAndCanStop() {
        val beats = listOf(BeatResult.RIGHT, BeatResult.LATE) + List(14) { BeatResult.PENDING }
        setTimed(timed(TimedStrumState.Phase.PLAYING, beats))
        rule.onNodeWithText(text(R.string.timed_strum_count_in, 1)).assertIsDisplayed()
        rule.onNodeWithContentDescription(text(R.string.timed_strum_progress, 1, 16)).assertExists()
        rule.onNodeWithText(text(R.string.timed_strum_stop)).performScrollTo().performClick()
        assertEquals(listOf("stop"), calls)
    }

    /** A right pass: "Lição Concluída!", how many beats, the band and the buttons. */
    @Test
    fun aRightPassInTimeShowsTheBand() {
        setTimed(timed(TimedStrumState.Phase.FINISHED, summary = TimedStrumState.Summary(13, 16, correct = true, level = MasteryLevel.LEARNING)))
        rule.onNodeWithText(text(R.string.lesson_complete_title)).performScrollTo().assertIsDisplayed()
        rule.onNodeWithText(text(R.string.timed_strum_summary, 13, 16)).performScrollTo().assertIsDisplayed()
        rule.onNodeWithText(text(R.string.mastery_band_learning)).performScrollTo().assertIsDisplayed()
        rule.onNodeWithText(text(R.string.practice_try_again)).performScrollTo().performClick()
        rule.onNodeWithText(text(R.string.guided_continue)).performScrollTo().performClick()
        assertEquals(listOf("again", "done"), calls)
    }

    @Test
    fun aPassUnder80PercentSaysHowMuchIsNeeded() {
        setTimed(timed(TimedStrumState.Phase.FINISHED, summary = TimedStrumState.Summary(10, 16, correct = false, level = MasteryLevel.NOT_MASTERED)))
        rule.onNodeWithText(text(R.string.lesson_complete_title_retry)).performScrollTo().assertIsDisplayed()
        rule.onNodeWithText(text(R.string.timed_strum_summary_wrong, 80)).performScrollTo().assertIsDisplayed()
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
        rule.onNodeWithText(text(R.string.guided_summary_no_attempt, "Mi menor")).performScrollTo().assertIsDisplayed()
    }

    private fun fingerText() = text(
        R.string.practice_place_fingers,
        text(R.string.practice_place_finger_item, 2, 5, 2) + text(R.string.practice_and) + text(R.string.practice_place_finger_item, 3, 4, 2),
    )

    @Test
    fun anotherChordNamesItselfAndSaysWhichStringNotToPlay() {
        val aMinor = ChordLessonCatalog.byChordId("a_minor")!!
        rule.setContent {
            BardoTheme {
                CompositionLocalProvider(LocalChordLesson provides aMinor) {
                    FingerPlacementScreen(PracticeStrings.of(aMinor.chord), onDone = {}, onExit = {})
                }
            }
        }
        rule.onNodeWithText(text(R.string.chord_name_a_minor)).assertIsDisplayed()
        rule.onNodeWithText(text(R.string.practice_dont_play, text(R.string.practice_dont_play_one, 6))).assertIsDisplayed()
    }

    @Test
    fun theObjectiveOfAnotherChordListsItsFingers() {
        val aMinor = ChordLessonCatalog.byChordId("a_minor")!!
        rule.setContent {
            BardoTheme {
                CompositionLocalProvider(LocalChordLesson provides aMinor) { LessonObjectiveScreen(onStart = {}, onExit = {}) }
            }
        }
        rule.onNodeWithText(text(R.string.guided_objective_item_see, text(R.string.chord_name_a_minor), "Am")).performScrollTo().assertIsDisplayed()
        rule.onNodeWithText(text(R.string.guided_objective_item_fingers, "1, 2" + text(R.string.practice_and) + "3")).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun aTrackThatChangesChordsShowsHowEachChordCameOut() {
        val summary = TimedStrumState.Summary(
            onTimeAndRight = 6, beats = 8, correct = false, level = MasteryLevel.LEARNING,
            perChord = listOf(
                TimedStrumState.ChordSummary("Em", 4, 4, correct = true, level = MasteryLevel.LEARNING),
                TimedStrumState.ChordSummary("Am", 2, 4, correct = false, level = MasteryLevel.NOT_MASTERED),
            ),
        )
        val state = TimedStrumState(
            chordSymbol = "Em",
            phase = TimedStrumState.Phase.FINISHED,
            beatChords = List(4) { "Em" } + List(4) { "Am" },
            beats = List(6) { BeatResult.RIGHT } + List(2) { BeatResult.MISSED },
            summary = summary,
        )
        rule.setContent {
            BardoTheme {
                TimedStrumScreen(
                    state = state, strumBeatSeconds = List(8) { 4.0 + it }, songSeconds = { null }, trackTitle = "Mi menor e Lá menor",
                    hasMic = true, micDenied = false, onAllowMic = {}, onStart = {}, onStop = {}, onTryAgain = {}, onDone = {}, onExit = {},
                )
            }
        }
        rule.onNodeWithText("Mi menor e Lá menor").assertIsDisplayed()
        rule.onNodeWithText(text(R.string.timed_track_chord_result, "Em", 4, 4)).performScrollTo().assertIsDisplayed()
        rule.onNodeWithText(text(R.string.timed_track_chord_result, "Am", 2, 4)).performScrollTo().assertIsDisplayed()
    }
}
