package app.bardo.learner

/** Keeps everything in memory: forgotten when the app closes. Used until the Supabase store exists. */
class InMemoryLearnerStore : LearnerStore {
    private val mastery = mutableMapOf<String, Double>()
    private val history = mutableListOf<AttemptRecord>()

    /** Every attempt saved so far, oldest first. */
    val attempts: List<AttemptRecord> get() = history.toList()

    @Synchronized
    override fun pKnown(chordId: String): Double? = mastery[chordId]

    @Synchronized
    override fun save(record: AttemptRecord, pKnownAfter: Double) {
        history += record
        mastery[record.chordId] = pKnownAfter
    }
}
