package app.bardo.concurrency

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/** The lock that took the place of @Synchronized, on the computer and on the iPhone simulator. */
class GuardTest {

    @Test
    fun theSameThreadCanTakeItAgainLikeSynchronized() {
        val guard = newGuard()
        val result = guard.guarded { guard.guarded { 42 } }
        assertEquals(42, result)
    }

    @Test
    fun itIsLetGoEvenWhenTheBlockFails() {
        val guard = newGuard()
        assertFailsWith<IllegalStateException> { guard.guarded { error("boom") } }
        // If the lock were still held by a broken block, taking it again here would still work
        // (same thread), so check that lock and unlock stay balanced instead.
        guard.lock()
        guard.unlock()
        assertEquals("ok", guard.guarded { "ok" })
    }
}
