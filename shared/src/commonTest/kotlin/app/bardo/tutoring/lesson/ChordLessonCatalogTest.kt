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
}
