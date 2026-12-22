package app.bardo.tutoring.lesson

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ChordLessonCatalogTest {
    @Test
    fun theLessonPathStartsAtTheFirstLessonNeverPractised() {
        assertEquals(0, ChordLessonCatalog.nextToStart(listOf(false, false, false)))
        assertEquals(1, ChordLessonCatalog.nextToStart(listOf(true, false, true)))
    }

    @Test
    fun aCardWithEveryLessonPractisedHasNoStartMark() {
        assertNull(ChordLessonCatalog.nextToStart(listOf(true, true)))
        assertNull(ChordLessonCatalog.nextToStart(emptyList()))
    }

    @Test
    fun lessonAfterFollowsTheCardAndStopsAtItsEnd() {
        assertEquals(ChordLessonCatalog.all[1], ChordLessonCatalog.lessonAfter(ChordLessonCatalog.all[0].chord.id))
        // D minor is the last minor chord: the lesson does not jump to the major card.
        assertNull(ChordLessonCatalog.lessonAfter(ChordLessonCatalog.all[2].chord.id))
        assertEquals(ChordLessonCatalog.all[4], ChordLessonCatalog.lessonAfter(ChordLessonCatalog.all[3].chord.id))
        assertNull(ChordLessonCatalog.lessonAfter(ChordLessonCatalog.all.last().chord.id))
        assertNull(ChordLessonCatalog.lessonAfter("no_such_chord"))
    }

    @Test
    fun placeOnCardCountsWithinTheCard() {
        assertEquals(1 to 3, ChordLessonCatalog.placeOnCard(ChordLessonCatalog.E_MINOR))
        assertEquals(3 to 3, ChordLessonCatalog.placeOnCard(ChordLessonCatalog.all[2]))
        assertEquals(1 to 5, ChordLessonCatalog.placeOnCard(ChordLessonCatalog.all[3]))
        assertEquals(5 to 5, ChordLessonCatalog.placeOnCard(ChordLessonCatalog.all.last()))
    }
}
