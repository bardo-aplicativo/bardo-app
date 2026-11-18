package app.bardo.learner

/**
 * Where the learner model is kept: the attempt history and P(L) per chord.
 * In the app: [FileLearnerStore], on the phone, sent to Supabase by app.bardo.learner.sync.
 * In tests: [InMemoryLearnerStore].
 */
interface LearnerStore {
    /** Saved P(L) for [chordId], or null if the student never attempted it. */
    fun pKnown(chordId: String): Double?

    /** Saves the attempt and the P(L) it produced, together. */
    fun save(record: AttemptRecord, pKnownAfter: Double)
}
