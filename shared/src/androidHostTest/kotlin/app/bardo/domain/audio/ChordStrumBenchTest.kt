package app.bardo.domain.audio

import app.bardo.domain.Chord
import app.bardo.domain.ChordCatalog
import app.bardo.domain.GuitarString
import kotlin.math.pow
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * A test bench for the whole chord strummed at once (reviewed on 2026-12-17, CLAUDE.md, section 3):
 * every chord of the lessons, strummed right and with each mistake a beginner makes (a finger one fret
 * off, a finger that does not press, an open string fretted, a muted string), in the conditions of a
 * real room: strings a little out of tune one by one, the whole guitar a quarter of a tone off,
 * bright steel strings, a phone at 48 kHz, and the reference track leaking from the phone's speaker.
 * The sound is synthesized ([GuitarSignal]); real guitar recordings still have to confirm the values.
 *
 * Not every mistake can be heard in a strum: a muted string whose note another string also makes (a
 * harmonic of a lower string) sounds the same, by design ([ChordStrumChecker]). The bench counts the
 * wrong notes, which always change what is heard. With the track in the speaker a few more slip by
 * (the track's own thin strings crowd the sound around a wrong note on the 1st or 2nd string).
 */
class ChordStrumBenchTest {
    private val chords = listOf(
        ChordCatalog.E_MINOR, ChordCatalog.A_MINOR, ChordCatalog.D_MINOR, ChordCatalog.C_MAJOR, ChordCatalog.G_MAJOR,
        ChordCatalog.D_MAJOR, ChordCatalog.A_MAJOR, ChordCatalog.E_MAJOR, ChordCatalog.E_SEVEN, ChordCatalog.A_SEVEN,
        ChordCatalog.D_SEVEN, ChordCatalog.G_SEVEN, ChordCatalog.B_SEVEN,
    )

    /** How the student, the guitar and the room sound. [leak]: the track in the speaker, as a fraction of the student's strum. */
    private class Room(
        val rate: Int = 44_100,
        val detuneCents: Double = 10.0,
        val offsetCents: Double = 0.0,
        val brightness: Double = 0.5,
        val sustain: Double = 2.5,
        val leak: Double = 0.0,
    )

    private val at = 0.7

    /** [frets]: what the left hand does differently (-1: a muted string). */
    private fun render(room: Room, chord: Chord, frets: Map<GuitarString, Int>, seed: Int, student: Boolean = true): FloatArray {
        val random = Random(seed * 31 + 7)
        val signal = GuitarSignal(sampleRate = room.rate, seconds = 2.0, seed = seed)
        if (student) {
            chord.playOrder.forEachIndexed { i, t ->
                val fret = frets[t.string] ?: t.fret
                val start = at + i * 0.012
                if (fret < 0) {
                    signal.thud(start, 0.12)
                } else {
                    val cents = (random.nextDouble() * 2 - 1) * room.detuneCents + room.offsetCents
                    val amplitude = 0.25 * (0.7 + 0.6 * random.nextDouble())
                    signal.pluck(t.string.frequencyAt(fret) * 2.0.pow(cents / 1200), start, amplitude, room.sustain, room.brightness)
                }
            }
        }
        val audio = signal.asPhoneHearsIt()
        if (room.leak > 0) {
            // The app's own track, the expected chord, through a phone speaker (little below 300 Hz).
            val track = GuitarSignal(sampleRate = room.rate, seconds = 2.0, seed = seed + 99, noiseRms = 0.0)
            chord.playOrder.forEachIndexed { i, t -> track.pluck(t.string.frequencyAt(t.fret), at + i * 0.018, 0.25 * room.leak, 2.5, 0.6) }
            val leak = track.asPhoneHearsIt(cutoffHz = 300.0)
            for (k in audio.indices) audio[k] = (audio[k] + leak[k]).coerceIn(-1f, 1f)
        }
        return audio
    }

    private fun listen(chord: Chord, audio: FloatArray, rate: Int, echo: StrumEcho? = null): List<Strum> {
        val strums = mutableListOf<Strum>()
        val listener = ChordStrumListener(chord) { strums += it }
        listener.echo = echo
        val hop = PitchDefaults.HOP_SIZE
        var i = 0
        while (i + hop <= audio.size) {
            listener.onSamples(audio.copyOfRange(i, i + hop), hop, rate)
            i += hop
        }
        return strums
    }

    /** The track heard alone, as in the bar to get ready ([app.bardo.tutoring.rhythm.TrackEchoCheck]). */
    private fun echo(room: Room, chord: Chord, seed: Int): StrumEcho? {
        if (room.leak == 0.0) return null
        val alone = listen(chord, render(room, chord, emptyMap(), seed + 500, student = false), room.rate)
        return StrumEcho.quietest(alone.map { StrumEcho(it.levelDb, it.peaks) })
    }

    /** The wrong notes a beginner plays: every fretted string one fret off or not pressed, every open string fretted. */
    private fun wrongNotes(chord: Chord): List<Map<GuitarString, Int>> = chord.playOrder.flatMap { t ->
        if (t.fret > 0) listOfNotNull(mapOf(t.string to 0), mapOf(t.string to t.fret + 1), if (t.fret > 1) mapOf(t.string to t.fret - 1) else null)
        else listOf(mapOf(t.string to 1))
    }

    private class Score(var right: Int = 0, var strums: Int = 0, var caught: Int = 0, var mistakes: Int = 0, val missed: MutableList<String> = mutableListOf())

    private fun bench(room: Room, seed: Int = 1): Score {
        val score = Score()
        for (chord in chords) {
            val echo = echo(room, chord, seed)
            val heard = listen(chord, render(room, chord, emptyMap(), seed), room.rate, echo).filter { !it.underTrack }
            score.strums++
            if (heard.singleOrNull()?.check == StrumCheck.Correct) score.right++
            for (hand in wrongNotes(chord)) {
                score.mistakes++
                val wrong = listen(chord, render(room, chord, hand, seed), room.rate, echo).filter { !it.underTrack }
                if (wrong.none { it.check == StrumCheck.Correct }) score.caught++ else score.missed += "${chord.symbol} $hand"
            }
        }
        return score
    }

    private fun assertBench(name: String, room: Room, minRight: Int, minCaughtPercent: Int) {
        val score = bench(room)
        assertTrue(score.right >= minRight, "$name: ${score.right} of ${score.strums} right strums heard as right")
        assertTrue(score.caught * 100 >= minCaughtPercent * score.mistakes, "$name: ${score.caught} of ${score.mistakes} wrong notes caught; missed ${score.missed}")
    }

    @Test
    fun `strings a little out of tune one by one`() = assertBench("detune", Room(detuneCents = 15.0), minRight = 13, minCaughtPercent = 97)

    @Test
    fun `the whole guitar 40 cents low, or 30 cents high`() {
        assertBench("flat", Room(offsetCents = -40.0, detuneCents = 8.0), minRight = 12, minCaughtPercent = 97)
        assertBench("sharp", Room(offsetCents = 30.0, detuneCents = 8.0), minRight = 12, minCaughtPercent = 97)
    }

    @Test
    fun `bright steel strings, and a phone at 48 kHz`() {
        assertBench("steel", Room(brightness = 0.9, sustain = 4.0), minRight = 12, minCaughtPercent = 97)
        assertBench("48 kHz", Room(rate = 48_000), minRight = 13, minCaughtPercent = 97)
    }

    @Test
    fun `with the reference track in the speaker, the student's strum is still checked`() =
        assertBench("track", Room(leak = 0.1), minRight = 12, minCaughtPercent = 95)

    @Test
    fun `the reference track alone in the speaker is never a right strum`() {
        val room = Room(leak = 0.25)
        for (chord in chords) {
            val alone = listen(chord, render(room, chord, emptyMap(), 1, student = false), room.rate, echo(room, chord, 1))
            assertTrue(alone.all { it.underTrack }, "${chord.symbol}: $alone")
            // Before the fix, nothing told it apart from the student: the track alone was a right strum.
            assertEquals(StrumCheck.Correct, listen(chord, render(room, chord, emptyMap(), 1, student = false), room.rate).single().check)
        }
    }
}
