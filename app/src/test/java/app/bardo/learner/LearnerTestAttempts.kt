package app.bardo.learner

import app.bardo.domain.Chord
import app.bardo.domain.GuitarString
import app.bardo.domain.audio.StringCheckResult
import app.bardo.domain.audio.StringErrorType

/** Attempts used by the learner tests. */
object LearnerTestAttempts {

    fun correct(chord: Chord, at: Long) = ChordAttempt(
        chordId = chord.id,
        strings = chord.playOrder.map {
            StringAttempt(it.string, StringCheckResult.Correct(it.expectedFrequencyHz, it.expectedFrequencyHz), false, false)
        },
        timestampMillis = at,
    )

    /** Third string muted on the first try, every other string right. */
    fun thirdStringMuted(chord: Chord, at: Long) = ChordAttempt(
        chordId = chord.id,
        strings = chord.playOrder.map {
            val result = if (it.string == GuitarString.THIRD) {
                StringCheckResult.Wrong(StringErrorType.MUTED, null, it.expectedFrequencyHz)
            } else {
                StringCheckResult.Correct(it.expectedFrequencyHz, it.expectedFrequencyHz)
            }
            StringAttempt(it.string, result, false, false)
        },
        timestampMillis = at,
    )
}
