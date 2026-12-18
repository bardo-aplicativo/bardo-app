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
}
