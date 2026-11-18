package app.bardo.learner

import app.bardo.domain.ChordCatalog
import app.bardo.domain.GuitarString
import app.bardo.domain.audio.StringCheckResult
import app.bardo.domain.audio.StringErrorType
import app.bardo.learner.bkt.MasteryBand
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The example in docs/bkt-faixas-e-parametros.md, run through the whole path:
 * attempt -> record in the store -> P(L) updated -> band.
 */
class LearnerRepositoryTest {

    private val chord = ChordCatalog.E_MINOR
    private val store = InMemoryLearnerStore()
    private val learner = LearnerRepository(store)
    private var clock = 0L

    private fun correctAttempt() = ChordAttempt(
        chordId = chord.id,
        strings = chord.playOrder.map {
            StringAttempt(it.string, StringCheckResult.Correct(it.expectedFrequencyHz, it.expectedFrequencyHz), false, false)
        },
        timestampMillis = clock++,
    )

    /** Third string muted on the first try, every other string right. */
    private fun wrongAttempt() = ChordAttempt(
        chordId = chord.id,
        strings = chord.playOrder.map {
            val result = if (it.string == GuitarString.THIRD) {
                StringCheckResult.Wrong(StringErrorType.MUTED, null, it.expectedFrequencyHz)
            } else {
                StringCheckResult.Correct(it.expectedFrequencyHz, it.expectedFrequencyHz)
            }
            StringAttempt(it.string, result, false, false)
        },
        timestampMillis = clock++,
    )

    private fun play(vararg correct: Boolean): List<MasteryBand> =
        correct.map { learner.recordAttempt(if (it) correctAttempt() else wrongAttempt()) }

    private fun storedP() = store.pKnown(chord.id)!!

    @Test
    fun `a chord never attempted is Not mastered`() {
        assertEquals(MasteryBand.NOT_MASTERED, learner.bandOf(chord.id))
    }

    @Test
    fun `four correct in a row reach Mastered and one error drops back to Learning`() {
        val bands = play(true, true, true, true)
        assertEquals(
            listOf(MasteryBand.NOT_MASTERED, MasteryBand.LEARNING, MasteryBand.LEARNING, MasteryBand.MASTERED),
            bands,
        )
        assertEquals(0.9743, storedP(), 1e-4)

        assertEquals(MasteryBand.LEARNING, learner.recordAttempt(wrongAttempt()))
        assertEquals(0.8513, storedP(), 1e-4)
        assertEquals(MasteryBand.LEARNING, learner.bandOf(chord.id))
    }

    @Test
    fun `from five correct in a row one error keeps Mastered, a second one does not`() {
        play(true, true, true, true, true)
        assertEquals(0.9934, storedP(), 1e-4)

        assertEquals(MasteryBand.MASTERED, learner.recordAttempt(wrongAttempt()))
        assertEquals(0.9576, storedP(), 1e-4)

        assertEquals(MasteryBand.LEARNING, learner.recordAttempt(wrongAttempt()))
        assertEquals(0.7756, storedP(), 1e-4)
    }

    @Test
    fun `every attempt becomes one record with the failing string and how it failed`() {
        play(true, false)
        assertEquals(2, store.attempts.size)

        val wrong = store.attempts[1]
        assertEquals(chord.id, wrong.chordId)
        assertFalse(wrong.correct)
        assertEquals(6, wrong.strings.size)
        val third = wrong.strings.single { it.stringNumber == 3 }
        assertEquals(false, third.firstResultCorrect)
        assertEquals(StringErrorType.MUTED, third.errorType)
        assertTrue(wrong.strings.filter { it.stringNumber != 3 }.all { it.firstResultCorrect == true && it.errorType == null })
    }

    @Test
    fun `chords are tracked separately`() {
        play(true, true, true, true)
        assertEquals(MasteryBand.MASTERED, learner.bandOf(chord.id))
        assertEquals(MasteryBand.NOT_MASTERED, learner.bandOf(ChordCatalog.A_MINOR.id))
    }

    @Test(expected = IllegalArgumentException::class)
    fun `an unknown chord is rejected`() {
        learner.recordAttempt(ChordAttempt("no_such_chord", emptyList(), 0L))
    }
}
