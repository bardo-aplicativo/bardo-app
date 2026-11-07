package app.bardo.domain.audio

import app.bardo.domain.GuitarString
import app.bardo.domain.StringTarget
import kotlin.math.abs
import kotlin.math.log2

/**
 * Compares what the microphone heard with what one string of the chord should sound like.
 * Protected zone (CLAUDE.md, section 7): do not change the tolerances without approval.
 */
object StringChecker {
    /**
     * PROVISIONAL: replace with the values validated on a real guitar before release.
     * Within this distance (in cents; 100 cents = 1 fret) the string counts as correct.
     */
    const val CORRECT_TOLERANCE_CENTS = 30.0

    /** PROVISIONAL. Beyond correct but within this distance, the note is "almost". */
    const val ALMOST_TOLERANCE_CENTS = 80.0

    fun check(target: StringTarget.Play, reading: PitchReading): StringCheckResult {
        val expected = target.expectedFrequencyHz
        val heard = reading.frequencyHz
            ?: return StringCheckResult.Wrong(StringErrorType.MUTED, null, expected)

        val distance = distanceInCents(heard, expected, target.string)
        return when {
            distance <= CORRECT_TOLERANCE_CENTS -> StringCheckResult.Correct(heard, expected)
            target.fret > 0 &&
                distanceInCents(heard, target.string.openFrequencyHz, target.string) <= CORRECT_TOLERANCE_CENTS ->
                StringCheckResult.Wrong(StringErrorType.OPEN_STRING, heard, expected)
            distance <= ALMOST_TOLERANCE_CENTS -> StringCheckResult.Wrong(StringErrorType.ALMOST, heard, expected)
            else -> StringCheckResult.Wrong(StringErrorType.OTHER_NOTE, heard, expected)
        }
    }

    /**
     * Absolute distance in cents. On the 6th string the phone microphone often hears the
     * octave above (~2x), which is not a mistake by the student (CLAUDE.md, section 4).
     */
    private fun distanceInCents(heardHz: Double, referenceHz: Double, string: GuitarString): Double {
        val direct = abs(cents(heardHz, referenceHz))
        if (string != GuitarString.SIXTH) return direct
        return minOf(direct, abs(cents(heardHz, referenceHz * 2)))
    }

    fun cents(heardHz: Double, referenceHz: Double): Double = 1200.0 * log2(heardHz / referenceHz)
}
