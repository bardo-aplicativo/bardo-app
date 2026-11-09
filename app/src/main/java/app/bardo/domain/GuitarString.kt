package app.bardo.domain

import kotlin.math.pow

/**
 * The six strings of a guitar in standard tuning, ordered from the 6th (thickest, lowest)
 * to the 1st (thinnest, highest). This is also the order in which the student plays them.
 */
enum class GuitarString(val number: Int, val openNote: String, val openFrequencyHz: Double) {
    SIXTH(6, "E2", 82.4069),
    FIFTH(5, "A2", 110.0000),
    FOURTH(4, "D3", 146.8324),
    THIRD(3, "G3", 195.9977),
    SECOND(2, "B3", 246.9417),
    FIRST(1, "E4", 329.6276);

    /** Frequency of this string pressed at [fret] (0 = open), in equal temperament. */
    fun frequencyAt(fret: Int): Double {
        require(fret in 0..MAX_FRET) { "fret must be between 0 and $MAX_FRET, was $fret" }
        return openFrequencyHz * 2.0.pow(fret / 12.0)
    }

    companion object {
        const val MAX_FRET = 12
    }
}
