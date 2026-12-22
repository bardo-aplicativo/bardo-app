package app.bardo.tutoring.lesson

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SongPathTest {
    @Test
    fun everyUnitButTheBarreOneHasSongsInTheOrderAsked() {
        assertEquals(listOf(SongPath.Unit.MINOR, SongPath.Unit.MAJOR, SongPath.Unit.SEVENTH, SongPath.Unit.BARRE), SongPath.units)
        SongPath.units.dropLast(1).forEach { assertTrue(SongPath.of(it).size >= 3, "$it has songs") }
        assertTrue(SongPath.comingSoon(SongPath.Unit.BARRE))
        // The path goes unit by unit.
        assertEquals(SongPath.songs, SongPath.units.flatMap { SongPath.of(it) })
    }

    @Test
    fun eachUnitPlaysTheChordsOfItsLessonsAndOnlyChordsAlreadyTaught() {
        val taught = mutableSetOf<String>()
        SongPath.units.forEach { unit ->
            val family = when (unit) {
                SongPath.Unit.MINOR -> ChordFamily.MINOR
                SongPath.Unit.MAJOR -> ChordFamily.MAJOR
                SongPath.Unit.SEVENTH -> ChordFamily.SEVENTH
                SongPath.Unit.BARRE -> return@forEach
            }
            taught += ChordLessonCatalog.of(family).map { it.chord.id }
            val played = SongPath.of(unit).flatMap { it.track.chords }.map { it.id }.toSet()
            assertTrue(played.all { it in taught }, "$unit plays only chords already taught")
            assertTrue(ChordLessonCatalog.of(family).all { it.chord.id in played }, "$unit plays every chord of its lessons")
        }
    }

    @Test
    fun theSongsHaveTheirOwnIdsAndRecordsAndPlayOnOneAfterTheOther() {
        val ids = SongPath.songs.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
        val keys = SongPath.songs.map { PlayAlongCatalog.trackSongId(it.track) }
        assertEquals(keys.size, keys.toSet().size)
        assertTrue(keys.all { it.startsWith("path-") })
        SongPath.songs.zipWithNext().forEach { (a, b) -> assertEquals(b.id, PlayAlongCatalog.songAfter(a.id)?.id) }
        assertNull(PlayAlongCatalog.songAfter(SongPath.songs.last().id))
        assertEquals(SongPath.songs[3].track, PlayAlongCatalog.chordTrack(SongPath.songs[3].id))
    }

    @Test
    fun aUnitIsDoneWhenEverySongHasAStar() {
        val minors = SongPath.of(SongPath.Unit.MINOR)
        val key = { song: SongPath.Song -> PlayAlongCatalog.trackSongId(song.track) }
        val allButOne = minors.dropLast(1).associate { key(it) to 100 }
        assertEquals(minors.size - 1, SongPath.starred(SongPath.Unit.MINOR, allButOne))
        kotlin.test.assertFalse(SongPath.unitDone(SongPath.Unit.MINOR, allButOne))
        kotlin.test.assertFalse(SongPath.unitDone(SongPath.Unit.MINOR, allButOne + (key(minors.last()) to 49)))
        assertTrue(SongPath.unitDone(SongPath.Unit.MINOR, allButOne + (key(minors.last()) to 50)))
        kotlin.test.assertFalse(SongPath.unitDone(SongPath.Unit.BARRE, emptyMap()))
    }

    @Test
    fun theTomCheersFromHowFarTheStudentIs() {
        val key = { song: SongPath.Song -> PlayAlongCatalog.trackSongId(song.track) }
        assertEquals(SongPath.Cheer.Start(SongPath.songs.first()), SongPath.cheer(emptyMap()))
        val one = mapOf(key(SongPath.songs.first()) to 100)
        assertEquals(SongPath.Cheer.KeepGoing(SongPath.Unit.MINOR, 2), SongPath.cheer(one))
        val minors = SongPath.of(SongPath.Unit.MINOR).associate { key(it) to 100 }
        assertEquals(SongPath.Cheer.KeepGoing(SongPath.Unit.MAJOR, SongPath.of(SongPath.Unit.MAJOR).size), SongPath.cheer(minors))
        assertEquals(SongPath.Cheer.AllDone, SongPath.cheer(SongPath.songs.associate { key(it) to 100 }))
    }

    @Test
    fun theNextSongToPlayIsTheFirstStillWithoutAStar() {
        val key = { song: SongPath.Song -> PlayAlongCatalog.trackSongId(song.track) }
        val (first, second) = SongPath.songs
        assertEquals(first, SongPath.nextToEarn(emptyMap()))
        assertEquals(first, SongPath.nextToEarn(mapOf(key(first) to 49)), "played but no star yet")
        assertEquals(second, SongPath.nextToEarn(mapOf(key(first) to 50)))
        assertTrue(PlayAlongUnlocks.isOpen(mapOf(key(first) to 50), second.id), "the next one is open")
        kotlin.test.assertNull(SongPath.nextToEarn(SongPath.songs.associate { key(it) to 100 }))
    }

    @Test
    fun eachUnitBannerNamesTheChordsItBringsIn() {
        assertEquals(listOf("Em", "Am", "Dm"), SongPath.newChords(SongPath.Unit.MINOR).map { it.symbol })
        assertEquals(setOf("C", "G", "D", "A", "E"), SongPath.newChords(SongPath.Unit.MAJOR).map { it.symbol }.toSet())
        assertEquals(setOf("E7", "A7", "D7", "G7", "B7"), SongPath.newChords(SongPath.Unit.SEVENTH).map { it.symbol }.toSet())
        assertTrue(SongPath.newChords(SongPath.Unit.BARRE).isEmpty())
    }

    @Test
    fun theSongToReviewIsTheWeakestWithOnlyOneStar() {
        val key = { song: SongPath.Song -> PlayAlongCatalog.trackSongId(song.track) }
        val (first, second, third) = SongPath.songs
        kotlin.test.assertNull(SongPath.toReview(emptyMap()))
        kotlin.test.assertNull(SongPath.toReview(mapOf(key(first) to 49)), "no star yet: that is the next song, not a review")
        kotlin.test.assertNull(SongPath.toReview(mapOf(key(first) to 80)), "two stars need no review")
        assertEquals(first, SongPath.toReview(mapOf(key(first) to 60)))
        assertEquals(second, SongPath.toReview(mapOf(key(first) to 70, key(second) to 55, key(third) to 90)))
        assertEquals(first, SongPath.toReview(mapOf(key(first) to 60, key(second) to 60)), "a tie goes to the earliest")
    }
}
