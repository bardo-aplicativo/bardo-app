package app.bardo.domain.audio

import app.bardo.domain.GuitarString

/** What came out of one strum of a whole chord ([ChordStrumChecker]). */
sealed interface StrumCheck {
    /** Every note heard belongs to the chord, and the strings that can be told apart all sounded. */
    data object Correct : StrumCheck

    /**
     * [extraNotesHz]: notes heard that are not in the chord (a finger in the wrong place, a wrong string),
     * loudest first. [silentStrings]: strings whose note was not heard (muted, or not strummed).
     * At least one of the two is not empty.
     */
    data class Wrong(val extraNotesHz: List<Double>, val silentStrings: List<GuitarString>) : StrumCheck

    /** A strum with no clear notes: all strings muted, or only noise. */
    data object NotHeard : StrumCheck
}

/**
 * One strum heard by [ChordStrumListener]: when it started, in seconds since the listener heard its
 * first sample, and what came out of it.
 */
data class Strum(val atSeconds: Double, val check: StrumCheck)
