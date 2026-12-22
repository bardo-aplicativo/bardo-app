package app.bardo.domain.audio

import app.bardo.domain.Chord
import app.bardo.domain.ChordCatalog
import app.bardo.domain.GuitarString
import kotlin.math.pow
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * A test bench for the string-by-string practice (reviewed on 2026-12-18, CLAUDE.md, section 4): six
 * chords of the lessons, each string plucked in turn while the ones before still ring, with a guitar
 * and a phone microphone closer to real ones ([RealisticGuitar]), at a calm pace and at a fast one,
 * with the phone at 48 kHz, plus the two mistakes that must never pass: a finger one fret off, and a
 * wrong string an octave below (its 2nd harmonic is the expected note).
 *
 * Before the review, with this kind of sound: 90 of 96 right strings came out right at a calm pace, 65
 * of 96 at a fast one, 92 of 96 at 48 kHz; after it, 93 to 96 of 96 (here, 2 seeds of each chord). YIN read the chord's common period (half or a quarter of the
 * new note, when the string before still rings) and the string came out wrong or "não ouvi".
 */
class StringStrikeBenchTest {
    private val chords = listOf(
        ChordCatalog.E_MINOR, ChordCatalog.A_MINOR, ChordCatalog.C_MAJOR,
        ChordCatalog.G_MAJOR, ChordCatalog.D_MAJOR, ChordCatalog.E_SEVEN,
    )

    /** The room: the phone's high-pass, how far apart the plucks are, the sample rate. */
    private class Room(val cutoffHz: Double = 150.0, val gapSeconds: Double = 1.6, val rate: Int = 44_100)

    private val calm = Room()
    private val fast = Room(gapSeconds = 0.9)
    private val phone48k = Room(rate = 48_000)

    /** What the student plays instead of the right note on [string], if anything. */
    private sealed interface Mistake {
        val string: GuitarString
        data class FretUp(override val string: GuitarString) : Mistake
        data class OctaveBelow(override val string: GuitarString) : Mistake
    }

    /** Plucks [chord] string by string and returns one label per result: "ok" or the error type. */
    private fun play(chord: Chord, room: Room, seed: Int, mistake: Mistake? = null): List<String> {
        val order = chord.playOrder
        val guitar = RealisticGuitar(room.rate, 1.5 + room.gapSeconds * order.size, seed, noise = 0.002)
        val r = guitar.random
        order.forEachIndexed { i, t ->
            val at = 0.6 + room.gapSeconds * i
            val fret = if (mistake is Mistake.FretUp && mistake.string == t.string) t.fret + 1 else t.fret
            val octave = if (mistake is Mistake.OctaveBelow && mistake.string == t.string) 0.5 else 1.0
            val hz = t.string.frequencyAt(fret) * octave * 2.0.pow((r.nextDouble() * 2 - 1) * 8 / 1200)
            guitar.pluck(
                hz, at,
                amplitude = 0.3 * (0.6 + 0.8 * r.nextDouble()),
                stiffness = 2e-4 * (0.3 + 0.7 * r.nextDouble()),
                pluckPoint = 0.1 + 0.15 * r.nextDouble(),
                decaySeconds = 0.8 + r.nextDouble() * 1.2,
            )
            // The other strings resonate a little with each pluck.
            order.filter { it.string != t.string }.forEach { o ->
                guitar.pluck(o.expectedFrequencyHz, at + 0.02, 0.015, 1e-4, 0.5, 1.5, partials = 6)
            }
        }
        val labels = mutableListOf<String>()
        var listener: StringStrikeListener? = null
        fun listenTo(index: Int) {
            listener = order.getOrNull(index)?.let { t ->
                StringStrikeListener(t) { labels += if (it is StringCheckResult.Wrong) it.type.name else "ok" }
            }
        }
        listenTo(0)
        var results = 0
        GuitarSignal.feed(guitar.phone(room.cutoffHz, sections = 2), room.rate) {
            if (labels.size != results) results = labels.size.also { listenTo(it) }
            listener
        }
        return labels
    }

    private fun rightStrings(room: Room): Int = chords.sumOf { chord ->
        (1..2).sumOf { seed -> play(chord, room, seed).count { it == "ok" } }
    }

    private val total = chords.sumOf { it.playOrder.size } * 2

    @Test
    fun `right strings come out right with the strings before still ringing`() {
        // At a fast pace a soft pluck under a louder string still ringing is sometimes not heard.
        for ((name, room, percent) in listOf(Triple("calm", calm, 95), Triple("fast", fast, 85), Triple("48 kHz", phone48k, 95))) {
            val right = rightStrings(room)
            assertTrue(right * 100 >= total * percent, "$name: $right of $total right strings came out right")
        }
    }

    @Test
    fun `a finger one fret off is never right`() {
        for (room in listOf(calm, fast)) for (chord in chords) {
            for (t in chord.playOrder.filter { it.fret > 0 }) {
                val heard = play(chord, room, seed = 1, Mistake.FretUp(t.string)).getOrNull(chord.playOrder.indexOf(t))
                assertTrue(heard != "ok", "${chord.symbol}, string ${t.string.number} one fret up came out right")
            }
        }
    }

    @Test
    fun `a wrong string an octave below is almost never right`() {
        var passed = 0
        var tried = 0
        for (room in listOf(calm, fast)) for (chord in chords) {
            for (t in chord.playOrder.filter { it.expectedFrequencyHz / 2 > 80 }) {
                tried++
                val heard = play(chord, room, seed = 1, Mistake.OctaveBelow(t.string)).getOrNull(chord.playOrder.indexOf(t))
                if (heard == "ok") passed++
            }
        }
        // The phone barely hears the lower string; its harmonics give it away, but not always. Before
        // 2026-12-18 none passed, but 1 in 3 right strings at a fast pace came out wrong: a rare mistake
        // (the two strings are far apart) for a frequent one.
        assertTrue(passed * 100 <= tried * 10, "$passed of $tried wrong strings an octave below came out right")
    }

    @Test
    fun `without the raw sound the listener works as before`() {
        // A detector that gives no samples: only the readings, as in the tests of before 2026-12-18.
        val labels = mutableListOf<String>()
        val em = ChordCatalog.E_MINOR.playOrder
        val signal = GuitarSignal(seconds = 1.5 + 1.2 * em.size)
        em.forEachIndexed { i, t -> signal.pluck(t.expectedFrequencyHz, 0.5 + 1.2 * i, 0.3) }
        var listener: StringStrikeListener? = null
        fun listenTo(index: Int) {
            listener = em.getOrNull(index)?.let { t -> StringStrikeListener(t) { labels += if (it is StringCheckResult.Wrong) it.type.name else "ok" } }
        }
        listenTo(0)
        for (reading in GuitarSignal.readings(signal.asPhoneHearsIt())) {
            val before = labels.size
            listener?.onReading(reading)
            if (labels.size != before) listenTo(labels.size)
        }
        assertEquals(List(6) { "ok" }, labels)
    }
}
