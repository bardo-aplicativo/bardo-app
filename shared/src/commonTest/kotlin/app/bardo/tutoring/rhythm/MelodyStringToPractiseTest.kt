package app.bardo.tutoring.rhythm

import app.bardo.domain.GuitarString
import app.bardo.domain.StringTarget
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class MelodyStringToPractiseTest {
    private fun note(string: GuitarString, fret: Int = 0) =
        MelodyTrack.MelodyNote(StringTarget.Play(string, fret, if (fret == 0) null else 1))

    private val R = BeatResult.RIGHT
    private val W = BeatResult.WRONG_CHORD
    private val L = BeatResult.LATE

    @Test
    fun theStringToPractiseIsTheOneThatCameOutWorst() {
        val track = MelodyTrack("t", listOf(note(GuitarString.SECOND), note(GuitarString.SECOND), note(GuitarString.THIRD), note(GuitarString.THIRD), note(GuitarString.FIRST)))
        assertEquals(GuitarString.THIRD, track.stringToPractise(listOf(R, W, W, L, R)))
        // 1 of 2 on each: the lowest string number wins the tie.
        assertEquals(GuitarString.SECOND, track.stringToPractise(listOf(R, W, R, W, R)))
    }

    @Test
    fun noStringToPractiseWithOneStringOrWhenEveryStringCameOutWhole() {
        val one = MelodyTrack("one", listOf(note(GuitarString.SECOND), note(GuitarString.SECOND, 1)))
        assertNull(one.stringToPractise(listOf(W, W)))
        val two = MelodyTrack("two", listOf(note(GuitarString.SECOND), note(GuitarString.THIRD)))
        assertNull(two.stringToPractise(listOf(R, R)))
    }
}
