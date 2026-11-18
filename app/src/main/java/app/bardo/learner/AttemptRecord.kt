package app.bardo.learner

import app.bardo.domain.Chord

/**
 * One row of the `chord_attempts` table plus its rows in `string_results` (PR #13).
 * [correct] is the single observation the BKT receives (CLAUDE.md, section 5).
 */
data class AttemptRecord(
    val chordId: String,
    val correct: Boolean,
    val attemptedAtMillis: Long,
    val strings: List<StringResultRecord>,
) {
    companion object {
        /** [chord] gives the expected frequency of each string, even of a skipped one. */
        fun from(attempt: ChordAttempt, chord: Chord): AttemptRecord {
            require(attempt.chordId == chord.id) { "attempt is for ${attempt.chordId}, chord is ${chord.id}" }
            val targets = chord.playOrder.associateBy { it.string }
            return AttemptRecord(
                chordId = attempt.chordId,
                correct = attempt.isCorrect,
                attemptedAtMillis = attempt.timestampMillis,
                strings = attempt.strings.map { s ->
                    val target = requireNotNull(targets[s.string]) {
                        "string ${s.string.number} is not played in ${chord.id}"
                    }
                    StringResultRecord.from(s, target)
                },
            )
        }
    }
}
