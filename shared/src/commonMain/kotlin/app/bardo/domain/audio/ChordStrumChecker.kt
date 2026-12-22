package app.bardo.domain.audio

import app.bardo.domain.Chord
import app.bardo.domain.StringTarget
import kotlin.math.abs
import kotlin.math.pow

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
 *
 * Reviewed on 2026-12-17, at the team's request ("o detector precisa detectar se o acorde está sendo
 * feito correto"), after a test bench of 13 chords with uneven tuning, steel strings, noise and the
 * reference track leaking from the speaker (`ChordStrumBenchTest`):
 *
 * - **The whole guitar a little out of tune:** the lessons that play along have no tuning check, and
 *   a guitar tuned to itself but a quarter of a tone low made every note "outside the chord". The
 *   chord's notes are now compared after the guitar's own offset ([tuningOffsetCents], at most
 *   [MAX_TUNING_OFFSET_CENTS]): a wrong note is still at least half a semitone away.
 * - **The reference track in the speaker** ([echo]): it plays the right chord, so it could make a
 *   muted string look as if it had sounded. With the track on, a string only counts as sounded when
 *   its note is about as loud as the track makes that note, or louder ([StrumEcho.noteDb],
 *   [ECHO_NOTE_MARGIN_DB]). A muted string is caught when the track is clearly softer than the guitar.
 */
object ChordStrumChecker {
    /** How many harmonics of each string explain a peak. */
    const val HARMONICS = 8

    /** A peak is a note (or harmonic) within this many cents, plus [CENTS_PER_HARMONIC] per harmonic. */
    const val MATCH_CENTS = 35.0
    const val CENTS_PER_HARMONIC = 2.0

    /** PROVISIONAL, confirm with real guitar recordings. A note outside the chord this close to the loudest peak is a mistake. */
    const val EXTRA_NOTE_DB = 20.0

    /** PROVISIONAL. How far (in cents) the whole guitar may be out of tune and still be checked. */
    const val MAX_TUNING_OFFSET_CENTS = 45.0

    /**
     * PROVISIONAL. With the track in the speaker, a string sounded if its note is at least the track's
     * own level for that note plus this (negative: a little under it is enough). Lenient on purpose:
     * the track's level changes a little from strum to strum, and calling a right chord wrong
     * discourages more than letting a muted string pass now and then.
     */
    const val ECHO_NOTE_MARGIN_DB = -3.0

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

    /**
     * Checks the [peaks] of one strum against [chord]. [echo]: what the reference track playing in the
     * speaker sounds like in the microphone, or null when no track is heard (headphones, no track).
     */
    fun check(chord: Chord, peaks: List<SpectralPeak>, echo: StrumEcho? = null): StrumCheck {
        val loudest = peaks.maxOfOrNull { it.levelDb } ?: return StrumCheck.NotHeard
        val shift = 2.0.pow(tuningOffsetCents(chord, peaks) / 1200)
        val notes = chord.playOrder.map { it.expectedFrequencyHz * shift }

        val chordPeaks = peaks.filter { explained(it.frequencyHz, notes) && it.levelDb >= loudest - PRESENT_DB }
        if (chordPeaks.isEmpty()) return StrumCheck.NotHeard

        val extra = peaks
            .filter { it.frequencyHz in EXTRA_LOWEST_HZ..EXTRA_HIGHEST_HZ }
            .filter { it.levelDb >= loudest - EXTRA_NOTE_DB && !explained(it.frequencyHz, notes) }
            .sortedByDescending { it.levelDb }
            .map { it.frequencyHz }

        val silent = chord.playOrder
            .filter { telling(it, chord.playOrder.map { t -> t.expectedFrequencyHz }) }
            .filter { target ->
                val note = target.expectedFrequencyHz * shift
                val track = echo?.noteDb(note)?.let { it + ECHO_NOTE_MARGIN_DB } ?: Double.NEGATIVE_INFINITY
                val present = maxOf(loudest - PRESENT_DB, track)
                peaks.none { abs(StringChecker.cents(it.frequencyHz, note)) <= MATCH_CENTS && it.levelDb >= present }
            }
            .map { it.string }

        return if (extra.isEmpty() && silent.isEmpty()) StrumCheck.Correct else StrumCheck.Wrong(extra, silent)
    }

    /**
     * How far the whole guitar is from standard tuning, in cents: the median distance of the clear
     * peaks near one of the chord's notes (within [MATCH_CENTS] + 25), limited to
     * [MAX_TUNING_OFFSET_CENTS]. 0 with fewer than two such peaks.
     */
    fun tuningOffsetCents(chord: Chord, peaks: List<SpectralPeak>): Double {
        val loudest = peaks.maxOfOrNull { it.levelDb } ?: return 0.0
        val notes = chord.playOrder.map { it.expectedFrequencyHz }.filter { it >= LOWEST_CHECKED_HZ }
        val offsets = peaks
            .filter { it.levelDb >= loudest - PRESENT_DB && it.frequencyHz <= EXTRA_HIGHEST_HZ }
            .mapNotNull { peak ->
                notes.map { StringChecker.cents(peak.frequencyHz, it) }.minByOrNull { abs(it) }
                    ?.takeIf { abs(it) <= MATCH_CENTS + 25 }
            }
            .sorted()
        if (offsets.size < 2) return 0.0
        return offsets[offsets.size / 2].coerceIn(-MAX_TUNING_OFFSET_CENTS, MAX_TUNING_OFFSET_CENTS)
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
