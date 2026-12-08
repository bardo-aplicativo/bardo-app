package app.bardo.time

import kotlin.test.Test
import kotlin.test.assertTrue

/** The time of an attempt comes from the real clock on every platform (after 2026-01-01). */
class WallClockTest {

    @Test
    fun itIsTheRealDate() {
        val jan2026 = 1_767_225_600_000L
        val now = currentTimeMillis()
        assertTrue(now > jan2026, "currentTimeMillis() = $now")
        assertTrue(currentTimeMillis() >= now)
    }
}
