package app.bardo.domain.audio

import app.bardo.domain.Chord
import app.bardo.domain.StringTarget
import kotlin.math.abs

/**
 * Checks a whole chord strummed at once (decided in 2026-12-09; before, only string by string,
 * CLAUDE.md, section 3), from the peaks of its sound ([SpectrumPeaks]). Protected zone (CLAUDE.md, section 7).
 *
 * The app knows which chord it expects, so it does not need to recognize any chord, only to check this one:
 *
 * - **A note that is not in the chord:** every peak should be one of the chord's notes or a harmonic of
 *   one (2×, 3×… up to [HARMONICS]×). A loud peak that is neither is a finger in the wrong place or a
 *   wrong string (for example G♯ instead of G: the Mi maior instead of the Mi menor).
 * - **A string that did not sound:** each string whose note no other string also makes (not a
 *   harmonic of a lower note of the chord) must give its own peak. In the Mi menor these are the
 *   5th (B2) and the 3rd (G3). The others share their note with a harmonic of a lower string and
 *   cannot be told apart in a strum. Below [LOWEST_CHECKED_HZ] (the 6th string) the phone hears too
 *   little (CLAUDE.md, section 4).
 */
object ChordStrumChecker {
    /** How many harmonics of each string explain a peak. */
    const val HARMONICS = 8

    /** A peak is a note (or harmonic) within this many cents, plus [CENTS_PER_HARMONIC] per harmonic. */
    const val MATCH_CENTS = 35.0
    const val CENTS_PER_HARMONIC = 2.0

    /** PROVISIONAL, confirm with real guitar recordings. A note outside the chord this close to the loudest peak is a mistake. */
    const val EXTRA_NOTE_DB = 20.0

    /** PROVISIONAL. A string sounded if its note is this close to the loudest peak. */
    const val PRESENT_DB = 35.0

    /**
     * PROVISIONAL. Notes outside the chord are looked for in this range: below, the guitar's body
     * resonates by itself (about 100 Hz); above, there are mostly harmonics.
     */
    const val EXTRA_LOWEST_HZ = 112.0
    const val EXTRA_HIGHEST_HZ = 700.0

    /** Strings below this are not checked one by one: the phone barely hears them. */
    const val LOWEST_CHECKED_HZ = 100.0

    fun check(chord: Chord, peaks: List<SpectralPeak>): StrumCheck {
        val notes = chord.playOrder.map { it.expectedFrequencyHz }
        val loudest = peaks.maxOfOrNull { it.levelDb } ?: return StrumCheck.NotHeard

        val chordPeaks = peaks.filter { explained(it.frequencyHz, notes) && it.levelDb >= loudest - PRESENT_DB }
        if (chordPeaks.isEmpty()) return StrumCheck.NotHeard

        val extra = peaks
            .filter { it.frequencyHz in EXTRA_LOWEST_HZ..EXTRA_HIGHEST_HZ }
            .filter { it.levelDb >= loudest - EXTRA_NOTE_DB && !explained(it.frequencyHz, notes) }
            .sortedByDescending { it.levelDb }
            .map { it.frequencyHz }

        val silent = chord.playOrder
            .filter { telling(it, notes) }
            .filter { target ->
                peaks.none { abs(StringChecker.cents(it.frequencyHz, target.expectedFrequencyHz)) <= MATCH_CENTS && it.levelDb >= loudest - PRESENT_DB }
            }
            .map { it.string }

        return if (extra.isEmpty() && silent.isEmpty()) StrumCheck.Correct else StrumCheck.Wrong(extra, silent)
    }

    /** [hz] is one of [notes], or one of their harmonics. */
    private fun explained(hz: Double, notes: List<Double>): Boolean = notes.any { note ->
        (1..HARMONICS).any { k -> abs(StringChecker.cents(hz, note * k)) <= MATCH_CENTS + CENTS_PER_HARMONIC * k }
    }

    /** Only this string makes its note: it is not a harmonic of a lower note of the chord. */
    private fun telling(target: StringTarget.Play, notes: List<Double>): Boolean {
        val hz = target.expectedFrequencyHz
        if (hz < LOWEST_CHECKED_HZ) return false
        return notes.filter { it < hz * 0.97 }.none { lower ->
            (2..6).any { k -> abs(StringChecker.cents(hz, lower * k)) <= MATCH_CENTS }
        }
    }
}
