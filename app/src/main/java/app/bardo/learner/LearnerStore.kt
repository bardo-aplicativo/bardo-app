package app.bardo.learner

/**
 * Where the learner model is kept: the attempt history and P(L) per chord.
 * Today only [InMemoryLearnerStore]. The Supabase version (tables `chord_attempts`,
 * `string_results` and `chord_mastery`) comes after the real login (PR #14) is merged.
 */
interface LearnerStore {
    /** Saved P(L) for [chordId], or null if the student never attempted it. */
    fun pKnown(chordId: String): Double?

    /** Saves the attempt and the P(L) it produced, together. */
    fun save(record: AttemptRecord, pKnownAfter: Double)
}
