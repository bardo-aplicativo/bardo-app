package app.bardo.learner.lesson

/**
 * What an account has done in the tutorials of a lesson ("O corpo do violão" watched, its exercise
 * answered...), kept on the phone. Each mark is a short name chosen by the Tutoring layer.
 * Separate from the BKT: no mark ever changes the mastery of a chord (CLAUDE.md, section 11).
 */
interface TutorialProgressStore {
    fun marks(): Set<String>

    /** Adds [mark]. Adding it again changes nothing. */
    fun add(mark: String)
}
