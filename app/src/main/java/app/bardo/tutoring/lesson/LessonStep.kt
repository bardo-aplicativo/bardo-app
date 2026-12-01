package app.bardo.tutoring.lesson

/**
 * One screen of lessons 1 and 2 (CLAUDE.md, section 11). The texts live in strings.xml and the
 * pictures in res/: the screen maps each step to them.
 */
enum class LessonStep {
    // Lesson 1: holding the guitar and its parts
    PARTS_INTRO,
    PARTS_HEAD_AND_PEGS,
    PARTS_NECK_FRETS,
    PARTS_BODY_AND_SOUNDHOLE,
    PARTS_BRIDGE_AND_STRINGS,
    POSTURE,

    // Lesson 2: strings, reading the chord diagram and tuning
    STRINGS_NUMBERS,
    READING_FRETS,
    READING_FINGERS,
    READING_OPEN_AND_MUTED,
    TUNING_WHY,
    TUNING_HOW,
}
