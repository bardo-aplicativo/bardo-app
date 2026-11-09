package app.bardo.learner.bkt

/**
 * Mastery bands used by Tutoring and the UI instead of the raw probability.
 * Display names ("Não domina", "Está aprendendo", "Domina") live in strings.xml.
 */
enum class MasteryBand {
    NOT_MASTERED,
    LEARNING,
    MASTERED,
}
