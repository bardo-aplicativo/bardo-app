package app.bardo.learner.bkt

import org.junit.Assert.assertEquals
import org.junit.Test

class MasteryBandsTest {

    @Test
    fun `band limits match CLAUDE md`() {
        assertEquals(MasteryBand.NOT_MASTERED, MasteryBands.of(0.0))
        assertEquals(MasteryBand.NOT_MASTERED, MasteryBands.of(0.3999))
        assertEquals(MasteryBand.LEARNING, MasteryBands.of(0.40))
        assertEquals(MasteryBand.LEARNING, MasteryBands.of(0.9499))
        assertEquals(MasteryBand.MASTERED, MasteryBands.of(0.95))
        assertEquals(MasteryBand.MASTERED, MasteryBands.of(1.0))
    }

    @Test(expected = IllegalArgumentException::class)
    fun `probability above 1 is rejected`() {
        MasteryBands.of(1.01)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `negative probability is rejected`() {
        MasteryBands.of(-0.01)
    }
}
