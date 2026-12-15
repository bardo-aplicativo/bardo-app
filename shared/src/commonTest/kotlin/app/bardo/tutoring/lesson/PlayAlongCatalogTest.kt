package app.bardo.tutoring.lesson

import app.bardo.tutoring.rhythm.ChordTrack
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PlayAlongCatalogTest {

    @Test
    fun theChordTracksUseOnlyChordsThatHaveALesson() {
        PlayAlongCatalog.chordTracks.forEach { track ->
            assertTrue(track.chords.size >= 2, "${track.id} does not change chords")
            track.chords.forEach { assertTrue(ChordLessonCatalog.byChordId(it.id) != null, "${track.id}: ${it.symbol} has no lesson") }
        }
        val ids = PlayAlongCatalog.chordTracks.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
    }

    @Test
    fun aSingleChordTrackIsTheOldPlayAlong() {
        val track = ChordTrack.single(app.bardo.domain.ChordCatalog.E_MINOR)
        assertEquals(PlayAlong.PLAYING_BARS * PlayAlong.BEATS_PER_BAR, track.strumBeatSeconds.size)
        assertEquals(PlayAlong.COUNT_IN_BARS * PlayAlong.BEATS_PER_BAR * PlayAlong.BEAT_MILLIS / 1000.0, track.strumBeatSeconds.first())
        assertEquals(listOf(0.0, 1.0, 2.0, 3.0), track.countInSeconds)
    }
}
