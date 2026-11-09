package app.bardo.learner.bkt

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Checks the BKT against the simulation in docs/bkt-faixas-e-parametros.md. */
class BktUpdaterTest {

    private val bkt = BktUpdater()

    private fun run(vararg attempts: Boolean): List<Double> {
        var p = bkt.initial
        return attempts.map { correct -> bkt.update(p, correct).also { p = it } }
    }

    @Test
    fun `approved parameters are the default`() {
        assertEquals(BktParams(0.10, 0.10, 0.25, 0.10), BktParams.DEFAULT)
        assertEquals(0.10, bkt.initial, 1e-9)
    }

    @Test
    fun `four correct attempts in a row reach Mastered, three do not`() {
        val p = run(true, true, true, true)
        assertEquals(listOf(0.3571, 0.7000, 0.9043, 0.9743), p.map { round4(it) })
        assertEquals(MasteryBand.NOT_MASTERED, MasteryBands.of(p[0]))
        assertEquals(MasteryBand.LEARNING, MasteryBands.of(p[1]))
        assertEquals(MasteryBand.LEARNING, MasteryBands.of(p[2]))
        assertEquals(MasteryBand.MASTERED, MasteryBands.of(p[3]))
    }

    @Test
    fun `one error right after reaching Mastered drops back to Learning`() {
        val p = run(true, true, true, true, false)
        assertEquals(0.8513, round4(p.last()), 1e-4)
        assertEquals(MasteryBand.LEARNING, MasteryBands.of(p.last()))
    }

    @Test
    fun `after five correct, one error keeps Mastered and two errors do not`() {
        val p = run(true, true, true, true, true, false, false)
        assertEquals(0.9934, round4(p[4]), 1e-4)
        assertEquals(0.9576, round4(p[5]), 1e-4)
        assertEquals(MasteryBand.MASTERED, MasteryBands.of(p[5]))
        assertEquals(MasteryBand.LEARNING, MasteryBands.of(p[6]))
    }

    @Test
    fun `alternating correct and wrong never gets far`() {
        val p = run(true, false, true, false, true, false)
        assertEquals(listOf(0.3571, 0.1621, 0.4694, 0.1950, 0.5192, 0.2133), p.map { round4(it) })
        assertTrue(p.all { it < 0.55 })
    }

    @Test
    fun `probability always stays between 0 and 1`() {
        for (start in listOf(0.0, 0.5, 1.0)) {
            for (correct in listOf(true, false)) {
                val next = bkt.update(start, correct)
                assertTrue("start=$start correct=$correct -> $next", next in 0.0..1.0)
            }
        }
    }

    @Test(expected = IllegalArgumentException::class)
    fun `guess of 0_5 or more is rejected`() {
        BktParams(pGuess = 0.5)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `slip of 0_5 or more is rejected`() {
        BktParams(pSlip = 0.5)
    }

    private fun round4(x: Double) = Math.round(x * 10_000) / 10_000.0
}
