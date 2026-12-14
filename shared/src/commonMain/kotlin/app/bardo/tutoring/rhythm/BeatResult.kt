package app.bardo.tutoring.rhythm

/** How one beat of the track came out. */
enum class BeatResult {
    /** Not played yet, or its check has not arrived. */
    PENDING,

    /** The chord, right, in time: the only one that counts towards the attempt. */
    RIGHT,

    /** In time, but the chord came out wrong (a note outside it, or a string that did not sound). */
    WRONG_CHORD,

    /** Strummed, but too early. */
    EARLY,

    /** Strummed, but too late. */
    LATE,

    /** No strum near this beat. */
    MISSED,

    /**
     * The app strummed the reference chord on this beat, in a round with sound ([app.bardo.tutoring.lesson.PlayAlong.Round.withSound]).
     * Not the student's result: those rounds are not evaluated.
     */
    PLAYED_BY_BARDO,
}
