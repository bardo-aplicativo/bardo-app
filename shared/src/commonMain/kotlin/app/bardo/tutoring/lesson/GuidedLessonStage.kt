package app.bardo.tutoring.lesson

/**
 * The stages of the guided lesson 3, in order (CLAUDE.md, section 11, "Aula 3 guiada"). Short,
 * progressive steps, from what the lesson is about to what the student learned.
 *
 * The result comes right after the guided practice, and the play-along after it: the result is
 * about the evaluated attempt, and the play-along is never evaluated (CLAUDE.md, section 3).
 */
enum class GuidedLessonStage {
    /** What the lesson teaches. */
    OBJECTIVE,

    /** The Mi menor video. */
    DEMONSTRATION,

    /** The app shows, slowly, where each finger goes and which strings sound. */
    FINGER_PLACEMENT,

    /** The tuning check (once) and the chord string by string, with the microphone. The only evaluated stage. */
    GUIDED_PRACTICE,

    /** How the attempt came out, the band, and "Tentar de novo". Only after an attempt. */
    RESULT,

    /** The whole chord in time, scrolling sideways (decided in 2026-12-09). Evaluated: one pass is one attempt. */
    PLAY_ALONG,

    /** What was learned, "Repetir a aula" and "Continuar na trilha". */
    SUMMARY,
    ;

    /** 1 for the first stage. */
    val number: Int get() = ordinal + 1

    companion object {
        val COUNT: Int = entries.size

        /**
         * The stage after [stage]. "Próxima etapa" during the guided practice skips the result when
         * there is no attempt yet ([hasResult]): there is nothing to show.
         */
        fun next(stage: GuidedLessonStage, hasResult: Boolean): GuidedLessonStage? = when (stage) {
            SUMMARY -> null
            GUIDED_PRACTICE -> if (hasResult) RESULT else PLAY_ALONG
            else -> entries[stage.ordinal + 1]
        }

        /** The stage before [stage]; the result is skipped when there is no attempt ([hasResult]). */
        fun previous(stage: GuidedLessonStage, hasResult: Boolean): GuidedLessonStage? = when (stage) {
            OBJECTIVE -> null
            PLAY_ALONG -> if (hasResult) RESULT else GUIDED_PRACTICE
            else -> entries[stage.ordinal - 1]
        }
    }
}
