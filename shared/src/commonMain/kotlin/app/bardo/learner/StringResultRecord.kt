package app.bardo.learner

import app.bardo.domain.StringTarget
import app.bardo.domain.audio.StringCheckResult
import app.bardo.domain.audio.StringErrorType

/**
 * One row of the `string_results` table (supabase/migrations, PR #13): what happened on one
 * string of an attempt. Tells which string failed and how, for Tutoring hints and for tuning
 * the BKT with real data later.
 *
 * @property firstResultCorrect null when the string was skipped before being played.
 * @property errorType why the first try was wrong; null when it was right or skipped.
 *   Saved as the enum name, which is exactly what the table's check constraint accepts.
 */
data class StringResultRecord(
    val stringNumber: Int,
    val firstResultCorrect: Boolean?,
    val errorType: StringErrorType?,
    val heardHz: Double?,
    val expectedHz: Double,
    val repeated: Boolean,
    val skipped: Boolean,
) {
    companion object {
        fun from(attempt: StringAttempt, target: StringTarget.Play): StringResultRecord {
            require(attempt.string == target.string) { "string attempt and chord target differ" }
            val first = attempt.firstResult
            return StringResultRecord(
                stringNumber = attempt.string.number,
                firstResultCorrect = first?.let { it is StringCheckResult.Correct },
                errorType = (first as? StringCheckResult.Wrong)?.type,
                heardHz = when (first) {
                    is StringCheckResult.Correct -> first.heardHz
                    is StringCheckResult.Wrong -> first.heardHz
                    null -> null
                },
                expectedHz = target.expectedFrequencyHz,
                repeated = attempt.repeated,
                skipped = attempt.skipped,
            )
        }
    }
}
