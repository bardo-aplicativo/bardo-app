package app.bardo.tutoring.rhythm

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ChordToPractiseTest {
    private fun chord(symbol: String, right: Int, beats: Int) = TimedStrumState.ChordSummary(symbol, right, beats, correct = right * 100 >= beats * 80, level = null)

    private fun summary(vararg chords: TimedStrumState.ChordSummary) =
        TimedStrumState.Summary(chords.sumOf { it.onTimeAndRight }, chords.sumOf { it.beats }, correct = false, level = null, perChord = chords.toList())

    @Test
    fun theChordToPractiseIsTheOneThatCameOutWorst() {
        assertEquals("Dm", summary(chord("Am", 6, 8), chord("Dm", 3, 8), chord("Em", 4, 4)).toPractise?.chordSymbol)
        // 5 of 8 is 62%, 2 of 4 is 50%: the share decides, not the count.
        assertEquals("Dm", summary(chord("Am", 5, 8), chord("Dm", 2, 4)).toPractise?.chordSymbol)
        assertEquals("Am", summary(chord("Am", 4, 8), chord("Dm", 2, 4)).toPractise?.chordSymbol, "a tie goes to the first")
        assertEquals("Dm", summary(chord("Am", 6, 8), chord("Dm", 2, 4)).toPractise?.chordSymbol)
    }

    @Test
    fun noChordToPractiseWithOneChordOrWhenEveryChordCameOutWhole() {
        assertNull(summary(chord("Em", 3, 16)).toPractise)
        assertNull(summary(chord("Am", 8, 8), chord("Dm", 8, 8)).toPractise)
        assertNull(TimedStrumState.Summary(10, 16, correct = false, level = null).toPractise)
    }
}
