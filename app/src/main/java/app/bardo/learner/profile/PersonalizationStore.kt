package app.bardo.learner.profile

/**
 * The answers to "Personalizando o Bardo" for one account, kept on the phone.
 *
 * The learner model only keeps them, as question id to answer id. What they mean, and what Tutoring
 * does with them, lives in app.bardo.tutoring.personalization.
 */
interface PersonalizationStore {

    /** The saved answers, or null if this account has not answered yet. */
    fun load(): Map<String, String>?

    /** Replaces the saved answers. They count as not yet on the server until [markSynced]. */
    fun save(answers: Map<String, String>)

    /** True when the saved answers are also on the server (app.bardo.learner.sync). */
    fun isSynced(): Boolean = true

    /** The saved answers reached the server. */
    fun markSynced() {}
}
