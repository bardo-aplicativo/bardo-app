package app.bardo.learner.bkt

import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The BKT gives the same numbers on Android and on iPhone: the ones in CLAUDE.md, section 5
 * (the full tests stay in app/src/test/.../BktUpdaterTest).
 */
class BktOnEveryPlatformTest {

    private fun run(vararg correct: Boolean): List<Double> {
        val bkt = BktUpdater()
        var p = bkt.initial
        return correct.map { p = bkt.update(p, it); p }
    }

    private fun assertClose(expected: Double, actual: Double) =
        assertTrue(abs(expected - actual) < 1e-4, "expected $expected, got $actual")

    @Test
    fun fourCorrectInARowReachMastered() {
        val p = run(true, true, true, true)
        listOf(0.3571, 0.7000, 0.9043, 0.9743).zip(p).forEach { (e, a) -> assertClose(e, a) }
        assertEquals(MasteryBand.LEARNING, MasteryBands.of(p[2]))
        assertEquals(MasteryBand.MASTERED, MasteryBands.of(p[3]))
    }

    @Test
    fun oneErrorRightAfterGoesBackToLearning() {
        val p = run(true, true, true, true, false)
        assertClose(0.8513, p.last())
        assertEquals(MasteryBand.LEARNING, MasteryBands.of(p.last()))
    }

    @Test
    fun afterFiveCorrectOneErrorKeepsMasteredAndTwoDoNot() {
        val p = run(true, true, true, true, true, false, false)
        assertClose(0.9934, p[4])
        assertClose(0.9576, p[5])
        assertEquals(MasteryBand.MASTERED, MasteryBands.of(p[5]))
        assertEquals(MasteryBand.LEARNING, MasteryBands.of(p[6]))
    }
}
