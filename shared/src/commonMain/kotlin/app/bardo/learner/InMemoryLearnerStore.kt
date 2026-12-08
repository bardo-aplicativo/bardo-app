package app.bardo.learner

import app.bardo.concurrency.guarded
import app.bardo.concurrency.newGuard

/** Keeps everything in memory: forgotten when the app closes. Used until the Supabase store exists. */
class InMemoryLearnerStore : LearnerStore {
    private val guard = newGuard()

    private val mastery = mutableMapOf<String, Double>()
    private val history = mutableListOf<AttemptRecord>()

    /** Every attempt saved so far, oldest first. */
    val attempts: List<AttemptRecord> get() = history.toList()

    override fun pKnown(chordId: String): Double? = guard.guarded { mastery[chordId] }

    override fun save(record: AttemptRecord, pKnownAfter: Double) {
        guard.guarded {
            history += record
            mastery[record.chordId] = pKnownAfter
        }
    }
}
