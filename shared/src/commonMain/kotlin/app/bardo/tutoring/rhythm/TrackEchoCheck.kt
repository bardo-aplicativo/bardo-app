package app.bardo.tutoring.rhythm

import app.bardo.domain.audio.StrumEcho

/**
 * Measures how the reference track sounds in the microphone when it plays from the speaker (the team
 * decided on 2026-12-17 that it plays during the pass, without headphones), so the track alone is not
 * taken for the student. In the bar to get ready the track plays the first chord (or note) alone at
 * [soundCheckSeconds]; what the microphone hears around those moments is the track ([StrumEcho]).
 * The quietest of them counts, in case the student played over one. If nothing is heard (headphones,
 * the volume down), there is no echo and nothing is held back. If a sound about as loud is also heard
 * on the other beats to get ready ([countInSeconds]), where the track only ticks, the student was
 * playing along: what was heard is not only the track, and there is no echo either.
 *
 * Song time everywhere: seconds since the track started.
 */
class TrackEchoCheck(
    countInSeconds: List<Double>,
    private val soundCheckSeconds: List<Double>,
    firstBeatSeconds: Double,
) {
    private val otherBeats = countInSeconds.filter { it !in soundCheckSeconds }
    private val heard = mutableListOf<StrumEcho>()
    private val heardOnOtherBeats = mutableListOf<StrumEcho>()

    /** When the echo is decided: after the results of the last check arrived, and before the first beat. */
    private val decideAtSeconds: Double = soundCheckSeconds.maxOrNull()
        ?.let { minOf(it + DECIDE_AFTER_SECONDS, firstBeatSeconds - BEFORE_FIRST_BEAT_SECONDS) }
        ?: Double.NEGATIVE_INFINITY

    /** True once the echo is decided ([echo] may still be null: no track heard). */
    var decided: Boolean = soundCheckSeconds.isEmpty()
        private set

    /** The track heard alone, once [decided]; null when it was not heard. */
    var echo: StrumEcho? = null
        private set

    /**
     * A sound heard at [atSeconds]. Returns true when it falls in a sound check (it is the track, or the
     * student over it): then it is kept and must not be scored.
     */
    fun heard(atSeconds: Double, measure: StrumEcho): Boolean {
        if (decided) return false
        val inCheck = soundCheckSeconds.any { atSeconds - it in -WINDOW_BEFORE_SECONDS..WINDOW_AFTER_SECONDS }
        if (inCheck) heard += measure
        if (!inCheck && otherBeats.any { atSeconds - it in -WINDOW_BEFORE_SECONDS..WINDOW_AFTER_SECONDS }) heardOnOtherBeats += measure
        return inCheck
    }

    /** The song is at [nowSeconds]. Returns true the one time the echo gets decided. */
    fun decideAt(nowSeconds: Double): Boolean {
        if (decided || nowSeconds < decideAtSeconds) return false
        decided = true
        val track = StrumEcho.quietest(heard)
        val playingAlong = track != null && heardOnOtherBeats.any { it.levelDb >= track.levelDb - PLAYING_ALONG_DB }
        echo = if (playingAlong) null else track
        return true
    }

    companion object {
        /** The track reaches the microphone a little late (the speaker and microphone delays): a window around each check. */
        const val WINDOW_BEFORE_SECONDS = 0.1
        const val WINDOW_AFTER_SECONDS = 0.45

        /** A strum's result arrives about half a second after it (CLAUDE.md, section 3). */
        const val DECIDE_AFTER_SECONDS = 0.9
        const val BEFORE_FIRST_BEAT_SECONDS = 0.2

        /** A sound on a beat with only a tick, this close to the track's level, is the student playing along. */
        const val PLAYING_ALONG_DB = 6.0
    }
}
