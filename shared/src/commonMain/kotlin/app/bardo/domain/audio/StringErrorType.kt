package app.bardo.domain.audio

/** Why a string was wrong. The UI turns each type into the text the student reads. */
enum class StringErrorType {
    /** The open string sounded, but a finger should have pressed it. */
    OPEN_STRING,

    /** A different note sounded: wrong fret or wrong string. */
    OTHER_NOTE,

    /** No clear note: a finger is touching the string and muting it. */
    MUTED,

    /** Almost the right note: check the tuning or the finger pressure. */
    ALMOST,
}
