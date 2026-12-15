package app.bardo.ui.home

import app.bardo.ui.resources.Res
import app.bardo.ui.resources.home_lesson_children_songs
import app.bardo.ui.resources.home_lesson_major_chords
import app.bardo.ui.resources.home_lesson_minor_chords
import app.bardo.ui.resources.home_lesson_seventh_chords
import app.bardo.ui.resources.home_lesson_parts
import app.bardo.ui.resources.home_lesson_strings_frets_fingers
import app.bardo.ui.resources.home_lesson_tuning
import app.bardo.tutoring.lesson.ChordFamily
import app.bardo.tutoring.lesson.LessonId
import org.junit.Assert.assertEquals
import org.junit.Test

/** Which Home cards open a lesson (CLAUDE.md, section 13). */
class HomeCatalogTest {

    private val cards = HomeCatalog.modules.flatMap { it.lessons }

    @Test
    fun `the three chord cards open their chord lessons, and no card opens lesson 3 directly`() {
        // Decided on 2026-12-15: "Acordes menores" opens the minor chords, Mi menor (lesson 3) first.
        assertEquals(
            listOf(
                Res.string.home_lesson_minor_chords to ChordFamily.MINOR,
                Res.string.home_lesson_major_chords to ChordFamily.MAJOR,
                Res.string.home_lesson_seventh_chords to ChordFamily.SEVENTH,
            ),
            cards.filter { it.chords != null }.map { it.title to it.chords },
        )
        assertEquals(emptyList<HomeLessonCard>(), cards.filter { it.opens == LessonId.LESSON_3 })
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

    @Test
    fun `only the children songs card opens the play-along lessons`() {
        assertEquals(listOf(Res.string.home_lesson_children_songs), cards.filter { it.opensPlayAlong }.map { it.title })
    }
}
