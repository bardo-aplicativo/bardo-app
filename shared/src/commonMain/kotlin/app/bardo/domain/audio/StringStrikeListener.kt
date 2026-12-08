package app.bardo.domain.audio

import app.bardo.concurrency.guarded
import app.bardo.concurrency.newGuard
import app.bardo.domain.StringTarget
import kotlin.math.log10

/**
 * Listens to the readings of one string and gives one [StringCheckResult] per pluck
 * (docs/componentes.md, sections 2 and 3). Protected zone (CLAUDE.md, section 7).
 *
 * - **Pluck:** the volume rises again by [ONSET_RISE_DB] above the quietest moment since listening
 *   started, and is above silence. A string still ringing from before does not count: only a new
 *   rise does.
 * - **Check:** the first clear note after the pluck goes to [StringChecker] (octave rule of the
 *   6th string included).
 * - **No clear note:** if [NO_CLEAR_NOTE_READINGS] readings pass after the pluck without one, the
 *   string is wrong with [StringErrorType.MUTED].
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

    private var quietestDb: Double? = null
    private var readingsSincePluck: Int? = null
    private var done = false

    override fun onReading(reading: PitchReading) {
        guard.guarded {
            if (done) return
            val sincePluck = readingsSincePluck
            if (sincePluck == null) {
                val floor = quietestDb
                if (floor == null || reading.levelDb < floor) quietestDb = reading.levelDb
                val plucked = floor != null && reading.levelDb > SILENCE_DB && reading.levelDb - floor >= ONSET_RISE_DB
                if (!plucked) return
                readingsSincePluck = 0
            } else {
                readingsSincePluck = sincePluck + 1
            }

            if (reading.frequencyHz != null) {
                finish(StringChecker.check(target, reading))
            } else if (readingsSincePluck!! >= NO_CLEAR_NOTE_READINGS) {
                finish(StringCheckResult.Wrong(StringErrorType.MUTED, null, target.expectedFrequencyHz))
            }
        }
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
         * How much the volume must rise for a new pluck: 6 dB is twice the amplitude.
         */
        const val ONSET_RISE_DB = 6.0

        /**
         * PROVISIONAL, confirm in the real guitar test. About half a second (43 readings per second)
         * to find a clear note after the pluck; after that the string counts as muted.
         */
        const val NO_CLEAR_NOTE_READINGS = 20
    }
}
