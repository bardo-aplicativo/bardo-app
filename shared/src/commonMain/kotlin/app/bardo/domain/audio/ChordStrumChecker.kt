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
 * - **A string that did not sound:** each string that makes a sound no other string of the chord
 *   makes must give a peak there: its own note, or one of its first [OWN_HARMONICS] harmonics that no
 *   other string makes (revised in 2026-12-10: a phone hears little bass, so the 5th string of the
 *   Mi menor, B2 at 123 Hz, often reaches it only through its harmonics, F♯4 at 370 Hz). In the Mi
 *   menor these strings are the 5th (B2) and the 3rd (G3). The others share every sound with another
 *   string and cannot be told apart in a strum. Sounds below [LOWEST_CHECKED_HZ] are not used: the
 *   phone hears too little there (CLAUDE.md, section 4).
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

    /** Sounds below this are not used to check a string: the phone barely hears them. */
    const val LOWEST_CHECKED_HZ = 100.0

    /** A string's own note and its harmonics up to this one can show that it sounded. */
    const val OWN_HARMONICS = 4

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
            .map { it to ownSounds(it, notes) }
            .filter { (_, own) -> own.isNotEmpty() }
            .filter { (_, own) ->
                own.none { hz -> peaks.any { abs(StringChecker.cents(it.frequencyHz, hz)) <= MATCH_CENTS && it.levelDb >= loudest - PRESENT_DB } }
            }
            .map { (target, _) -> target.string }

        return if (extra.isEmpty() && silent.isEmpty()) StrumCheck.Correct else StrumCheck.Wrong(extra, silent)
    }

    /** [hz] is one of [notes], or one of their harmonics. */
    private fun explained(hz: Double, notes: List<Double>): Boolean = notes.any { note ->
        (1..HARMONICS).any { k -> abs(StringChecker.cents(hz, note * k)) <= MATCH_CENTS + CENTS_PER_HARMONIC * k }
    }

    /**
     * The sounds only this string makes: its note and its first [OWN_HARMONICS] harmonics, without
     * those that another string of the chord also makes (its note or a harmonic, with twice the usual
     * margin, so a slightly out of tune string is not taken for another) and those the phone barely hears.
     */
    private fun ownSounds(target: StringTarget.Play, notes: List<Double>): List<Double> {
        val others = notes.filter { abs(StringChecker.cents(it, target.expectedFrequencyHz)) > MATCH_CENTS }
        return (1..OWN_HARMONICS).map { target.expectedFrequencyHz * it }
            .filter { it >= LOWEST_CHECKED_HZ && it <= SpectrumPeaks.HIGHEST_HZ }
            .filter { hz ->
                others.none { other -> (1..HARMONICS).any { k -> abs(StringChecker.cents(hz, other * k)) <= 2 * MATCH_CENTS } }
            }
    }
}
