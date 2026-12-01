package app.bardo.domain.tuning

import app.bardo.domain.GuitarString

/**
 * What the tuner shows.
 *
 * @property string the string being tuned (the teal peg).
 * @property cents how far it is from the right note, already calmed by [TunerFilter]; null while
 *   there is nothing to show.
 */
data class TunerState(
    val string: GuitarString = GuitarString.SIXTH,
    val cents: Double? = null,
) {
    val status: TuningStatus get() = cents?.let(StringTuning::statusOf) ?: TuningStatus.NO_SOUND
}
