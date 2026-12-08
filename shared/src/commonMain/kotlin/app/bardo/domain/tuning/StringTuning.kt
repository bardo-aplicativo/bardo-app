package app.bardo.domain.tuning

import app.bardo.domain.GuitarString
import app.bardo.domain.audio.StringChecker
import kotlin.math.abs

/**
 * How far a heard note is from an open string in standard tuning (mi, lá, ré, sol, si, mi; lá in
 * 440 Hz), and what the tuner says about it.
 *
 * PROVISIONAL values, like the others of the audio (CLAUDE.md, section 4): measure them with a real
 * guitar before the tuner goes into the main app.
 */
object StringTuning {

    /**
     * Up to this many cents from the right note, the string counts as tuned ("Isso mesmo!"). It is the
     * width of the light box in the middle of the Figma scale, and much tighter than the 30 cents the
     * practice accepts (StringChecker), so a string the tuner accepts also passes the practice.
     */
    const val IN_TUNE_CENTS = 7.0

    /** The ends of the scale on the screen: further than this, the needle stops at the end. */
    const val FULL_SCALE_CENTS = 50.0

    /**
     * Cents from [heardHz] to the open [string]: negative = too low, positive = too high. On the 6th
     * string the phone microphone often hears the octave above (~2x), which is not a mistake
     * (CLAUDE.md, section 4): the closer of the two readings is used, as in the practice.
     */
    fun centsOff(heardHz: Double, string: GuitarString): Double {
        val direct = StringChecker.cents(heardHz, string.openFrequencyHz)
        if (string != GuitarString.SIXTH) return direct
        val octave = StringChecker.cents(heardHz, string.openFrequencyHz * 2)
        return if (abs(octave) < abs(direct)) octave else direct
    }

    fun statusOf(cents: Double): TuningStatus = when {
        abs(cents) <= IN_TUNE_CENTS -> TuningStatus.IN_TUNE
        cents > 0 -> TuningStatus.ABOVE
        else -> TuningStatus.BELOW
    }
}
