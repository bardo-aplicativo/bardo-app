package app.bardo.learner

import app.bardo.concurrency.guarded
import app.bardo.concurrency.newGuard
import app.bardo.domain.Chord
import app.bardo.domain.ChordCatalog
import app.bardo.learner.bkt.BktUpdater
import app.bardo.learner.bkt.MasteryBand
import app.bardo.learner.bkt.MasteryBands

/**
 * Entry point of the Learner layer. Each attempt becomes a record in the store and moves P(L)
 * with the approved BKT (app.bardo.learner.bkt). Callers only ever see the mastery band,
 * never the number (CLAUDE.md, section 5).
 *
 * Only real attempts go in here: "redo only the wrong ones" and free practice must not be
 * passed to [recordAttempt].
 */
class LearnerRepository(
    private val store: LearnerStore,
    private val bkt: BktUpdater = BktUpdater(),
    private val chordById: (String) -> Chord? = ChordCatalog::byId,
) {
    private val guard = newGuard()

    /** Saves [attempt], updates P(L) for its chord and returns the new band. */
    fun recordAttempt(attempt: ChordAttempt): MasteryBand {
        guard.guarded {
            val chord = requireNotNull(chordById(attempt.chordId)) { "unknown chord ${attempt.chordId}" }
            val record = AttemptRecord.from(attempt, chord)
            val after = bkt.update(pKnownOf(attempt.chordId), record.correct)
            store.save(record, after)
            return MasteryBands.of(after)
        }
    }

    /** Current band for [chordId]; a chord never attempted starts from P(L0). */
    fun bandOf(chordId: String): MasteryBand = MasteryBands.of(pKnownOf(chordId))

    private fun pKnownOf(chordId: String): Double = store.pKnown(chordId) ?: bkt.initial
}
