package app.bardo.domain.audio

import app.bardo.domain.Chord
import app.bardo.domain.ChordCatalog
import app.bardo.domain.GuitarString
import app.bardo.domain.StringTarget
import kotlin.math.abs
import kotlin.math.pow
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The whole Mi menor strummed at once, as in the lesson that plays along in time. The sound is
 * synthesized ([GuitarSignal]: six plucked strings a few milliseconds apart, as the pick crosses
 * them, heard by a phone microphone) and goes through [ChordStrumListener], the same way the
 * microphone's raw sound does. Real guitar recordings still have to confirm the provisional values.
 */
class ChordStrumScenariosTest {
    private val em = ChordCatalog.E_MINOR

    /** What the student's left hand does, string by string (null: as in the chord). */
    private class Hand(val frets: Map<GuitarString, Int?> = emptyMap(), val strummed: Set<GuitarString> = GuitarString.entries.toSet())

    private fun strum(signal: GuitarSignal, at: Double, hand: Hand = Hand(), amplitude: Double = 0.25, chord: Chord = em) {
        chord.playOrder.filter { it.string in hand.strummed }.forEachIndexed { i, t ->
            val start = at + i * 0.012 // the pick crosses one string every ~12 ms, 6th to 1st
            if (hand.frets.containsKey(t.string) && hand.frets[t.string] == null) {
                signal.thud(start, amplitude * 0.5)
            } else {
                val fret = hand.frets[t.string] ?: t.fret
                signal.pluck(t.string.frequencyAt(fret), start, amplitude * (0.8 + 0.4 * ((i * 7) % 5) / 4.0))
            }
        }
    }

    private fun listen(signal: GuitarSignal, chord: Chord = em): List<Strum> {
        val strums = mutableListOf<Strum>()
        val listener = ChordStrumListener(chord) { strums += it }
        val audio = signal.asPhoneHearsIt()
        val hop = PitchDefaults.HOP_SIZE
        var i = 0
        while (i + hop <= audio.size) {
            listener.onSamples(audio.copyOfRange(i, i + hop), hop, signal.sampleRate)
            i += hop
        }
        return strums
    }

    private fun one(hand: Hand): StrumCheck {
        val signal = GuitarSignal(seconds = 1.5)
        strum(signal, 0.5, hand)
        val strums = listen(signal)
        assertEquals(1, strums.size, "one strum, one result: $strums")
        return strums.single().check
    }

    private fun Double.isNear(note: Double) = abs(StringChecker.cents(this, note)) < 50

    @Test
    fun `the Mi menor strummed right is right`() {
        for (seed in 1..4) {
            val signal = GuitarSignal(seconds = 1.5, seed = seed)
            strum(signal, 0.5)
            assertEquals(StrumCheck.Correct, listen(signal).single().check, "seed $seed")
        }
    }

    @Test
    fun `the Mi maior instead of the Mi menor is a wrong note, G sharp`() {
        // Finger 1 on the 3rd string, 1st fret: G♯3 instead of G3.
        val check = one(Hand(mapOf(GuitarString.THIRD to 1))) as StrumCheck.Wrong
        assertTrue(check.extraNotesHz.any { it.isNear(GuitarString.THIRD.frequencyAt(1)) }, "$check")
        assertTrue(GuitarString.THIRD in check.silentStrings, "the G3 did not sound: $check")
    }

    @Test
    fun `a finger one fret off is a wrong note`() {
        for ((string, fret) in listOf(GuitarString.FIFTH to 1, GuitarString.FOURTH to 1, GuitarString.FOURTH to 3)) {
            val check = one(Hand(mapOf(string to fret)))
            assertTrue(check is StrumCheck.Wrong && check.extraNotesHz.isNotEmpty(), "$string fret $fret: $check")
        }
    }

    @Test
    fun `a finger that does not press is a wrong note`() {
        val check = one(Hand(mapOf(GuitarString.FOURTH to 0)))  // open D3 instead of E3
        assertTrue(check is StrumCheck.Wrong && check.extraNotesHz.any { it.isNear(GuitarString.FOURTH.openFrequencyHz) }, "$check")
    }

    @Test
    fun `a muted 5th or 3rd string is a string that did not sound`() {
        for (string in listOf(GuitarString.FIFTH, GuitarString.THIRD)) {
            val check = one(Hand(mapOf(string to null)))
            assertTrue(check is StrumCheck.Wrong && string in check.silentStrings, "$string: $check")
        }
    }

    @Test
    fun `strumming only the thin strings leaves the 5th string silent`() {
        val check = one(Hand(strummed = setOf(GuitarString.THIRD, GuitarString.SECOND, GuitarString.FIRST)))
        assertTrue(check is StrumCheck.Wrong && GuitarString.FIFTH in check.silentStrings, "$check")
    }

    @Test
    fun `all strings muted is not heard`() {
        val signal = GuitarSignal(seconds = 1.5)
        em.playOrder.forEachIndexed { i, _ -> signal.thud(0.5 + i * 0.012, 0.15) }
        val strums = listen(signal)
        assertEquals(listOf<StrumCheck>(StrumCheck.NotHeard), strums.map { it.check })
    }

    @Test
    fun `silence and room noise give no strum`() {
        assertTrue(listen(GuitarSignal(seconds = 3.0, noiseRms = 0.003)).isEmpty())
    }

    @Test
    fun `one strum per beat at 60 bpm, each on time within a few milliseconds`() {
        val signal = GuitarSignal(seconds = 5.5)
        val beats = listOf(0.5, 1.5, 2.5, 3.5, 4.5)
        beats.forEach { strum(signal, it, amplitude = 0.2 + 0.05 * (it % 2)) }
        val strums = listen(signal)
        assertEquals(beats.size, strums.size, "$strums")
        strums.zip(beats).forEach { (strum, beat) ->
            assertEquals(StrumCheck.Correct, strum.check, "beat $beat")
            assertTrue(abs(strum.atSeconds - beat) < 0.01, "heard at ${strum.atSeconds}, played at $beat")
        }
    }

    @Test
    fun `another chord is checked against its own notes`() {
        val am = ChordCatalog.A_MINOR
        val signal = GuitarSignal(seconds = 1.5)
        strum(signal, 0.5, chord = am)
        assertEquals(StrumCheck.Correct, listen(signal, am).single().check)
        // The Mi menor strummed while the Lá menor is expected is wrong.
        val wrong = GuitarSignal(seconds = 1.5)
        strum(wrong, 0.5)
        assertTrue(listen(wrong, am).single().check is StrumCheck.Wrong)
    }

    @Test
    fun `the whole guitar a quarter of a tone low is still right, and a wrong note is still wrong`() {
        // Reviewed on 2026-12-17: before, every note was "outside the chord" past 35 cents.
        fun flat(frets: Map<GuitarString, Int> = emptyMap()): StrumCheck {
            val signal = GuitarSignal(seconds = 1.5)
            em.playOrder.forEachIndexed { i, t ->
                val hz = t.string.frequencyAt(frets[t.string] ?: t.fret) * 2.0.pow(-45.0 / 1200)
                signal.pluck(hz, 0.5 + i * 0.012, 0.25)
            }
            return listen(signal).single().check
        }
        assertEquals(StrumCheck.Correct, flat())
        assertTrue(flat(mapOf(GuitarString.THIRD to 1)) is StrumCheck.Wrong, "the Mi maior, 45 cents low")
    }

    /** The app's own track (the Mi menor) in the phone's speaker, [level] times as loud as the student's strum. */
    private fun withTrack(signal: GuitarSignal, at: Double, level: Double): FloatArray {
        val audio = signal.asPhoneHearsIt()
        val track = GuitarSignal(seconds = audio.size.toDouble() / signal.sampleRate, seed = 9, noiseRms = 0.0)
        em.playOrder.forEachIndexed { i, t -> track.pluck(t.string.frequencyAt(t.fret), at + i * 0.018, 0.25 * level) }
        val leak = track.asPhoneHearsIt(cutoffHz = 300.0)
        return FloatArray(audio.size) { (audio[it] + leak[it]).coerceIn(-1f, 1f) }
    }

    private fun listen(audio: FloatArray, echo: StrumEcho?): List<Strum> {
        val strums = mutableListOf<Strum>()
        val listener = ChordStrumListener(em) { strums += it }
        listener.echo = echo
        val hop = PitchDefaults.HOP_SIZE
        var i = 0
        while (i + hop <= audio.size) {
            listener.onSamples(audio.copyOfRange(i, i + hop), hop, 44_100)
            i += hop
        }
        return strums
    }

    /** The track heard alone, as in the bar to get ready. */
    private fun trackAlone(level: Double): StrumEcho {
        val strum = listen(withTrack(GuitarSignal(seconds = 1.5, seed = 5), 0.5, level), echo = null).single()
        return StrumEcho(strum.levelDb, strum.peaks)
    }

    @Test
    fun `the reference track alone in the speaker is not the student`() {
        val alone = listen(withTrack(GuitarSignal(seconds = 1.5), 0.5, 0.3), echo = null).single()
        assertEquals(StrumCheck.Correct, alone.check, "without the measure, the track alone sounds like a right strum")
        val heard = listen(withTrack(GuitarSignal(seconds = 1.5), 0.5, 0.3), trackAlone(0.3)).single()
        assertTrue(heard.underTrack, "$heard")
        assertEquals(StrumCheck.NotHeard, heard.check)
    }

    @Test
    fun `over the reference track, a right strum is right and the Mi maior is wrong`() {
        val echo = trackAlone(0.2)
        val right = GuitarSignal(seconds = 1.5).also { strum(it, 0.5) }
        assertEquals(StrumCheck.Correct, listen(withTrack(right, 0.5, 0.2), echo).single().check)
        val major = GuitarSignal(seconds = 1.5).also { strum(it, 0.5, Hand(mapOf(GuitarString.THIRD to 1))) }
        val check = listen(withTrack(major, 0.5, 0.2), echo).single().check
        assertTrue(check is StrumCheck.Wrong && check.extraNotesHz.any { it.isNear(GuitarString.THIRD.frequencyAt(1)) }, "$check")
    }

    @Test
    fun `over the reference track, a muted 5th string is still a string that did not sound`() {
        val echo = trackAlone(0.1)
        val muted = GuitarSignal(seconds = 1.5).also { strum(it, 0.5, Hand(mapOf(GuitarString.FIFTH to null))) }
        val check = listen(withTrack(muted, 0.5, 0.1), echo).single().check
        assertTrue(check is StrumCheck.Wrong && GuitarString.FIFTH in check.silentStrings, "$check")
    }

    private val StringTarget.Play.note get() = expectedFrequencyHz
}
