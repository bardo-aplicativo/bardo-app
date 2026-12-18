package app.bardo.tutoring.lesson

import app.bardo.tutoring.MasteryLevel.LEARNING
import app.bardo.tutoring.MasteryLevel.MASTERED
import app.bardo.tutoring.MasteryLevel.NOT_MASTERED
import kotlin.test.Test
import kotlin.test.assertEquals

class ChordListCheerTest {
    @Test
    fun withNothingPractisedTheTomStartsWithTheFirstChord() {
        assertEquals(ChordLessonCatalog.Cheer.Start(0), ChordLessonCatalog.cheer(listOf(null, null, null)))
    }

    @Test
    fun thenHeSuggestsTheFirstChordNeverPractised() {
        assertEquals(ChordLessonCatalog.Cheer.TryNext(2), ChordLessonCatalog.cheer(listOf(MASTERED, LEARNING, null)))
    }

    @Test
    fun withEveryChordPractisedHeCountsTheOnesNotYetMastered() {
        assertEquals(ChordLessonCatalog.Cheer.KeepPractising(2), ChordLessonCatalog.cheer(listOf(MASTERED, LEARNING, NOT_MASTERED)))
        assertEquals(ChordLessonCatalog.Cheer.AllMastered, ChordLessonCatalog.cheer(listOf(MASTERED, MASTERED, MASTERED)))
    }
}
