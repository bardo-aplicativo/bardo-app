package app.bardo.learner.sync

import app.bardo.domain.ChordCatalog
import app.bardo.learner.AttemptRecord
import app.bardo.learner.LearnerTestAttempts
import app.bardo.learner.PendingAttempt
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Test

/** The rows sent to Supabase use exactly the column names of supabase/migrations. */
class AttemptRowsTest {

    private val chord = ChordCatalog.E_MINOR
    private val pending = PendingAttempt(
        id = "bbbbbbbb-0000-0000-0000-000000000001",
        record = AttemptRecord.from(LearnerTestAttempts.thirdStringMuted(chord, 1_795_000_000_000L), chord),
        pKnownAfter = 0.8513,
    )

    @Test
    fun `attempt row`() {
        val row = AttemptRows.attempt(pending, "user-1")
        assertEquals(setOf("id", "user_id", "chord_id", "correct", "attempted_at"), row.keys)
        assertEquals(pending.id, row.getValue("id").jsonPrimitive.content)
        assertEquals("false", row.getValue("correct").jsonPrimitive.content)
        assertEquals("2026-11-18T11:06:40Z", row.getValue("attempted_at").jsonPrimitive.content)
    }

    @Test
    fun `one string row per played string, with the error type`() {
        val rows = AttemptRows.strings(pending, "user-1")
        assertEquals(6, rows.size)
        val third = rows.map { it.jsonObject }.single { it.getValue("string_number").jsonPrimitive.content == "3" }
        assertEquals(
            setOf("attempt_id", "user_id", "string_number", "first_result_correct", "error_type",
                "heard_hz", "expected_hz", "repeated", "skipped"),
            third.keys,
        )
        assertEquals("MUTED", third.getValue("error_type").jsonPrimitive.content)
        assertEquals(JsonNull, third.getValue("heard_hz"))
        assertEquals(pending.id, third.getValue("attempt_id").jsonPrimitive.content)
    }

    @Test
    fun `mastery row carries P(L) after the attempt`() {
        val row = AttemptRows.mastery(pending, "user-1")
        assertEquals(setOf("user_id", "chord_id", "p_learned", "updated_at"), row.keys)
        assertEquals(0.8513, row.getValue("p_learned").jsonPrimitive.content.toDouble(), 1e-9)
    }

    @Test
    fun `only bad data and broken rules count as a permanent refusal`() {
        assertEquals(true, SupabaseAttemptUploader.isPermanent("23514")) // check constraint
        assertEquals(true, SupabaseAttemptUploader.isPermanent("22P02")) // invalid value
        assertEquals(false, SupabaseAttemptUploader.isPermanent("42P10")) // migration not applied yet
        assertEquals(false, SupabaseAttemptUploader.isPermanent("PGRST301")) // expired session
        assertEquals(false, SupabaseAttemptUploader.isPermanent(null))
    }
}
