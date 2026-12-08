package app.bardo.time

/**
 * Milliseconds since 1970-01-01 UTC, the time of an attempt that goes to the phone and to the
 * server. Takes the place of Java's System.currentTimeMillis (CLAUDE.md, section 16).
 */
internal expect fun currentTimeMillis(): Long
