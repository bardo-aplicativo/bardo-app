package app.bardo.tutoring.lesson

/**
 * The YouTube videos the team chose for the November slice on 2026-12-01 (CLAUDE.md, section 11).
 *
 * They play inside the app ([app.bardo.ui.components.YouTubeVideoPlayer]) and need internet.
 * Only the video id lives here: the title the student sees is in strings.xml, and the video
 * itself stays on YouTube (it is never copied into the app).
 */
enum class LessonVideo(val lesson: Int, val youtubeId: String) {
    /** Lesson 1: the parts of the guitar. */
    GUITAR_PARTS(lesson = 1, youtubeId = "k7fqfSOpZgA"),

    /** Lesson 1: how to hold the guitar. */
    HOLDING_THE_GUITAR(lesson = 1, youtubeId = "C0JeZ3-69QY"),

    /** Lesson 2: the fingers of the left hand. */
    LEFT_HAND_FINGERS(lesson = 2, youtubeId = "SLV4uBbZi3I"),

    /** Lesson 2: strings and frets. */
    STRINGS_AND_FRETS(lesson = 2, youtubeId = "IuEEZ-wgGDo"),

    /** Lesson 3: how to form Mi menor (ChordCatalog.E_MINOR). */
    E_MINOR_CHORD(lesson = 3, youtubeId = "xvmVmaWIlj0");

    companion object {
        /** The videos of [lesson], in the order they are shown. */
        fun forLesson(lesson: Int): List<LessonVideo> = entries.filter { it.lesson == lesson }
    }
}
