package app.bardo.tutoring.lesson

/**
 * The content of the lessons, in order (CLAUDE.md, section 11: "Onde o conteúdo das aulas vive: no
 * código"). Lesson 3 has no steps here: it is the tuning check and the Mi menor practice
 * (app.bardo.tutoring.practice), pointing to ChordCatalog.E_MINOR.
 *
 * Every lesson always opens: lesson 3 does not wait for lessons 1 and 2 (decided on 2026-12-01).
 */
object LessonCatalog {

    fun steps(lesson: LessonId): List<LessonStep> = when (lesson) {
        LessonId.LESSON_1 -> listOf(
            LessonStep.PARTS_INTRO,
            LessonStep.PARTS_HEAD_AND_PEGS,
            LessonStep.PARTS_NECK_FRETS,
            LessonStep.PARTS_BODY_AND_SOUNDHOLE,
            LessonStep.PARTS_BRIDGE_AND_STRINGS,
            LessonStep.POSTURE,
        )
        LessonId.LESSON_2 -> listOf(
            LessonStep.STRINGS_NUMBERS,
            LessonStep.READING_FRETS,
            LessonStep.READING_FINGERS,
            LessonStep.READING_OPEN_AND_MUTED,
            LessonStep.TUNING_WHY,
            LessonStep.TUNING_HOW,
        )
        LessonId.LESSON_3 -> emptyList()
    }

}
