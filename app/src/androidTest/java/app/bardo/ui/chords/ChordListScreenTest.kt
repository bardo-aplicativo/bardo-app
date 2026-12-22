package app.bardo.ui.chords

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
import app.bardo.tutoring.lesson.ChordFamily
import app.bardo.tutoring.lesson.ChordLesson
import app.bardo.tutoring.lesson.ChordLessonCatalog
import app.bardo.ui.theme.BardoTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.Timeout
import org.junit.runner.RunWith

/** The chord lessons of a Home card (decided on 2026-12-15). */
@RunWith(AndroidJUnit4::class)
class ChordListScreenTest {

    @get:Rule(order = 0)
    val timeout: Timeout = Timeout.seconds(120)

    @get:Rule(order = 1)
    val rule = createComposeRule()

    private fun text(id: Int, vararg args: Any) =
        InstrumentationRegistry.getInstrumentation().targetContext.getString(id, *args)

    @Test
    fun eachChordShowsItsBandAndOpensItsLesson() {
        val opened = mutableListOf<ChordLesson>()
        val items = ChordLessonCatalog.of(ChordFamily.MINOR).mapIndexed { i, lesson ->
            ChordListItem(lesson, if (i == 0) MasteryLevel.LEARNING else null)
        }
        rule.setContent { BardoTheme { ChordListScreen(ChordFamily.MINOR, items, onChord = { opened += it }, onExit = {}) } }

        rule.onNodeWithText(text(R.string.home_lesson_minor_chords)).assertIsDisplayed()
        val emDescription = text(R.string.chord_list_card_description, "Em", text(R.string.chord_name_e_minor), text(R.string.mastery_band_learning))
        // Since 2026-12-18 the description starts with the lesson's place on the card ("Aula 1 de 3. ").
        rule.onNodeWithContentDescription(emDescription, substring = true).assertIsDisplayed()
        val amDescription = text(R.string.chord_list_card_description, "Am", text(R.string.chord_name_a_minor), text(R.string.chord_list_not_started))
        rule.onNodeWithContentDescription(amDescription, substring = true).performScrollTo().performClick()
        assertEquals(listOf("a_minor"), opened.map { it.chord.id })
    }
}
