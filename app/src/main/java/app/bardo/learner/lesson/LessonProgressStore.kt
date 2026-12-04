package app.bardo.learner.lesson

/**
 * Which lessons an account has completed, kept on the phone (CLAUDE.md, section 11).
 * Separate from the BKT: completing lesson 1 or 2 never changes the mastery of any chord.
 */
interface LessonProgressStore {
    /** Numbers of the completed lessons (1, 2...). */
    fun completed(): Set<Int>

    /** Marks lesson [number] as completed. Completing it again changes nothing. */
    fun markCompleted(number: Int)
}
