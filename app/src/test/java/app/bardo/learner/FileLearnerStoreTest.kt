package app.bardo.learner

import app.bardo.domain.ChordCatalog
import app.bardo.domain.audio.StringErrorType
import app.bardo.learner.bkt.MasteryBand
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/** Progress saved on the phone survives closing the app, and attempts wait in order to be sent. */
class FileLearnerStoreTest {

    @get:Rule
    val folder = TemporaryFolder()

    private val chord = ChordCatalog.E_MINOR
    private var ids = 0

    private fun file() = File(folder.root, "learner/user-1.json")
    private fun open() = FileLearnerStore(file()) { "id-${++ids}" }

    @Test
    fun `before any attempt there is nothing saved`() {
        val store = open()
        assertNull(store.pKnown(chord.id))
        assertTrue(store.pending().isEmpty())
    }

    @Test
    fun `the doc example survives closing and opening the app`() {
        // docs/bkt-faixas-e-parametros.md: 4 correct reach Mastered (0.9743), one error drops to Learning.
        val first = LearnerRepository(open())
        repeat(4) { first.recordAttempt(LearnerTestAttempts.correct(chord, it.toLong())) }
        assertEquals(MasteryBand.MASTERED, first.bandOf(chord.id))

        // "App closed": a new store reads the same file.
        val reopened = open()
        assertEquals(0.9743, reopened.pKnown(chord.id)!!, 1e-4)
        val second = LearnerRepository(reopened)
        assertEquals(MasteryBand.MASTERED, second.bandOf(chord.id))
        assertEquals(MasteryBand.LEARNING, second.recordAttempt(LearnerTestAttempts.thirdStringMuted(chord, 4L)))
        assertEquals(0.8513, open().pKnown(chord.id)!!, 1e-4)
    }

    @Test
    fun `every attempt waits in order, with each string and how it failed`() {
        val repo = LearnerRepository(open())
        repo.recordAttempt(LearnerTestAttempts.correct(chord, 10L))
        repo.recordAttempt(LearnerTestAttempts.thirdStringMuted(chord, 20L))

        val pending = open().pending()
        assertEquals(listOf("id-1", "id-2"), pending.map { it.id })
        assertEquals(listOf(10L, 20L), pending.map { it.record.attemptedAtMillis })
        assertEquals(0.3571, pending[0].pKnownAfter, 1e-4)

        val wrong = pending[1].record
        assertEquals(false, wrong.correct)
        val third = wrong.strings.single { it.stringNumber == 3 }
        assertEquals(false, third.firstResultCorrect)
        assertEquals(StringErrorType.MUTED, third.errorType)
        assertNull(third.heardHz)
    }

    @Test
    fun `sent attempts leave the queue and rejected ones are kept aside`() {
        val store = open()
        val repo = LearnerRepository(store)
        repeat(3) { repo.recordAttempt(LearnerTestAttempts.correct(chord, it.toLong())) }

        store.markSent("id-1")
        store.markRejected("id-2")

        val reopened = open()
        assertEquals(listOf("id-3"), reopened.pending().map { it.id })
        assertEquals(listOf("id-2"), reopened.rejected().map { it.id })
        // P(L) is not affected by sending.
        assertEquals(0.9043, reopened.pKnown(chord.id)!!, 1e-4)
    }

    @Test
    fun `a damaged file does not stop the app and is kept aside`() {
        file().parentFile!!.mkdirs()
        file().writeText("{not json")

        val store = open()
        assertNull(store.pKnown(chord.id))
        assertTrue(folder.root.resolve("learner").list()!!.any { it.startsWith("user-1.json.damaged-") })
    }

    @Test
    fun `a pass in time is one attempt for the BKT, saved with no strings`() {
        // Decided in 2026-12-09 (CLAUDE.md, section 5): right with 80% of the beats right and in time.
        val repo = LearnerRepository(open())
        repo.recordAttempt(ChordAttempt(chord.id, emptyList(), 30L, strums = StrumAttempt(16, 13)))
        repo.recordAttempt(ChordAttempt(chord.id, emptyList(), 40L, strums = StrumAttempt(16, 12)))

        val pending = open().pending()
        assertEquals(listOf(true, false), pending.map { it.record.correct })
        assertTrue(pending.all { it.record.strings.isEmpty() })
        // The same numbers as string by string: one right from 0.10 gives 0.3571, then one wrong.
        assertEquals(0.3571, pending[0].pKnownAfter, 1e-4)
        assertEquals(LearnerRepository(open()).bandOf(chord.id), MasteryBand.NOT_MASTERED)
    }
}
