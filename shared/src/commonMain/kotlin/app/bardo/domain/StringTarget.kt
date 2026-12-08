package app.bardo.domain

/** What the student must do on one string of a chord. */
sealed interface StringTarget {
    val string: GuitarString

    /** The string must not sound (shown as "X" in the chord diagram). */
    data class Muted(override val string: GuitarString) : StringTarget

    /**
     * The string must sound. [fret] 0 means open string ("O" in the diagram), with no finger.
     * Fingers are numbered 1 (index) to 4 (pinky).
     */
    data class Play(
        override val string: GuitarString,
        val fret: Int,
        val finger: Int?,
    ) : StringTarget {
        init {
            require(fret in 0..GuitarString.MAX_FRET) { "invalid fret $fret" }
            if (fret == 0) {
                require(finger == null) { "an open string has no finger" }
            } else {
                require(finger in 1..4) { "a fretted string needs a finger from 1 to 4" }
            }
        }

        val expectedFrequencyHz: Double get() = string.frequencyAt(fret)
    }
}
