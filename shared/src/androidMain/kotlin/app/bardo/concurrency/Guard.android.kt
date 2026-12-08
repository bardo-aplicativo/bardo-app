package app.bardo.concurrency

import java.util.concurrent.locks.ReentrantLock

internal actual fun newGuard(): Guard = object : Guard {
    private val lock = ReentrantLock()
    override fun lock() = lock.lock()
    override fun unlock() = lock.unlock()
}
