package app.bardo.tutoring.rhythm

import app.bardo.learner.StrumAttempt

/**
 * The stars at the end of "Tocar junto", as in rhythm games (decided in 2026-12-14). They only show
 * how the pass went: the BKT still sees one attempt, right or wrong ([StrumAttempt], CLAUDE.md, section 5).
 *
 * **Provisional:** one star from [ONE_STAR_PERCENT]; two when the attempt counts as right
 * ([StrumAttempt.MIN_PERCENT]); three from [THREE_STARS_PERCENT].
 */
object StrumStars {
    const val MAX = 3
    const val ONE_STAR_PERCENT = 50
    const val THREE_STARS_PERCENT = 90

    fun of(onTimeAndRight: Int, beats: Int): Int {
        if (beats <= 0) return 0
        val percent = onTimeAndRight * 100 / beats.toDouble()
        return when {
            percent >= THREE_STARS_PERCENT -> 3
            percent >= StrumAttempt.MIN_PERCENT -> 2
            percent >= ONE_STAR_PERCENT -> 1
            else -> 0
        }
    }

    /** How many RIGHT beats in a row end at the last beat already decided (the combo on screen). */
    fun streak(beats: List<BeatResult>): Int =
        beats.takeWhile { it != BeatResult.PENDING }.takeLastWhile { it == BeatResult.RIGHT }.size

    /** The longest run of RIGHT beats. */
    fun bestStreak(beats: List<BeatResult>): Int {
        var best = 0
        var run = 0
        beats.forEach { if (it == BeatResult.RIGHT) { run++; best = maxOf(best, run) } else run = 0 }
        return best
    }
}
