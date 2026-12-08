package app.bardo.tutoring.lesson

/**
 * The three lessons of the November slice, in order (CLAUDE.md, section 11).
 * Only lesson 3 listens to the guitar and enters the BKT.
 */
enum class LessonId(val number: Int) {
    /** Holding the guitar and its parts. */
    LESSON_1(1),

    /** Strings, reading the chord diagram and tuning. */
    LESSON_2(2),

    /** Mi menor and the practice, string by string. */
    LESSON_3(3),
}
