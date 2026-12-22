package app.bardo.tutoring.lesson

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class EarQuizTest {
    @Test
    fun eachRoundAsksADifferentChordAmongFourCharts() {
        val rounds = EarQuiz.rounds(random = Random(1))
        assertEquals(EarQuiz.ROUNDS, rounds.size)
        assertEquals(rounds.size, rounds.map { it.answer.id }.toSet().size)
        rounds.forEach { round ->
            assertEquals(EarQuiz.OPTIONS, round.options.size)
            assertEquals(EarQuiz.OPTIONS, round.options.map { it.id }.toSet().size)
            assertTrue(round.answer in round.options)
        }
    }

    @Test
    fun fourOfFivePasses() {
        assertTrue(EarQuiz.passed(4))
        assertFalse(EarQuiz.passed(3))
    }
}
