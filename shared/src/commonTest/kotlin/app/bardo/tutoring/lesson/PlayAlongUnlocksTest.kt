package app.bardo.tutoring.lesson

import app.bardo.tutoring.gamification.PracticeEvent
import app.bardo.tutoring.gamification.XpRules
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PlayAlongUnlocksTest {
    private val songs = PlayAlongCatalog.songs
    private fun melodyKey(id: String) = "melody-$id-60"
    private val firstTrack = songs.filterIsInstance<PlayAlongSong.Chords>().first()
    private val firstTrackKey = PracticeEvent.chordSongId(firstTrack.track.chords.map { it.symbol })

    @Test
    fun atTheStartOnlyTheFirstSongIsOpen() {
        assertTrue(PlayAlongUnlocks.isOpen(emptyMap(), songs[0].id))
        songs.drop(1).forEach { assertFalse(PlayAlongUnlocks.isOpen(emptyMap(), it.id), it.id) }
        assertFalse(PlayAlongUnlocks.earQuizOpen(emptyMap()))
    }

    @Test
    fun oneStarOnASongOpensTheNextOneOnly() {
        val bests = mapOf(melodyKey(songs[0].id) to XpRules.ONE_STAR_PERCENT)
        assertTrue(PlayAlongUnlocks.isOpen(bests, songs[1].id))
        assertFalse(PlayAlongUnlocks.isOpen(bests, songs[2].id))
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
