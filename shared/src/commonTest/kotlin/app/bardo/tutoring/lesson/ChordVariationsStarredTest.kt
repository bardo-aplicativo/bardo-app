package app.bardo.tutoring.lesson

import app.bardo.domain.ChordCatalog
import kotlin.test.Test
import kotlin.test.assertEquals

class ChordVariationsStarredTest {
    @Test
    fun countsTheVariationsOfOneChordWithAStar() {
        val em = ChordVariations.forChord(ChordCatalog.E_MINOR).map { PlayAlongCatalog.trackSongId(it.track) }
        val am = ChordVariations.forChord(ChordCatalog.A_MINOR).map { PlayAlongCatalog.trackSongId(it.track) }
        val bests = mapOf(em[0] to 100, em[1] to 50, em[2] to 49, am[0] to 90)
        assertEquals(2, ChordVariations.starred(ChordCatalog.E_MINOR, bests))
        assertEquals(1, ChordVariations.starred(ChordCatalog.A_MINOR, bests))
        assertEquals(0, ChordVariations.starred(ChordCatalog.D_MINOR, bests))
    }

    @Test
    fun showsFirstTheFirstChordWithAVariationStillWithoutAStar() {
        assertEquals(ChordCatalog.E_MINOR, ChordVariations.chordToPlay(emptyMap()))
        val allEm = ChordVariations.forChord(ChordCatalog.E_MINOR).associate { PlayAlongCatalog.trackSongId(it.track) to 80 }
        assertEquals(ChordLessonCatalog.all[1].chord, ChordVariations.chordToPlay(allEm))
        val everything = ChordLessonCatalog.all.flatMap { ChordVariations.forChord(it.chord) }.associate { PlayAlongCatalog.trackSongId(it.track) to 100 }
        assertEquals(ChordCatalog.E_MINOR, ChordVariations.chordToPlay(everything))
    }
}
