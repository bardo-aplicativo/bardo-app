package app.bardo.learner.sync

/**
 * The questionnaire answers of the signed-in account on the server (table `personalization_answers`,
 * decided on 2026-12-05). Same shape as on the phone: question id to answer id.
 * Both calls throw when the server cannot be reached.
 */
interface PersonalizationRemote {
    /** The answers saved for the signed-in account, or null if it has none (or nobody is signed in). */
    suspend fun fetch(): Map<String, String>?

    /** Saves (or replaces) the answers of the signed-in account. Returns false if nobody is signed in. */
    suspend fun save(answers: Map<String, String>): Boolean
}
