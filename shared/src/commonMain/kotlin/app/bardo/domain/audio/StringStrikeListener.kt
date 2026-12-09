package app.bardo.domain.audio

import app.bardo.concurrency.guarded
import app.bardo.concurrency.newGuard
import app.bardo.domain.StringTarget
import kotlin.math.abs
import kotlin.math.log10

/**
 * Listens to the readings of one string and gives one [StringCheckResult] per pluck
 * (docs/componentes.md, sections 2 and 3). Protected zone (CLAUDE.md, section 7).
 *
 * Reviewed in 2026-12-09, after the team saw right strings marked wrong and plucks not heard. Both
 * came from the string played before, still ringing when the next one is plucked:
 *
 * - **What was already ringing:** the notes heard clearly in the first [LEARN_READINGS] readings
 *   (and their octaves) are the strings still sounding from before. Hearing them again after a pluck
 *   is not a mistake by the student: the listener keeps waiting.
 * - **Pluck:** the volume rises by [ONSET_RISE_DB] above the quietest of the last [FLOOR_READINGS]
 *   readings, above silence. If the expected note itself was already ringing ("Repetir esta corda"),
 *   it must rise by [STRONG_ONSET_RISE_DB], so the old string ringing on is not taken as a new pluck.
 *   A softer pluck, which a ringing string hides, also counts when the expected note appears steady.
 * - **Attack:** the [ATTACK_READINGS] readings right after the pluck still hold the sound from
 *   before in their window: they are skipped.
 * - **Steady note:** a note counts when [EXPECTED_STEADY_READINGS] readings in a row agree and it
 *   is the expected note (correct), or when [STEADY_READINGS] agree and it is another note, which
 *   goes to [StringChecker] (wrong). Saying "wrong" needs more evidence than saying "right".
 * - **No clear note:** if [NO_CLEAR_NOTE_READINGS] readings pass after the pluck with no steady
 *   note, the string is wrong with [StringErrorType.MUTED]. If the only notes heard were the strings
 *   already ringing, the pluck is forgotten and the listener waits for the next one.
 * - **Silence:** gives no result; the listener keeps waiting.
 *
 * After the first result it ignores everything else: create a new listener for the next string.
 * [onResult] is called on the thread that delivers the readings.
 */
class StringStrikeListener(
    private val target: StringTarget.Play,
    private val onResult: (StringCheckResult) -> Unit,
) : PitchDetector.Listener {
    private val guard = newGuard()

    private val recentLevels = ArrayDeque<Double>()
    private val ringing = mutableListOf<Double>()
    private val steady = ArrayList<Double>()
    private var heardSinceStart = 0
    private var readingsSincePluck: Int? = null
    private var heardOnlyRinging = true
    private var heardRingingAfterPluck = false
    private var done = false

    override fun onReading(reading: PitchReading) {
        guard.guarded {
            if (done) return
            heardSinceStart++
            val sincePluck = readingsSincePluck
            if (sincePluck == null) {
                beforePluck(reading)
            } else {
                readingsSincePluck = sincePluck + 1
                if (sincePluck + 1 >= ATTACK_READINGS) afterPluck(reading, sincePluck + 1)
            }
        }
    }

    private fun beforePluck(reading: PitchReading) {
        val floor = recentLevels.minOrNull()
        recentLevels.addLast(reading.levelDb)
        if (recentLevels.size > FLOOR_READINGS) recentLevels.removeFirst()

        val expectedRinging = isRinging(target.expectedFrequencyHz)
        val rise = if (expectedRinging) STRONG_ONSET_RISE_DB else ONSET_RISE_DB
        if (floor != null && reading.levelDb > SILENCE_DB && reading.levelDb - floor >= rise) {
            readingsSincePluck = 0
            steady.clear()
            heardOnlyRinging = true
            heardRingingAfterPluck = false
            return
        }

        val heard = reading.frequencyHz
        if (heard == null) {
            steady.clear()
            return
        }
        addSteady(heard)
        if (heardSinceStart <= LEARN_READINGS) {
            // Still learning what was already sounding when this string's turn began.
            if (steady.size >= 2 && !isRinging(heard)) ringing += median(steady)
            return
        }
        // A softer pluck that a ringing string hides: the expected note, steady, counts by itself.
        if (!expectedRinging && steady.size >= EXPECTED_STEADY_READINGS) {
            val note = median(steady)
            val check = StringChecker.check(target, PitchReading(note, reading.levelDb))
            if (check is StringCheckResult.Correct) finish(check)
        }
    }

    private fun afterPluck(reading: PitchReading, sincePluck: Int) {
        val heard = reading.frequencyHz
        if (heard != null) {
            addSteady(heard)
            val note = median(steady)
            val check = StringChecker.check(target, PitchReading(note, reading.levelDb))
            when {
                check is StringCheckResult.Correct && steady.size >= EXPECTED_STEADY_READINGS -> {
                    finish(check)
                    return
                }
                check !is StringCheckResult.Correct && steady.size >= STEADY_READINGS -> {
                    if (!isRinging(note)) {
                        finish(check)
                        return
                    }
                }
            }
            if (isRinging(heard)) heardRingingAfterPluck = true else heardOnlyRinging = false
        } else {
            steady.clear()
        }

        if (sincePluck >= NO_CLEAR_NOTE_READINGS) {
            if (heardOnlyRinging && heardRingingAfterPluck) {
                // Only the old strings were heard: not a pluck of this string. Wait for the next one.
                readingsSincePluck = null
                steady.clear()
                recentLevels.clear()
                recentLevels.addLast(reading.levelDb)
            } else {
                finish(StringCheckResult.Wrong(StringErrorType.MUTED, null, target.expectedFrequencyHz))
            }
        }
    }

    private fun addSteady(heard: Double) {
        val last = steady.lastOrNull()
        if (last != null && abs(StringChecker.cents(heard, last)) > AGREE_CENTS) steady.clear()
        steady += heard
        if (steady.size > STEADY_READINGS) steady.removeAt(0)
    }

    /** The note [hz], or an octave of it (what YIN often reports), is a string from before still sounding. */
    private fun isRinging(hz: Double): Boolean = ringing.any { old ->
        listOf(old, old * 2, old / 2, old * 3).any { abs(StringChecker.cents(hz, it)) <= AGREE_CENTS }
    }

    private fun finish(result: StringCheckResult) {
        done = true
        onResult(result)
    }

    companion object {
        /** Same silence limit the detector already uses (CLAUDE.md, section 4), in decibels. */
        val SILENCE_DB: Double = 20.0 * log10(PitchDefaults.SILENCE_RMS.toDouble())

        /**
         * PROVISIONAL, confirm in the real guitar test (docs/teste-tarsos.md).
         * How much the volume must rise for a new pluck. Was 6 dB until 2026-12-09: too much when the
         * string before is still ringing. A false pluck costs little now, because the old string's
         * note is recognized and ignored.
         */
        const val ONSET_RISE_DB = 3.0

        /** PROVISIONAL. The rise needed when the expected note itself is still ringing (twice the amplitude). */
        const val STRONG_ONSET_RISE_DB = 6.0

        /** The quietest of this many recent readings (≈ 0.2 s) is the level a pluck rises from. */
        const val FLOOR_READINGS = 8

        /** About 0.14 s at the start in which the notes heard are the strings already ringing. */
        const val LEARN_READINGS = 6

        /** Readings right after the pluck whose window (2 hops) still holds the sound from before. */
        const val ATTACK_READINGS = 2

        /** Readings in a row that must agree on the expected note (≈ 46 ms). */
        const val EXPECTED_STEADY_READINGS = 2

        /** Readings in a row that must agree on another note before calling the string wrong (≈ 70 ms). */
        const val STEADY_READINGS = 3

        /** Two readings are the same note within this many cents. */
        const val AGREE_CENTS = 40.0

        /**
         * PROVISIONAL, confirm in the real guitar test. About half a second (43 readings per second)
         * to find a clear note after the pluck; after that the string counts as muted.
         */
        const val NO_CLEAR_NOTE_READINGS = 20
    }

    private fun median(values: List<Double>): Double = values.sorted()[values.size / 2]
}
