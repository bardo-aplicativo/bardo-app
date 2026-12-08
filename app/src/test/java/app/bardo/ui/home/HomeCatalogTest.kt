package app.bardo.ui.home

import app.bardo.ui.resources.Res
import app.bardo.ui.resources.home_lesson_minor_chords
import app.bardo.ui.resources.home_lesson_parts
import app.bardo.ui.resources.home_lesson_strings_frets_fingers
import app.bardo.ui.resources.home_lesson_tuning
import app.bardo.tutoring.lesson.LessonId
import org.junit.Assert.assertEquals
import org.junit.Test

/** Which Home cards open a lesson (CLAUDE.md, section 13). */
class HomeCatalogTest {

    private val cards = HomeCatalog.modules.flatMap { it.lessons }

    @Test
    fun `only the minor chords card opens lesson 3`() {
        assertEquals(listOf(Res.string.home_lesson_minor_chords), cards.filter { it.opens == LessonId.LESSON_3 }.map { it.title })
    }

    @Test
    fun `parts of the guitar opens lesson 1 and strings, frets and fingers opens lesson 2`() {
        assertEquals(listOf(Res.string.home_lesson_parts), cards.filter { it.opens == LessonId.LESSON_1 }.map { it.title })
        assertEquals(listOf(Res.string.home_lesson_strings_frets_fingers), cards.filter { it.opens == LessonId.LESSON_2 }.map { it.title })
    }

    @Test
    fun `only the tuning card opens the tuner, and it opens no lesson`() {
        val tuner = cards.filter { it.opensTuner }
        assertEquals(listOf(Res.string.home_lesson_tuning), tuner.map { it.title })
        assertEquals(null, tuner.single().opens)
    }

    @Test
    fun `the Figma still has 7 cards`() {
        assertEquals(7, cards.size)
    }
}
