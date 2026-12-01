package app.bardo.domain.tuning

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TunerFilterTest {

    private val filter = TunerFilter()

    /** Feeds [cents] every 25 ms (40 readings per second) from [from] to [to], returns the last answer. */
    private fun feed(from: Long, to: Long, cents: (Long) -> Double?): Double? {
        var shown: Double? = null
        var t = from
        while (t <= to) { shown = filter.add(t, cents(t)); t += 25 }
        return shown
    }

    @Test
    fun `nothing is shown during the first second of a note`() {
        assertNull(feed(0, 975) { 20.0 })
    }

    @Test
    fun `about one second after the pluck the answer appears`() {
        assertEquals(20.0, feed(0, 1000) { 20.0 }!!, 0.001)
    }

    @Test
    fun `one odd reading does not move the answer`() {
        feed(0, 1500) { 20.0 }
        assertEquals(20.0, filter.add(1525, 1200.0)!!, 0.001)
    }

    @Test
    fun `the answer follows the string slowly while the peg is turned`() {
        feed(0, 1500) { 20.0 }
        // The student fixes the string: readings become 0. Half a second later the median still says 20.
        assertEquals(20.0, feed(1525, 1975) { 0.0 }!!, 0.001)
        // A full second later, only new readings are left.
        assertEquals(0.0, feed(2000, 2600) { 0.0 }!!, 0.001)
    }

    @Test
    fun `the last answer stays a moment when the note fades, then goes away`() {
        feed(0, 1500) { 20.0 }
        assertEquals(20.0, filter.add(2900, null)!!, 0.001)
        assertNull(filter.add(3100, null))
    }

    @Test
    fun `a new pluck after silence waits one second again`() {
        feed(0, 1500) { 20.0 }
        filter.add(3100, null)
        assertNull(feed(3200, 4100) { -30.0 })
        assertEquals(-30.0, feed(4125, 4200) { -30.0 }!!, 0.001)
    }

    @Test
    fun `reset forgets everything`() {
        feed(0, 1500) { 20.0 }
        filter.reset()
        assertNull(filter.add(1525, 20.0))
    }
}
