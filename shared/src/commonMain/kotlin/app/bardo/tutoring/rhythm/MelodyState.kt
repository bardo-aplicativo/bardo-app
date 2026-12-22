package app.bardo.tutoring.rhythm

import app.bardo.domain.audio.MicrophoneError

/**
 * What the melody that plays along shows ([MelodyController]). Not in the BKT: no band.
 *
 * @property notes one result per note, in order ([BeatResult.WRONG_CHORD] is a wrong note here).
 * @property trackTooLoud since 2026-12-17: a sound near the last beat was not louder than the reference
 *   track in the speaker, so it was not counted; the screen asks to play louder or lower the volume.
 * @property levelDb the microphone volume, for the line; null with the microphone closed.
 * @property pausedAtSeconds where the melody waits after "Pausar" (phase READY); null otherwise.
 * @property resumeAtSeconds after "Continuar", where it had stopped: until then the student gets ready again.
 */
data class MelodyState(
    val phase: TimedStrumState.Phase,
    val notes: List<BeatResult>,
    val levelDb: Double? = null,
    val micError: MicrophoneError? = null,
    val summary: Summary? = null,
    val pausedAtSeconds: Double? = null,
    val resumeAtSeconds: Double? = null,
    val trackTooLoud: Boolean = false,
) {
    /** @property correct at least [app.bardo.learner.StrumAttempt.MIN_PERCENT]% of the notes right and in time, as in the chords. */
    data class Summary(val onTimeAndRight: Int, val notes: Int, val correct: Boolean)
}
