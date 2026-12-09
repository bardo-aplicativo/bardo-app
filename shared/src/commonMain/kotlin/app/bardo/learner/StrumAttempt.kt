package app.bardo.learner

/**
 * One full pass through a track of the whole chord strummed in time (decided in 2026-12-09,
 * CLAUDE.md, sections 3 and 5): the pass is one attempt, not each beat.
 *
 * @property beats how many beats asked for a strum.
 * @property onTimeAndRight how many of them got the chord right and in time.
 */
data class StrumAttempt(val beats: Int, val onTimeAndRight: Int) {
    init {
        require(beats > 0) { "a pass has at least one beat" }
        require(onTimeAndRight in 0..beats) { "$onTimeAndRight of $beats" }
    }

    /** Correct when at least [MIN_PERCENT]% of the beats came out right and in time. */
    val isCorrect: Boolean get() = onTimeAndRight * 100 >= beats * MIN_PERCENT

    companion object {
        /** Decided in 2026-12-09: 80% (13 of 16 beats). */
        const val MIN_PERCENT = 80
    }
}
