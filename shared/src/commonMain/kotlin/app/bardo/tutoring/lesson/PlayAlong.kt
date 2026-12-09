package app.bardo.tutoring.lesson

/**
 * "Tocar junto" of the guided lesson 3: the whole chord on a slow beat, one strum down on every beat.
 * Since 2026-12-09 it is evaluated (CLAUDE.md, section 3): the chords scroll sideways along the neck
 * and the app checks each strum and its time ([app.bardo.tutoring.rhythm.TimedStrumController]).
 *
 * **Provisional:** the team has not chosen a song for this part (the reference video could not be
 * read from here). Until then it is this plain beat: one bar to get ready, then four bars of four
 * beats at 60 beats per minute. Change only here.
 */
object PlayAlong {
    const val BEATS_PER_MINUTE = 60
    const val BEATS_PER_BAR = 4
    const val COUNT_IN_BARS = 1
    const val PLAYING_BARS = 4

    const val BEAT_MILLIS: Long = 60_000L / BEATS_PER_MINUTE
    const val TOTAL_BEATS: Int = (COUNT_IN_BARS + PLAYING_BARS) * BEATS_PER_BAR

    /**
     * @property countIn the bar to get ready: count, do not strum yet.
     * @property beatInBar 1 to [BEATS_PER_BAR].
     * @property bar the playing bar, 1 to [PLAYING_BARS]; 0 while counting in.
     */
    data class Beat(val index: Int, val countIn: Boolean, val beatInBar: Int, val bar: Int) {
        /** A strum down on this beat. */
        val strum: Boolean get() = !countIn
    }

    /** The beat number [index], from 0 to [TOTAL_BEATS] − 1. */
    fun beat(index: Int): Beat {
        require(index in 0 until TOTAL_BEATS) { "beat $index out of 0 until $TOTAL_BEATS" }
        val countInBeats = COUNT_IN_BARS * BEATS_PER_BAR
        val countIn = index < countInBeats
        val bar = if (countIn) 0 else (index - countInBeats) / BEATS_PER_BAR + 1
        return Beat(index, countIn, index % BEATS_PER_BAR + 1, bar)
    }
}
