package app.bardo.tutoring

import app.bardo.domain.ChordCatalog
import app.bardo.learner.InMemoryLearnerStore
import app.bardo.learner.LearnerRepository
import app.bardo.learner.LearnerTestAttempts
import app.bardo.learner.bkt.MasteryBand
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Tutoring hands the screens the band of a chord, never the number. */
class GetChordMasteryUseCaseTest {

    @Test
    fun `each learner band becomes the level of the same name`() {
        assertEquals(MasteryLevel.NOT_MASTERED, MasteryLevel.from(MasteryBand.NOT_MASTERED))
        assertEquals(MasteryLevel.LEARNING, MasteryLevel.from(MasteryBand.LEARNING))
        assertEquals(MasteryLevel.MASTERED, MasteryLevel.from(MasteryBand.MASTERED))
        assertEquals(MasteryBand.entries.size, MasteryLevel.entries.size)
    }

    @Test
    fun `the doc example reaches the screen as bands`() = runBlocking {
        // docs/bkt-faixas-e-parametros.md: 4 correct -> Domina; 1 error right after -> Está aprendendo.
        val chord = ChordCatalog.E_MINOR
        val learner = LearnerRepository(InMemoryLearnerStore())
        val getMastery = GetChordMasteryUseCase { learner.bandOf(it) }

        assertEquals(MasteryLevel.NOT_MASTERED, getMastery(chord.id))
        repeat(4) { learner.recordAttempt(LearnerTestAttempts.correct(chord, it.toLong())) }
        assertEquals(MasteryLevel.MASTERED, getMastery(chord.id))
        learner.recordAttempt(LearnerTestAttempts.thirdStringMuted(chord, 4L))
        assertEquals(MasteryLevel.LEARNING, getMastery(chord.id))
    }

    @Test
    fun `nobody signed in gives no band`() = runBlocking {
        assertNull(GetChordMasteryUseCase { null }(ChordCatalog.E_MINOR.id))
    }
}
