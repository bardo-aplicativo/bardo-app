package app.bardo.tutoring.lesson

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class EarQuizPoolTest {
    private val lessons = ChordLessonCatalog.all.map { it.chord }

    @Test
    fun withoutStarsTheFirstLessonChords() {
        assertEquals(lessons.take(EarQuiz.ROUNDS), EarQuiz.familiarPool(emptyMap()))
    }

    @Test
    fun starredSongsBringTheirChordsFirst() {
        val track = PlayAlongCatalog.chordTracks.first { t -> t.chords.any { it.id !in lessons.take(EarQuiz.ROUNDS).map { c -> c.id } } }
        val pool = EarQuiz.familiarPool(mapOf(PlayAlongCatalog.trackSongId(track) to 80))
        val ids = pool.map { it.id }
        assertTrue(track.chords.all { it.id in ids })
        assertTrue(pool.size >= EarQuiz.ROUNDS)
        assertEquals(track.chords.map { it.id }.toSet(), ids.take(track.chords.distinctBy { it.id }.size).toSet())
    }
}
