package app.bardo.tutoring.lesson

/**
 * The three tutorials of "Partes do violão" (lesson 1, Módulo 1), in order (decided on 2026-12-04,
 * Figma "fluxo exercícios", node 837:520). Each one plays a stretch of a lesson video.
 *
 * "O corpo do violão" and "A mão e o braço" share the video "Partes do violão": the first half and
 * the second half, measured by the player while it plays. PROVISIONAL until the team tells the
 * exact minutes (CLAUDE.md, section 11): then set [startSeconds] and [endSeconds] here.
 *
 * @property startFraction where the stretch starts, as a part of the whole video (0 = start).
 * @property endFraction where it ends (1 = the end of the video).
 * @property startSeconds exact start, when known; it wins over [startFraction].
 * @property endSeconds exact end, when known; it wins over [endFraction].
 * @property hasExercise only "O corpo do violão" has an exercise for now.
 */
enum class PartsTutorial(
    val number: Int,
    val video: LessonVideo,
    val startFraction: Double,
    val endFraction: Double,
    val hasExercise: Boolean,
    val startSeconds: Int? = null,
    val endSeconds: Int? = null,
) {
    BODY(1, LessonVideo.GUITAR_PARTS, startFraction = 0.0, endFraction = 0.5, hasExercise = true),
    HEAD_AND_NECK(2, LessonVideo.GUITAR_PARTS, startFraction = 0.5, endFraction = 1.0, hasExercise = false),
    SUPPORT(3, LessonVideo.HOLDING_THE_GUITAR, startFraction = 0.0, endFraction = 1.0, hasExercise = false),
    ;

    /** The tutorial after this one, or null after the last. */
    val next: PartsTutorial? get() = entries.getOrNull(ordinal + 1)
}
