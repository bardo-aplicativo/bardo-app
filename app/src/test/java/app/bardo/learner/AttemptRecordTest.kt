package app.bardo.learner

import app.bardo.domain.ChordCatalog
import app.bardo.domain.GuitarString
import app.bardo.domain.audio.StringCheckResult
import app.bardo.domain.audio.StringErrorType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

/** Each string of an attempt becomes a row shaped like the `string_results` table. */
class AttemptRecordTest {

    private val chord = ChordCatalog.A_MINOR // x02210: 6th string not played
    private val expected = chord.playOrder.associate { it.string to it.expectedFrequencyHz }

    private fun s(string: GuitarString, result: StringCheckResult?, repeated: Boolean = false, skipped: Boolean = false) =
        StringAttempt(string, result, repeated, skipped)

    @Test
    fun `wrong note, repeat and skip are all kept per string`() {
        val attempt = ChordAttempt(
            chordId = chord.id,
            strings = listOf(
                s(GuitarString.FIFTH, StringCheckResult.Correct(110.4, expected.getValue(GuitarString.FIFTH))),
                s(GuitarString.FOURTH, StringCheckResult.Wrong(StringErrorType.OTHER_NOTE, 150.0, expected.getValue(GuitarString.FOURTH))),
                s(GuitarString.THIRD, StringCheckResult.Wrong(StringErrorType.MUTED, null, expected.getValue(GuitarString.THIRD)), repeated = true),
                s(GuitarString.SECOND, null, skipped = true),
            ),
            timestampMillis = 42L,
        )

        val record = AttemptRecord.from(attempt, chord)
        assertFalse(record.correct)
        assertEquals(42L, record.attemptedAtMillis)
        assertEquals(listOf(5, 4, 3, 2), record.strings.map { it.stringNumber })

        val (fifth, fourth, third, second) = record.strings
        assertEquals(true, fifth.firstResultCorrect)
        assertNull(fifth.errorType)
        assertEquals(110.4, fifth.heardHz!!, 1e-9)

        assertEquals(StringErrorType.OTHER_NOTE, fourth.errorType)
        assertEquals(150.0, fourth.heardHz!!, 1e-9)

        assertEquals(StringErrorType.MUTED, third.errorType)
        assertNull(third.heardHz)
        assertEquals(true, third.repeated)

        assertNull(second.firstResultCorrect)
        assertNull(second.errorType)
        assertEquals(true, second.skipped)
        // Even a skipped string records the note it should have played (the column is NOT NULL).
        assertEquals(expected.getValue(GuitarString.SECOND), second.expectedHz, 1e-9)
    }

    @Test
    fun `error type names match the database check constraint`() {
        // supabase/migrations/20261110120000_tabelas_iniciais.sql (PR #13)
        assertEquals(
            setOf("OPEN_STRING", "OTHER_NOTE", "MUTED", "ALMOST"),
            StringErrorType.entries.map { it.name }.toSet(),
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun `a string the chord does not play is rejected`() {
        val attempt = ChordAttempt(chord.id, listOf(s(GuitarString.SIXTH, null, skipped = true)), 0L)
        AttemptRecord.from(attempt, chord)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `attempt and chord must match`() {
        AttemptRecord.from(ChordAttempt(ChordCatalog.E_MINOR.id, emptyList(), 0L), chord)
    }
}
