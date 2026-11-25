package app.bardo.tutoring.practice

import app.bardo.domain.audio.StringCheckResult
import app.bardo.domain.audio.StringErrorType

/** What the screen shows about one string after it was played (docs/componentes.md, section 1). */
enum class StringFeedback {
    /** Sounded right. */
    CORRECT,

    /** Plucked, but no clear note: a finger is touching the string. */
    MUTED,

    /** Another note: wrong fret or wrong string. */
    OTHER_NOTE,

    /** Almost the right note: tuning or finger pressure. */
    ALMOST,

    /** The open string sounded, but it should be pressed. */
    OPEN_STRING,
    ;

    companion object {
        fun from(result: StringCheckResult): StringFeedback = when (result) {
            is StringCheckResult.Correct -> CORRECT
            is StringCheckResult.Wrong -> when (result.type) {
                StringErrorType.MUTED -> MUTED
                StringErrorType.OTHER_NOTE -> OTHER_NOTE
                StringErrorType.ALMOST -> ALMOST
                StringErrorType.OPEN_STRING -> OPEN_STRING
            }
        }
    }
}
