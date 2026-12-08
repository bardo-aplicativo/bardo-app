package app.bardo.learner.sync

import app.bardo.account.BardoSupabase
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import kotlin.time.Clock
import kotlin.time.ExperimentalTime
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * [PersonalizationRemote] on the Supabase table `personalization_answers` (migration 20261205120000).
 * Protected zone "Integração" (CLAUDE.md, section 7). The database rules (RLS) show each account only
 * its own row, and accept a write only for the signed-in account.
 */
class SupabasePersonalizationRemote(private val supabase: SupabaseClient) : PersonalizationRemote {

    override suspend fun fetch(): Map<String, String>? {
        if (userId() == null) return null
        val rows = Json.parseToJsonElement(supabase.from(TABLE).select().data).jsonArray
        val answers = rows.firstOrNull()?.jsonObject?.get(ANSWERS)?.jsonObject ?: return null
        return answers.mapValues { it.value.jsonPrimitive.content }
    }

    override suspend fun save(answers: Map<String, String>): Boolean {
        val id = userId() ?: return false
        val row = JsonObject(
            mapOf(
                USER_ID to JsonPrimitive(id),
                ANSWERS to JsonObject(answers.mapValues { JsonPrimitive(it.value) }),
                UPDATED_AT to JsonPrimitive(nowIso()),
            ),
        )
        supabase.from(TABLE).upsert(JsonArray(listOf(row))) {
            onConflict = USER_ID
            defaultToNull = false
        }
        return true
    }

    @OptIn(ExperimentalTime::class)
    private fun nowIso(): String = Clock.System.now().toString()

    private suspend fun userId(): String? {
        // The saved session is loaded in the background when the app opens.
        supabase.auth.awaitInitialization()
        return supabase.auth.currentUserOrNull()?.id
    }

    companion object {
        const val TABLE = "personalization_answers"
        private const val USER_ID = "user_id"
        private const val ANSWERS = "answers"
        private const val UPDATED_AT = "updated_at"

        /** The server copy, through the app's single Supabase connection. */
        val instance: PersonalizationRemote by lazy { SupabasePersonalizationRemote(BardoSupabase.client) }
    }
}
