package app.bardo.learner

import app.bardo.domain.audio.StringCheckResult

/**
 * One full pass through the strings of a chord, up to the summary screen (CLAUDE.md, section 5).
 * "Redo only the wrong ones" and free practice are NOT attempts and must not create one.
 *
 * @property strings one entry per string the student had to play (muted strings excluded).
 */
data class ChordAttempt(
    val chordId: String,
    val strings: List<StringAttempt>,
    val timestampMillis: Long,
) {
    /**
     * Correct only if every string sounded right the first time, with no "repeat" and no "skip".
     * This is the single observation the BKT receives.
     */
    val isCorrect: Boolean
        get() = strings.isNotEmpty() && strings.all {
            !it.repeated && !it.skipped && it.firstResult is StringCheckResult.Correct
        }
}
