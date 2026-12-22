package app.bardo.ui.lesson

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.bardo.R
import app.bardo.tutoring.lesson.LessonId
import app.bardo.ui.theme.BardoTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Lesson 1 from the first screen to "Concluir aula", on a real Android screen. */
@RunWith(AndroidJUnit4::class)
class LessonScreenTest {

    @get:Rule
    val rule = createComposeRule()

    private fun text(id: Int, vararg args: Any) =
        InstrumentationRegistry.getInstrumentation().targetContext.getString(id, *args)

    @Test
    fun goingThroughLesson1AndCompletingIt() {
        val completed = mutableListOf<LessonId>()
        val finished = mutableListOf<LessonId>()
        val vm = LessonViewModel(LessonId.LESSON_1) { completed += it }
        rule.setContent { BardoTheme { LessonRoute(LessonId.LESSON_1, onFinished = { finished += it }, lockLandscape = false, vm = vm) } }

        rule.onNodeWithText(text(R.string.lesson_parts_intro_title)).assertIsDisplayed()
        rule.onNodeWithText(text(R.string.lesson_step_count, 1, 6)).assertIsDisplayed()
        rule.onNodeWithText(text(R.string.lesson_next)).performScrollTo().performClick()
        rule.onNodeWithText(text(R.string.lesson_parts_head_title)).assertIsDisplayed()
        rule.onNodeWithText(text(R.string.lesson_back)).performScrollTo().performClick()
        rule.onNodeWithText(text(R.string.lesson_parts_intro_title)).assertIsDisplayed()

        repeat(5) { rule.onNodeWithText(text(R.string.lesson_next)).performScrollTo().performClick() }
        rule.onNodeWithText(text(R.string.lesson_posture_title)).assertIsDisplayed()
        rule.onNodeWithText(text(R.string.lesson_complete)).performScrollTo().performClick()
        rule.waitForIdle()
        assertEquals(listOf(LessonId.LESSON_1), completed)
        assertEquals(listOf(LessonId.LESSON_1), finished)
    }

    @Test
    fun lyingDownThePictureAndTheTextSitSideBySide() {
        val state = app.bardo.ui.lesson.LessonUiState(LessonId.LESSON_2, app.bardo.tutoring.lesson.LessonCatalog.steps(LessonId.LESSON_2))
        rule.setContent {
            BardoTheme {
                // requiredSize: two columns need 480 dp, wider than the CI emulator screen (about 320 dp).
                androidx.compose.foundation.layout.Box(androidx.compose.ui.Modifier.requiredSize(width = 520.dp, height = 240.dp)) {
                    LessonScreen(state = state, onBack = {}, onNext = {}, onComplete = {})
                }
            }
        }
        rule.onNodeWithTag(app.bardo.ui.components.TWO_PANES_TAG).assertExists()
        // The text column may sit past the emulator's edge.
        rule.onNodeWithText(text(R.string.lesson_strings_title)).assertExists()
        rule.onNodeWithText(text(R.string.lesson_next)).assertExists()
    }

    @Test
    fun onlyTheStepsWithAVideoOfferIt() {
        val steps = app.bardo.tutoring.lesson.LessonCatalog.steps(LessonId.LESSON_1)
        val state = androidx.compose.runtime.mutableStateOf(app.bardo.ui.lesson.LessonUiState(LessonId.LESSON_1, steps))
        rule.setContent { BardoTheme { LessonScreen(state = state.value, onBack = {}, onNext = { state.value = state.value.next() }, onComplete = {}) } }

        // First step, the parts of the guitar: it has a video.
        rule.onNodeWithText(text(R.string.lesson_video_show)).performScrollTo().assertIsDisplayed()
        // Second step, head and pegs: no video.
        rule.onNodeWithText(text(R.string.lesson_next)).performScrollTo().performClick()
        assertEquals(0, rule.onAllNodesWithText(text(R.string.lesson_video_show)).fetchSemanticsNodes().size)
    }
}
