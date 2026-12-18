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

    @Test
    fun theMelodiesStayInTheFirstPositionAndFillWholeBars() {
        PlayAlongCatalog.melodies.forEach { melody ->
            melody.notes.forEach { assertTrue(it.target.fret <= 3, "${melody.id}: fret ${it.target.fret}") }
            assertEquals(0.0, melody.notes.sumOf { it.beats } % melody.beatsPerBar, "${melody.id} does not end on a bar line")
        }
        val ids = PlayAlongCatalog.melodies.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
        assertEquals(PlayAlongCatalog.TWINKLE, PlayAlongCatalog.melody("twinkle"))
    }

    @Test
    fun theNotesOfAMelodyComeOnTheirBeats() {
        val twinkle = PlayAlongCatalog.TWINKLE
        val t = twinkle.noteSeconds
        assertEquals(4.0, t[0]) // after the bar to get ready, at 60 beats per minute
        assertEquals(10.0, t[6]) // "G" lasts two beats
        assertEquals(12.0, t[7])
    }

    @Test
    fun songsWithAStarCountMelodiesAtAnySpeedAndChordTracks() {
        val melody = PlayAlongCatalog.melodies.first().id
        val track = PlayAlongCatalog.chordTracks.first()
        val bests = mapOf(
            "melody-$melody-45" to 40,
            "melody-$melody-80" to 60, // one star at the fast speed is enough
            app.bardo.tutoring.gamification.PracticeEvent.chordSongId(track.chords.map { it.symbol }) to 49, // below one star
        )
        kotlin.test.assertEquals(1, PlayAlongCatalog.songsWithAStar(bests))
        kotlin.test.assertEquals(0, PlayAlongCatalog.songsWithAStar(emptyMap()))
        kotlin.test.assertEquals(PlayAlongCatalog.melodies.size + PlayAlongCatalog.eMinorVariations.size + PlayAlongCatalog.chordTracks.size, PlayAlongCatalog.songCount)
    }

    @Test
    fun theNextSongFollowsTheListAndTheLastHasNone() {
        val songs = PlayAlongCatalog.songs
        songs.zipWithNext().forEach { (a, b) -> assertEquals(b, PlayAlongCatalog.songAfter(a.id)) }
        assertEquals(null, PlayAlongCatalog.songAfter(songs.last().id))
        assertEquals(null, PlayAlongCatalog.songAfter("no-such-song"))
        assertEquals(songs.map { it.id }.size, songs.map { it.id }.toSet().size)
    }

    @Test
    fun theMiMenorVariationsAskForStrumsOnlyOnTheirBeats() {
        val long = PlayAlongCatalog.E_MINOR_LONG
        assertEquals(8, long.beatChords.size) // one strum in each of the 8 bars
        assertEquals(listOf(4.0, 8.0, 12.0), long.strumBeatSeconds.take(3)) // beat 1 of each bar, after the bar to get ready
        val half = PlayAlongCatalog.E_MINOR_HALF
        assertEquals(listOf(4.0, 6.0, 8.0, 10.0), half.strumBeatSeconds.take(4)) // beats 1 and 3
        val waltz = PlayAlongCatalog.E_MINOR_WALTZ
        assertEquals(listOf(3.0, 4.0, 5.0, 6.0), waltz.strumBeatSeconds.take(4)) // a bar of 3 to get ready, then every beat
        assertEquals(18, waltz.beatChords.size)
        assertEquals(listOf("Em", "E"), PlayAlongCatalog.E_MINOR_E_MAJOR.chords.map { it.symbol })
        PlayAlongCatalog.eMinorVariations.forEach { assertEquals("Em", it.bars.first().symbol, it.id) }
    }

    @Test
    fun aTrackPlaysEveryBeatUnlessItSaysOtherwise() {
        val track = PlayAlongCatalog.E_MINOR_A_MINOR
        assertEquals(track.bars.size * track.beatsPerBar, track.beatChords.size)
        assertEquals((0 until track.beatChords.size).map { (track.countInBeats + it) * track.beatSeconds }, track.strumBeatSeconds)
    }
}
