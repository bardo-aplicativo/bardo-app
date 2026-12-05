package app.bardo.ui.parts

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.semantics.SemanticsActions
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.bardo.R
import app.bardo.tutoring.lesson.ExerciseState
import app.bardo.tutoring.lesson.PartsExerciseAnswer
import app.bardo.tutoring.lesson.PartsProgress
import app.bardo.tutoring.lesson.PartsTutorial
import app.bardo.ui.theme.BardoTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import org.junit.Rule
import org.junit.rules.Timeout
import org.junit.Test
import org.junit.runner.RunWith

/** The screens of "Partes do violão" on a real Android screen. */
@RunWith(AndroidJUnit4::class)
class PartsScreensTest {

    /** A stuck test fails after 2 minutes instead of holding the whole run until the CI gives up. */
    @get:Rule(order = 0)
    val timeout: Timeout = Timeout.seconds(120)

    @get:Rule(order = 1)
    val rule = createComposeRule()

    private fun text(id: Int, vararg args: Any) =
        InstrumentationRegistry.getInstrumentation().targetContext.getString(id, *args)

    @Test
    fun theThreeTutorialsAreListedWithTheirButtons() {
        val watched = mutableListOf<PartsTutorial>()
        val exercises = mutableListOf<PartsTutorial>()
        rule.setContent {
            BardoTheme {
                PartsModuleScreen(PartsProgress(), onBack = {}, onWatch = { watched += it }, onExercises = { exercises += it })
            }
        }
        rule.onNodeWithText(text(R.string.parts_tutorial_body_title)).assertIsDisplayed()
        rule.onNodeWithText(text(R.string.parts_tutorial_neck_title)).performScrollTo()
        rule.onNodeWithText(text(R.string.parts_tutorial_support_title)).performScrollTo()
        // The first card's buttons, scrolled back into view.
        rule.onAllNodesWithText(text(R.string.parts_watch))[0].performScrollTo().performClick()
        rule.onAllNodesWithText(text(R.string.parts_exercises))[0].performScrollTo().performClick()
        assertEquals(listOf(PartsTutorial.BODY), watched)
        assertEquals(listOf(PartsTutorial.BODY), exercises)
    }

    @Test
    fun yourTurnGoesOnOrPlaysTheVideoAgain() {
        var ready = 0
        var review = 0
        rule.setContent { BardoTheme { YourTurnScreen(onReady = { ready++ }, onReview = { review++ }) } }
        rule.onNodeWithText(text(R.string.parts_your_turn_title)).assertIsDisplayed()
        rule.onNodeWithText(text(R.string.parts_ready)).performScrollTo().performClick()
        rule.onNodeWithText(text(R.string.parts_review_link)).performScrollTo().performClick()
        assertEquals(1, ready)
        assertEquals(1, review)
    }

    @Test
    fun aWrongAnswerShowsBoaTentativaAndCanBeTriedAgain() {
        var reviews = 0
        rule.setContent {
            var state by remember { mutableStateOf(ExerciseState()) }
            BardoTheme {
                PartsExerciseScreen(
                    tutorial = PartsTutorial.BODY,
                    state = state,
                    onBack = {},
                    onChoose = { state = state.choose(it).showFeedback() },
                    onContinue = {},
                    onRetry = { state = state.retry() },
                    onReview = { reviews++ },
                )
            }
        }
        rule.onNodeWithText(text(R.string.parts_answer_rosette)).performScrollTo().performClick()
        rule.onNodeWithText(text(R.string.parts_wrong_title)).assertIsDisplayed()
        rule.onNodeWithText(text(R.string.parts_review_content)).performClick()
        assertEquals(1, reviews)
        rule.onNodeWithText(text(R.string.parts_try_again)).performClick()
        rule.onNodeWithText(text(R.string.parts_wrong_title)).assertDoesNotExist()
    }

    @Test
    fun theRightAnswerShowsIssoMesmo() {
        var continued = 0
        rule.setContent {
            BardoTheme {
                PartsExerciseScreen(
                    tutorial = PartsTutorial.BODY,
                    state = ExerciseState().choose(PartsExerciseAnswer.BRIDGE).showFeedback(),
                    onBack = {},
                    onChoose = {},
                    onContinue = { continued++ },
                    onRetry = {},
                    onReview = {},
                )
            }
        }
        rule.onNodeWithText(text(R.string.parts_right_title)).assertIsDisplayed()
        rule.onNodeWithText(text(R.string.parts_continue)).performClick()
        assertEquals(1, continued)
    }

    private var start = 0
    private var next = 0

    private fun showLessonDone() = rule.setContent {
        BardoTheme { LessonDoneScreen(percent = 33, onBackToStart = { start++ }, onNext = { next++ }) }
    }

    @Test
    fun lessonDoneShowsItsTitle() {
        showLessonDone()
        rule.onNodeWithText(text(R.string.parts_done_title)).assertIsDisplayed()
    }

    @Test
    fun lessonDoneShowsThePercent() {
        showLessonDone()
        rule.onNodeWithText(text(R.string.parts_done_percent, 33), useUnmergedTree = true).assertExists()
    }

    @Test
    fun lessonDoneHasBothButtons() {
        showLessonDone()
        rule.onNodeWithText(text(R.string.parts_back_to_start)).assertExists()
        rule.onNodeWithText(text(R.string.parts_next_lesson)).assertExists()
    }

    @Test
    fun lessonDoneButtonsCanBeScrolledTo() {
        showLessonDone()
        rule.onNodeWithText(text(R.string.parts_next_lesson)).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun diagScrollToOnlyDoesNotThrow() {
        showLessonDone()
        rule.onNodeWithText(text(R.string.parts_next_lesson)).performScrollTo()
    }

    @Test
    fun diagCongratsTextScrolledIsDisplayed() {
        showLessonDone()
        rule.onNodeWithText(text(R.string.parts_done_congrats), substring = true).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun diagScreenIsPortrait() {
        var w = 0f
        var h = 0f
        rule.setContent { BoxWithConstraints(Modifier.fillMaxSize()) { w = maxWidth.value; h = maxHeight.value } }
        rule.waitForIdle()
        assertTrue("w=$w h=$h", h > w)
    }

    @Test
    fun diagScreenTallerThan700() {
        var h = 0f
        rule.setContent { BoxWithConstraints(Modifier.fillMaxSize()) { h = maxHeight.value } }
        rule.waitForIdle()
        assertTrue("h=$h", h > 700f)
    }

    @Test
    fun diagButtonDisplayedAfterAnimationWithoutScroll() {
        showLessonDone()
        rule.mainClock.advanceTimeBy(3_000)
        rule.onNodeWithText(text(R.string.parts_back_to_start)).assertIsDisplayed()
    }

    @Test
    fun lessonDoneButtonsAnswerTheClickAction() {
        showLessonDone()
        rule.onNodeWithText(text(R.string.parts_back_to_start)).performSemanticsAction(SemanticsActions.OnClick)
        rule.onNodeWithText(text(R.string.parts_next_lesson)).performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(1, start)
        assertEquals(1, next)
    }

    @Test
    fun lessonDoneGoesBackToTheStart() {
        showLessonDone()
        rule.onNodeWithText(text(R.string.parts_back_to_start)).performScrollTo().performClick()
        assertEquals(1, start)
    }

    @Test
    fun lessonDoneOpensTheNextLesson() {
        showLessonDone()
        rule.onNodeWithText(text(R.string.parts_next_lesson)).performScrollTo().performClick()
        assertEquals(1, next)
    }
}
