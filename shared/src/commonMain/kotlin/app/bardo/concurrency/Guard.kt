package app.bardo.concurrency

/**
 * A lock that the same thread can take again, like Java's `synchronized`, on Android and iPhone.
 * It takes the place of `@Synchronized`, which exists only on Android (CLAUDE.md, section 16):
 * each class keeps one guard and runs every method that was `@Synchronized` inside [guarded].
 */
internal interface Guard {
    fun lock()
    fun unlock()
}

/** A new [Guard]: Java's ReentrantLock on Android, NSRecursiveLock on iPhone. */
internal expect fun newGuard(): Guard

/** Runs [block] holding the guard, as a `@Synchronized` method did. */
internal inline fun <T> Guard.guarded(block: () -> T): T {
    lock()
    try {
        return block()
    } finally {
        unlock()
    }
}
