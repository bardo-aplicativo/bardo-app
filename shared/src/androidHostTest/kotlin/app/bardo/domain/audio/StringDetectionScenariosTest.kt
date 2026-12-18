package app.bardo.domain.audio

import app.bardo.domain.ChordCatalog
import app.bardo.domain.StringTarget
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The student plays the Mi menor string by string, as in lesson 3, while the string before is
 * still ringing. The sound is synthesized ([GuitarSignal]) and goes through the real YIN, then
 * through [StringStrikeListener], one listener per string, as the practice does, with the raw sound
 * too (since 2026-12-18 the listener also looks at the spectrum).
 *
 * Before the review of 2026-12-09, with this same sound, 37 of 72 right strings came out right: the
 * string before, still ringing, was taken as the new one. Real guitar recordings still have to
 * confirm the provisional values (docs/teste-tarsos.md).
 */
class StringDetectionScenariosTest {
    private val em = ChordCatalog.E_MINOR.playOrder

    /** What the student does on each fretted string (strings 5 and 4 of the Mi menor). */
    private enum class Fretted { RIGHT, ONE_FRET_LOW, ONE_FRET_HIGH, NOT_PRESSED, MUTED }

    /** Plays the six strings [gapSeconds] apart and returns one short label per result, in order. */
    private fun play(fretted: Fretted, gapSeconds: Double, softEvery2nd: Double = 1.0): List<String> {
        val signal = GuitarSignal(seconds = 1.5 + gapSeconds * em.size)
        em.forEachIndexed { i, t ->
            val at = 0.5 + gapSeconds * i
            val amplitude = if (i % 2 == 0) 0.3 else 0.3 * softEvery2nd
            val fret = when {
                t.fret == 0 -> 0
                fretted == Fretted.ONE_FRET_LOW -> t.fret - 1
                fretted == Fretted.ONE_FRET_HIGH -> t.fret + 1
                fretted == Fretted.NOT_PRESSED -> 0
                else -> t.fret
            }
            if (t.fret > 0 && fretted == Fretted.MUTED) signal.thud(at) else signal.pluck(t.string.frequencyAt(fret), at, amplitude)
        }

        val labels = mutableListOf<String>()
        var listener: StringStrikeListener? = null
        fun listenTo(index: Int) {
            listener = if (index < em.size) StringStrikeListener(em[index]) { labels += label(it) } else null
        }
        listenTo(0)
        var results = 0
        GuitarSignal.feed(signal.asPhoneHearsIt()) {
            if (labels.size != results) results = labels.size.also { listenTo(it) }
            listener
        }
        return labels
    }

    private fun label(result: StringCheckResult) = when (result) {
        is StringCheckResult.Correct -> "certo"
        is StringCheckResult.Wrong -> result.type.name
    }

    /** What each string should give: the open ones are always right; the fretted ones depend on [fretted]. */
    private fun expected(fretted: String) = em.map { t: StringTarget.Play -> if (t.fret == 0) "certo" else fretted }

    @Test
    fun `every right string is right, at a normal pace, with the one before still ringing`() {
        for (gap in listOf(0.7, 1.2)) for (soft in listOf(1.0, 0.5)) {
            assertEquals(List(6) { "certo" }, play(Fretted.RIGHT, gap, soft), "gap $gap s, every 2nd string at $soft")
        }
    }

    @Test
    fun `a finger one fret off is another note`() {
        assertEquals(expected("OTHER_NOTE"), play(Fretted.ONE_FRET_LOW, 0.8))
        assertEquals(expected("OTHER_NOTE"), play(Fretted.ONE_FRET_HIGH, 0.8))
    }

    @Test
    fun `a finger that does not press is the open string`() {
        assertEquals(expected("OPEN_STRING"), play(Fretted.NOT_PRESSED, 0.8))
    }

    @Test
    fun `a dead string is muted, even with the one before still ringing`() {
        assertEquals(expected("MUTED"), play(Fretted.MUTED, 0.8))
    }
}
