package app.bardo.learner

import app.bardo.domain.audio.StringCheckResult

/**
 * One full pass through the strings of a chord, up to the summary screen (CLAUDE.md, section 5).
 * "Redo only the wrong ones" and free practice are NOT attempts and must not create one.
 * Since 2026-12-09 also one full pass through a track played in time ([strums]): then [strings] is empty.
 *
 * @property strings one entry per string the student had to play (muted strings excluded).
 * @property strums the pass in time, when the attempt was the whole chord strummed on the beat.
 */
data class ChordAttempt(
    val chordId: String,
    val strings: List<StringAttempt>,
    val timestampMillis: Long,
    val strums: StrumAttempt? = null,
) {
    /**
     * String by string: correct only if every string sounded right the first time, with no "repeat"
     * and no "skip". In time: [StrumAttempt.isCorrect]. This is the single observation the BKT receives.
     */
    val isCorrect: Boolean
        get() = strums?.isCorrect ?: (
            strings.isNotEmpty() && strings.all {
                !it.repeated && !it.skipped && it.firstResult is StringCheckResult.Correct
            }
            )
}
