package app.bardo.learner.sync

import app.bardo.learner.ChordAttempt
import app.bardo.learner.LearnerRepository
import app.bardo.learner.bkt.MasteryBand
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * The learner model of the signed-in account: what Tutoring uses. Get it from [LearnerServices].
 *
 * Each attempt is saved on the phone first (the band is ready at once, even offline) and then sent
 * to the server in the background.
 */
class LearnerSession internal constructor(
    private val repository: LearnerRepository,
    private val sync: LearnerSync,
    private val scope: CoroutineScope,
) {
    /**
     * Saves [attempt], moves P(L) with the BKT and returns the new band. Only real attempts: never
     * "redo only the wrong ones" nor free practice (CLAUDE.md, section 5).
     */
    fun recordAttempt(attempt: ChordAttempt): MasteryBand {
        val band = repository.recordAttempt(attempt)
        sendPending()
        return band
    }

    /** Current band for [chordId]. */
    fun bandOf(chordId: String): MasteryBand = repository.bandOf(chordId)

    /**
     * Tries to send the attempts still waiting on the phone. Call it when the exercise screen opens,
     * so attempts made offline reach the server on the next visit.
     */
    fun sendPending() {
        scope.launch { sync.sendPending() }
    }
}
