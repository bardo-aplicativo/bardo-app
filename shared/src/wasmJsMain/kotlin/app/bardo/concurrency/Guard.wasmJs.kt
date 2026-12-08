package app.bardo.concurrency

/**
 * In the browser, Kotlin runs on a single thread: nothing can run at the same time, so the guard
 * has nothing to lock. It only counts, so that a missing unlock would show in the tests.
 */
internal actual fun newGuard(): Guard = object : Guard {
    private var depth = 0
    override fun lock() {
        depth++
    }

    override fun unlock() {
        check(depth > 0) { "unlock without lock" }
        depth--
    }
}
