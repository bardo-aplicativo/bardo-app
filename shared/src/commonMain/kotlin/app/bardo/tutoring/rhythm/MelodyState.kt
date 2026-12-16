package app.bardo.tutoring.rhythm

import app.bardo.domain.audio.MicrophoneError

/**
 * What the melody that plays along shows ([MelodyController]). Not in the BKT: no band.
 *
 * @property notes one result per note, in order ([BeatResult.WRONG_CHORD] is a wrong note here).
 * @property levelDb the microphone volume, for the line; null with the microphone closed.
 */
data class MelodyState(
    val phase: TimedStrumState.Phase,
    val notes: List<BeatResult>,
    val levelDb: Double? = null,
    val micError: MicrophoneError? = null,
    val summary: Summary? = null,
) {
    /** @property correct at least [app.bardo.learner.StrumAttempt.MIN_PERCENT]% of the notes right and in time, as in the chords. */
    data class Summary(val onTimeAndRight: Int, val notes: Int, val correct: Boolean)
}
