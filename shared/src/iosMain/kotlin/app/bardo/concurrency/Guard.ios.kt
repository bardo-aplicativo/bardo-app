package app.bardo.concurrency

import platform.Foundation.NSRecursiveLock

internal actual fun newGuard(): Guard = object : Guard {
    private val lock = NSRecursiveLock()
    override fun lock() = lock.lock()
    override fun unlock() = lock.unlock()
}
