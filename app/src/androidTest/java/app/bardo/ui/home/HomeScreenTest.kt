package app.bardo.ui.home

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.semantics.SemanticsActions
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.bardo.R
import app.bardo.tutoring.lesson.ChordFamily
import app.bardo.tutoring.lesson.LessonId
import app.bardo.tutoring.lesson.PartsProgress
import app.bardo.tutoring.lesson.PartsTutorial
import app.bardo.ui.theme.BardoTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.rules.Timeout
import org.junit.Test
import org.junit.runner.RunWith

/** The Home on a real Android screen: the name, the menu opening and closing, and "Sair". */
@RunWith(AndroidJUnit4::class)
class HomeScreenTest {

    /** A stuck test fails after 2 minutes instead of holding the whole run until the CI gives up. */
    @get:Rule(order = 0)
    val timeout: Timeout = Timeout.seconds(120)

    @get:Rule(order = 1)
    val rule = createComposeRule()

    private val allStars = PartsTutorial.entries.fold(PartsProgress()) { p, t -> p.withWatched(t).withExerciseDone(t) }

    private fun text(id: Int, vararg args: Any) =
        InstrumentationRegistry.getInstrumentation().targetContext.getString(id, *args)

    private var signOuts = 0
    private val itemsTapped = mutableListOf<HomeMenuItem>()
    private val lessonsOpened = mutableListOf<LessonId>()
    private val chordsOpened = mutableListOf<ChordFamily>()
    private var playAlongOpened = 0
    private var tunerOpened = 0
    private var lockedTaps = 0

    /** The Home with its menu working as in the app (the state lives here instead of a ViewModel). */
    private fun showHome(userName: String?, parts: PartsProgress = PartsProgress(), lyingDown: Boolean = false) = rule.setContent {
        var state by remember { mutableStateOf(HomeUiState(userName = userName, parts = parts)) }
        BardoTheme {
            HomeScreen(
                modifier = if (lyingDown) Modifier.requiredSize(width = 900.dp, height = 412.dp) else Modifier,
                state = state,
                onMenuClick = { state = state.toggleMenu() },
                onMenuDismiss = { state = state.closeMenu() },
                onMenuItem = { state = state.closeMenu(); itemsTapped += it },
                onSignOut = { signOuts++ },
                onLesson = { lessonsOpened += it },
                onChords = { chordsOpened += it },
                onPlayAlong = { playAlongOpened++ },
                onTuner = { tunerOpened++ },
                onLockedModule = { lockedTaps++ },
            )
        }
    }

    @Test
    fun lyingDownTheModulesFollowOneAnotherSideways() {
        showHome("bardo_o_pombo67", parts = allStars, lyingDown = true)
        rule.onNodeWithText(text(R.string.home_greeting, "bardo_o_pombo67")).assertExists()
        // The last module, far to the right, is reached by swiping sideways.
        rule.onNodeWithText(text(R.string.home_lesson_children_songs)).performScrollTo()
        // The test screen is narrower than 900 dp: taps go through the click action.
        rule.onNodeWithText(text(R.string.home_lesson_minor_chords)).performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(listOf(ChordFamily.MINOR), chordsOpened)
        // The menu button moved to the column on the left.
        rule.onNodeWithContentDescription(text(R.string.home_open_menu)).performSemanticsAction(SemanticsActions.OnClick)
        rule.onNodeWithContentDescription(text(R.string.home_close_menu)).assertExists()
    }

    @Test
    fun greetingUsesTheNameOfTheAccount() {
        showHome("bardo_o_pombo67")
        rule.onNodeWithText(text(R.string.home_greeting, "bardo_o_pombo67")).assertIsDisplayed()
    }

    @Test
    fun withoutANameTheGreetingUsesTheDefaultName() {
        showHome(null)
        rule.onNodeWithText(text(R.string.home_greeting, text(R.string.default_user_name))).assertIsDisplayed()
    }

    @Test
    fun theThreeLinesOpenAndCloseTheMenu() {
        showHome("bardo_o_pombo67")
        rule.onNodeWithText(text(R.string.menu_sign_out)).assertDoesNotExist()

        rule.onNodeWithContentDescription(text(R.string.home_open_menu)).performClick()
        rule.onNodeWithText(text(R.string.menu_sign_out)).assertIsDisplayed()

        rule.onNodeWithContentDescription(text(R.string.home_close_menu)).performClick()
        rule.waitForIdle()
        rule.onNodeWithText(text(R.string.menu_sign_out)).assertDoesNotExist()
    }

    @Test
    fun sairAsksToSignOut() {
        showHome("bardo_o_pombo67")
        rule.onNodeWithContentDescription(text(R.string.home_open_menu)).performClick()
        rule.onNodeWithText(text(R.string.menu_sign_out)).performClick()
        assertEquals(1, signOuts)
    }

    @Test
    fun anItemWithoutScreenIsReportedAndClosesTheMenu() {
        showHome("bardo_o_pombo67")
        rule.onNodeWithContentDescription(text(R.string.home_open_menu)).performClick()
        rule.onNodeWithText(text(R.string.menu_library)).performClick()
        assertEquals(listOf(HomeMenuItem.LIBRARY), itemsTapped)
        rule.waitForIdle()
        rule.onNodeWithText(text(R.string.menu_library)).assertDoesNotExist()
    }

    @Test
    fun theMinorChordsCardOpensItsChordLessonsAfterModule1() {
        showHome("bardo_o_pombo67", parts = allStars)
        rule.onNodeWithText(text(R.string.home_lesson_minor_chords)).performScrollTo().performClick()
        assertEquals(listOf(ChordFamily.MINOR), chordsOpened)
        assertEquals(0, lockedTaps)
    }

    @Test
    fun modules2And3StayClosedUntilTheThreeStars() {
        showHome("bardo_o_pombo67", parts = PartsProgress().withWatched(PartsTutorial.BODY).withExerciseDone(PartsTutorial.BODY))
        rule.onNodeWithText(text(R.string.home_lesson_minor_chords)).performScrollTo().performClick()
        assertEquals(emptyList<ChordFamily>(), chordsOpened)
        assertEquals(1, lockedTaps)
        rule.onAllNodesWithContentDescription(text(R.string.home_module_locked_label)).assertCountEquals(2)
    }

    @Test
    fun thePartsCardShowsTheStudentsStars() {
        showHome("bardo_o_pombo67", parts = PartsProgress().withWatched(PartsTutorial.BODY).withExerciseDone(PartsTutorial.BODY))
        rule.onNodeWithContentDescription(text(R.string.home_lesson_stars, 1)).assertExists()
        rule.onNodeWithText(text(R.string.home_lesson_parts)).performScrollTo().performClick()
        assertEquals(listOf(LessonId.LESSON_1), lessonsOpened)
    }

    @Test
    fun theMajorAndSeventhCardsOpenTheirChordLessons() {
        showHome("bardo_o_pombo67", parts = allStars)
        rule.onNodeWithText(text(R.string.home_lesson_major_chords)).performScrollTo().performClick()
        rule.onNodeWithText(text(R.string.home_lesson_seventh_chords)).performScrollTo().performClick()
        assertEquals(listOf(ChordFamily.MAJOR, ChordFamily.SEVENTH), chordsOpened)
        assertEquals(emptyList<LessonId>(), lessonsOpened)
    }

    @Test
    fun theChildrenSongsCardOpensThePlayAlongLessons() {
        showHome("bardo_o_pombo67", parts = allStars)
        rule.onNodeWithText(text(R.string.home_lesson_children_songs)).performScrollTo().performClick()
        assertEquals(1, playAlongOpened)
        assertEquals(emptyList<LessonId>(), lessonsOpened)
        assertEquals(emptyList<ChordFamily>(), chordsOpened)
    }

    @Test
    fun theTuningCardOpensTheTuner() {
        showHome("bardo_o_pombo67")
        rule.onNodeWithText(text(R.string.home_lesson_tuning)).performScrollTo().performClick()
        assertEquals(1, tunerOpened)
        assertEquals(emptyList<LessonId>(), lessonsOpened)
    }

    @Test
    fun theTunerItemInTheMenuIsReported() {
        showHome("bardo_o_pombo67")
        rule.onNodeWithContentDescription(text(R.string.home_open_menu)).performClick()
        rule.onNodeWithText(text(R.string.menu_tuner)).performClick()
        assertEquals(listOf(HomeMenuItem.TUNER), itemsTapped)
    }
}
