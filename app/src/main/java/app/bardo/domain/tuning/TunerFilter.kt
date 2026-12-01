package app.bardo.domain.tuning

/**
 * Makes the tuner answer calmly, about one second after the string is plucked, instead of jumping
 * with every reading of the microphone (about 40 per second).
 *
 * - After silence, nothing is shown until a note has been heard for [responseDelayMillis].
 * - Then the tuner shows the median of the readings of the last [windowMillis]: a single odd
 *   reading (a scratch, an octave mistake) does not move the needle.
 * - When the note fades, the last answer stays for [holdMillis], then the tuner goes back to
 *   "Toque a corda".
 *
 * Not thread-safe: the caller ([Tuner]) feeds it from one place at a time.
 */
class TunerFilter(
    private val responseDelayMillis: Long = RESPONSE_DELAY_MILLIS,
    private val windowMillis: Long = WINDOW_MILLIS,
    private val holdMillis: Long = HOLD_MILLIS,
) {
    private class Sample(val timeMillis: Long, val cents: Double)

    private val heard = ArrayDeque<Sample>()
    private var soundSince: Long? = null
    private var lastHeard: Long? = null
    private var shown: Double? = null

    /**
     * Adds one reading taken at [timeMillis]: [cents] from the right note, or null when no clear note
     * was heard. Returns the cents to show, or null for "nothing to show yet".
     */
    fun add(timeMillis: Long, cents: Double?): Double? {
        val last = lastHeard
        val quietTooLong = last == null || timeMillis - last > holdMillis
        if (cents == null) {
            if (quietTooLong) reset()
            return shown
        }
        if (quietTooLong) {
            reset()
            soundSince = timeMillis
        }
        lastHeard = timeMillis
        heard.addLast(Sample(timeMillis, cents))
        while (heard.size > 1 && timeMillis - heard.first().timeMillis > windowMillis) heard.removeFirst()
        if (timeMillis - checkNotNull(soundSince) >= responseDelayMillis) shown = median()
        return shown
    }

    /** Forgets everything: another string was chosen, or the microphone was closed. */
    fun reset() {
        heard.clear()
        soundSince = null
        lastHeard = null
        shown = null
    }

    private fun median(): Double {
        val sorted = heard.map { it.cents }.sorted()
        val mid = sorted.size / 2
        return if (sorted.size % 2 == 1) sorted[mid] else (sorted[mid - 1] + sorted[mid]) / 2
    }

    companion object {
        /** About one second between the pluck and the first answer (asked by the Interface team). */
        const val RESPONSE_DELAY_MILLIS = 1000L
        const val WINDOW_MILLIS = 1000L
        const val HOLD_MILLIS = 1500L
    }
}
