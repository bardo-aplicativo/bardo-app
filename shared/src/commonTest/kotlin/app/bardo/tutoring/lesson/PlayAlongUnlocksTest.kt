package app.bardo.tutoring.lesson

import app.bardo.tutoring.gamification.XpRules
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PlayAlongUnlocksTest {
    private val songs = PlayAlongCatalog.songs
    private fun melodyKey(id: String) = "melody-$id-60"
    private val variations = PlayAlongCatalog.eMinorVariations
    private val firstTrackKey = PlayAlongCatalog.trackSongId(PlayAlongCatalog.chordTracks.first())

    @Test
    fun atTheStartOnlyTheFirstSongAndTheFirstVariationAreOpen() {
        val open = songs.filter { PlayAlongUnlocks.isOpen(emptyMap(), it.id) }.map { it.id }
        assertEquals(listOf(PlayAlongCatalog.TWINKLE.id, variations.first().id), open)
        assertFalse(PlayAlongUnlocks.earQuizOpen(emptyMap()))
    }

    @Test
    fun oneStarOnASongOpensTheNextOneOnly() {
        val bests = mapOf(melodyKey(songs[0].id) to XpRules.ONE_STAR_PERCENT)
        assertTrue(PlayAlongUnlocks.isOpen(bests, songs[1].id))
        assertFalse(PlayAlongUnlocks.isOpen(bests, PlayAlongCatalog.chordTracks.first().id))
    }

    @Test
    fun theVariationsOpenOneAfterTheOtherWithTheirOwnRecords() {
        val first = mapOf(PlayAlongCatalog.trackSongId(variations[0]) to XpRules.ONE_STAR_PERCENT)
        assertTrue(PlayAlongUnlocks.isOpen(first, variations[1].id))
        assertFalse(PlayAlongUnlocks.isOpen(first, variations[2].id))
        assertEquals(variations[2].id, PlayAlongUnlocks.opensAfter(variations[3].id)?.id)
        // The single-chord variations are all Mi menor, but each keeps its own record.
        assertEquals(variations.size, variations.map { PlayAlongCatalog.trackSongId(it) }.toSet().size)
    }

    @Test
    fun aPassWithoutAStarOpensNothing() {
        val bests = mapOf(melodyKey(songs[0].id) to XpRules.ONE_STAR_PERCENT - 1)
        assertFalse(PlayAlongUnlocks.isOpen(bests, songs[1].id))
    }

    @Test
    fun theEarQuizOpensWithTheFirstStarInAChordTrack() {
        assertTrue(PlayAlongUnlocks.earQuizOpen(mapOf(firstTrackKey to 100)))
        assertEquals(songs[0], PlayAlongUnlocks.opensAfter(songs[1].id))
        assertNull(PlayAlongUnlocks.opensAfter(songs[0].id))
    }
}
