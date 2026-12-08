package app.bardo.learner.sync

import app.bardo.learner.PendingAttempt
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlin.time.ExperimentalTime
import kotlin.time.Instant

/**
 * Turns one attempt into the rows of the Supabase tables (supabase/migrations, docs/banco-de-dados.md).
 * Column names must match the tables exactly.
 */
object AttemptRows {

    /** One row of `chord_attempts`. */
    fun attempt(p: PendingAttempt, userId: String): JsonObject = buildJsonObject {
        put("id", p.id)
        put("user_id", userId)
        put("chord_id", p.record.chordId)
        put("correct", p.record.correct)
        put("attempted_at", isoTime(p.record.attemptedAtMillis))
    }

    /** One row of `string_results` per string the student had to play. */
    fun strings(p: PendingAttempt, userId: String): JsonArray = JsonArray(
        p.record.strings.map { s ->
            buildJsonObject {
                put("attempt_id", p.id)
                put("user_id", userId)
                put("string_number", s.stringNumber)
                put("first_result_correct", s.firstResultCorrect)
                put("error_type", s.errorType?.name)
                put("heard_hz", s.heardHz)
                put("expected_hz", s.expectedHz)
                put("repeated", s.repeated)
                put("skipped", s.skipped)
            }
        },
    )

    /** The row of `chord_mastery` with P(L) right after this attempt. */
    fun mastery(p: PendingAttempt, userId: String): JsonObject = buildJsonObject {
        put("user_id", userId)
        put("chord_id", p.record.chordId)
        put("p_learned", p.pKnownAfter)
        put("updated_at", isoTime(p.record.attemptedAtMillis))
    }

    @OptIn(ExperimentalTime::class)
    private fun isoTime(millis: Long): String = Instant.fromEpochMilliseconds(millis).toString()
}
