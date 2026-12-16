package app.bardo.domain.melody

/**
 * How a note of a melody is played. A teaching note only: the microphone hears the pitch of one note
 * at a time and cannot tell a hammer-on from a picked note (CLAUDE.md, section 18).
 */
enum class Technique {
    /** Pick the string and let the note ring. */
    PICK,

    /** Without picking again, hit the string with a finger on a higher fret of the same string. */
    HAMMER_ON,

    /** Pull the finger off lightly, keeping a lower fret of the same string pressed. */
    PULL_OFF,

    /** Let the note ring until the next one. */
    SUSTAIN,
}
