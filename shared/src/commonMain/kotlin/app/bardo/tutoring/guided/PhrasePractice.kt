package app.bardo.tutoring.guided

import app.bardo.domain.melody.Melody
import kotlin.math.abs

/**
 * Waits for the right pitch of each note, one note at a time, with no hurry: a note counts when
 * [HITS_NEEDED] readings in a row are within [TOLERANCE_CENTS] of it (the team's `PraticaGuia`).
 * Only the pitch is checked: never the string, the fret or the technique (CLAUDE.md, section 18).
 *
 * Call [onReading] from one thread at a time, with every new reading and a monotonic time.
 */
class PhrasePractice(private val melody: Melody) {
    var index = 0
        private set
    var finished = false
        private set

    /** How far the last usable reading was from the note, in cents; null after silence. */
    var lastCents: Double? = null
        private set

    private var hits = 0
    private var lastReadingAt: Long? = null
    private var quietUntil = 0L

    /** Goes to the note [index] (or the nearest one), as if it had not been played yet. */
    fun goTo(index: Int) {
        this.index = index.coerceIn(melody.notes.indices)
        finished = false
        hits = 0
        lastReadingAt = null
        quietUntil = 0L
        lastCents = null
    }

    /**
     * One reading of the microphone: [frequencyHz], or null for silence or an unclear note, heard at
     * [atMillis] (monotonic). True when it completed the note: [index] moved to the next note, or the
     * phrase [finished].
     */
    fun onReading(frequencyHz: Double?, atMillis: Long): Boolean {
        if (finished || atMillis < quietUntil) return false
        val gap = lastReadingAt?.let { atMillis - it }
        if (gap != null && gap < MIN_GAP_MILLIS) return false
        if (gap != null && gap > MAX_GAP_MILLIS) hits = 0 // an old reading does not count with a new one
        lastReadingAt = atMillis
        val cents = frequencyHz?.let { melody.centsFrom(it, index) }
        lastCents = cents
        hits = if (cents != null && abs(cents) <= TOLERANCE_CENTS) hits + 1 else 0
        if (hits < HITS_NEEDED) return false
        if (index == melody.notes.lastIndex) finished = true else index++
        hits = 0
        lastCents = null
        quietUntil = atMillis + QUIET_AFTER_HIT_MILLIS
        return true
    }

    companion object {
        /** Readings in a row on the right pitch. */
        const val HITS_NEEDED = 3

        /** How far from the note still counts, in cents. */
        const val TOLERANCE_CENTS = 40.0

        /** Readings closer than this are skipped, so three readings take at least about 0.1 s. */
        const val MIN_GAP_MILLIS = 55L

        /** Readings further apart than this start the count again. */
        const val MAX_GAP_MILLIS = 250L

        /** After a right note, the rest of it ringing is not heard as the next note. */
        const val QUIET_AFTER_HIT_MILLIS = 160L
    }
}
