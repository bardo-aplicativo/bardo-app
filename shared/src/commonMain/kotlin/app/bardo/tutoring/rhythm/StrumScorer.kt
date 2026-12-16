package app.bardo.tutoring.rhythm

import app.bardo.domain.audio.StrumCheck
import kotlin.math.abs

/**
 * Matches the strums (or, since 2026-12-15, the notes of a melody) the student played with the beats that asked for one (decided in 2026-12-09,
 * CLAUDE.md, section 3). Times are in seconds since the track started.
 *
 * - A strum goes to the nearest beat that asked for one, if it is less than half a beat away.
 * - Within [tolerance] it is in time: [BeatResult.RIGHT] or [BeatResult.WRONG_CHORD]; further, it is
 *   [BeatResult.EARLY] or [BeatResult.LATE].
 * - The first strum of a beat decides it; more strums near the same beat are ignored.
 * - A beat with no strum is [BeatResult.MISSED] once [missedAfter] seconds have passed it.
 */
class StrumScorer(
    private val beatTimes: List<Double>,
    private val beatSeconds: Double,
    private val tolerance: Double = StrumTiming.TOLERANCE_SECONDS,
    private val missedAfter: Double = StrumTiming.TOLERANCE_SECONDS + StrumTiming.RESULT_DELAY_SECONDS,
) {
    private val results = MutableList(beatTimes.size) { BeatResult.PENDING }
    private val offsets = MutableList<Double?>(beatTimes.size) { null }

    val beats: List<BeatResult> get() = results.toList()

    /** How far from its beat each strum was (seconds; negative = early), or null without a strum. */
    val offsetsSeconds: List<Double?> get() = offsets.toList()

    val onTimeAndRight: Int get() = results.count { it == BeatResult.RIGHT }

    /** Every beat is decided. */
    val done: Boolean get() = results.none { it == BeatResult.PENDING }

    /** A strum at [atSeconds] that came out as [check]. Returns the beat it went to, or null. */
    fun strum(atSeconds: Double, check: StrumCheck): Int? = play(atSeconds, right = check == StrumCheck.Correct)

    /**
     * Something played at [atSeconds]: a strum, or a note of a melody (since 2026-12-15), [right] when
     * it was what the beat asked for. Returns the beat it went to, or null.
     */
    fun play(atSeconds: Double, right: Boolean): Int? {
        val nearest = beatTimes.indices.minByOrNull { abs(beatTimes[it] - atSeconds) } ?: return null
        val offset = atSeconds - beatTimes[nearest]
        if (abs(offset) >= beatSeconds / 2) return null
        if (results[nearest] != BeatResult.PENDING) return null
        offsets[nearest] = offset
        results[nearest] = when {
            offset < -tolerance -> BeatResult.EARLY
            offset > tolerance -> BeatResult.LATE
            right -> BeatResult.RIGHT
            else -> BeatResult.WRONG_CHORD
        }
        return nearest
    }

    /** The track is at [nowSeconds]: beats long past with no strum are missed. */
    fun passTime(nowSeconds: Double) {
        beatTimes.forEachIndexed { i, t ->
            if (results[i] == BeatResult.PENDING && nowSeconds > t + missedAfter) results[i] = BeatResult.MISSED
        }
    }
}
