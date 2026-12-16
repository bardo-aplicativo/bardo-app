package app.bardo.tutoring.guided

import app.bardo.domain.melody.Melody

/**
 * A short phrase to study note by note, with a recording of how it sounds (CLAUDE.md, section 18).
 * Free study: it opens from the Home without finishing another lesson, and it never counts as an
 * attempt nor changes the mastery of any chord.
 *
 * @property audioFile the recording of the phrase, in the app's sounds (`ui/src/commonMain/sounds`).
 * @property audioStartMillis where the first note starts in the recording; positions before it are beat 0.
 */
data class GuidedPhrase(
    val id: String,
    val melody: Melody,
    val audioFile: String,
    val audioStartMillis: Long = 0,
) {
    /** The beat heard when the recording is at [positionMillis]: always from the player's position, never by counting frames. */
    fun beatAt(positionMillis: Long): Double = melody.beatAtMillis((positionMillis - audioStartMillis).coerceAtLeast(0L))

    /** Where the recording must be to start at [beat]. */
    fun positionAt(beat: Double): Long = audioStartMillis + melody.millisAt(beat)

    /** The recording of [durationMillis] ends before the last note ends (a warning, not an error). */
    fun endsEarly(durationMillis: Long): Boolean = durationMillis - audioStartMillis < melody.durationMillis - END_SLACK_MILLIS

    companion object {
        /** A recording may end this much before the last note and still count as complete. */
        const val END_SLACK_MILLIS = 60L
    }
}
