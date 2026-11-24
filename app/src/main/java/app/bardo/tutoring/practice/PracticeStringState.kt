package app.bardo.tutoring.practice

/**
 * One string of the chord as the practice screen shows it.
 *
 * @property finger null on an open string (no finger: "solta" in the diagram).
 * @property noteName the expected note in Portuguese ("Mi", "Si", "Sol").
 * @property feedback the latest result on this string; null while not played yet.
 */
data class PracticeStringState(
    val stringNumber: Int,
    val fret: Int,
    val finger: Int?,
    val noteName: String,
    val feedback: StringFeedback? = null,
    val repeated: Boolean = false,
    val skipped: Boolean = false,
) {
    val isOpen: Boolean get() = fret == 0
}
