package app.bardo.time

internal actual fun currentTimeMillis(): Long = dateNow().toLong()

private fun dateNow(): Double = js("Date.now()")
