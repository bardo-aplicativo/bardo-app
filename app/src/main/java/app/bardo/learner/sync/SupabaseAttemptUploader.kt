package app.bardo.learner.sync

import app.bardo.learner.PendingAttempt
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.exception.PostgrestRestException
import io.github.jan.supabase.postgrest.from
import kotlinx.serialization.json.JsonArray

/**
 * [AttemptUploader] on the Supabase tables `chord_attempts`, `string_results` and `chord_mastery`.
 * Protected zone "Integração" (CLAUDE.md, section 7).
 *
 * Every write is an upsert, so repeating an attempt after a dropped connection changes nothing:
 * - the attempt row has the id created on the phone;
 * - a string row is unique per attempt and string number (migration 20261118120000);
 * - the mastery row is one per student and chord, and is overwritten with the newer P(L).
 *
 * user_id is sent explicitly; the database rules (RLS) only accept it if it is the signed-in account.
 */
class SupabaseAttemptUploader(private val supabase: SupabaseClient) : AttemptUploader {

    override suspend fun currentUserId(): String? {
        // The saved session is loaded in the background when the app opens.
        supabase.auth.awaitInitialization()
        return supabase.auth.currentUserOrNull()?.id
    }

    override suspend fun upload(attempt: PendingAttempt, userId: String) {
        try {
            supabase.from(ATTEMPTS).upsert(JsonArray(listOf(AttemptRows.attempt(attempt, userId)))) {
                onConflict = "id"
                ignoreDuplicates = true
                defaultToNull = false
            }
            val strings = AttemptRows.strings(attempt, userId)
            if (strings.isNotEmpty()) {
                supabase.from(STRINGS).upsert(strings) {
                    onConflict = "attempt_id,string_number"
                    ignoreDuplicates = true
                    defaultToNull = false
                }
            }
            supabase.from(MASTERY).upsert(JsonArray(listOf(AttemptRows.mastery(attempt, userId)))) {
                onConflict = "user_id,chord_id"
                defaultToNull = false
            }
        } catch (e: PostgrestRestException) {
            if (isPermanent(e.code)) throw AttemptRejectedException("attempt ${attempt.id}: ${e.code} ${e.message}", e)
            throw e
        }
    }

    internal companion object {
        const val ATTEMPTS = "chord_attempts"
        const val STRINGS = "string_results"
        const val MASTERY = "chord_mastery"

        /**
         * PostgreSQL error classes 22 (bad data) and 23 (broken rule, e.g. a check constraint) never
         * get better by retrying. Anything else (network, a missing migration, an expired session) does.
         */
        fun isPermanent(code: String?): Boolean = code != null && (code.startsWith("22") || code.startsWith("23"))
    }
}
