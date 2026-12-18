package app.bardo.tutoring.lesson

import app.bardo.domain.ChordCatalog.A_MINOR
import app.bardo.domain.ChordCatalog.C_MAJOR
import app.bardo.domain.ChordCatalog.D_MINOR
import app.bardo.domain.ChordCatalog.E_MINOR
import app.bardo.domain.ChordCatalog.G_MAJOR
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class EarQuizMostConfusedTest {
    @Test
    fun noWrongAnswerNamesNothing() {
        assertNull(EarQuiz.mostConfused(emptyList()))
    }

    @Test
    fun thePairConfusedMostOftenWinsInEitherOrder() {
        val mixes = listOf(
            EarQuiz.Mix(played = C_MAJOR, picked = G_MAJOR),
            EarQuiz.Mix(played = A_MINOR, picked = D_MINOR),
            EarQuiz.Mix(played = D_MINOR, picked = A_MINOR),
        )
        assertEquals(EarQuiz.Mix(A_MINOR, D_MINOR), EarQuiz.mostConfused(mixes))
    }

    @Test
    fun onATieTheFirstMixOfTheQuizWins() {
        val mixes = listOf(EarQuiz.Mix(E_MINOR, A_MINOR), EarQuiz.Mix(C_MAJOR, G_MAJOR))
        assertEquals(EarQuiz.Mix(E_MINOR, A_MINOR), EarQuiz.mostConfused(mixes))
    }
}
