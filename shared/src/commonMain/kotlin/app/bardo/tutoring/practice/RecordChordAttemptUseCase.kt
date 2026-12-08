package app.bardo.tutoring.practice

import app.bardo.learner.ChordAttempt
import app.bardo.learner.sync.LearnerServices
import app.bardo.tutoring.MasteryLevel
import app.bardo.concurrency.ioDispatcher
import kotlinx.coroutines.withContext

/**
 * Hands a finished attempt to the learner model of the signed-in account: it is saved on the phone,
 * moves the BKT and is sent to the database later (CLAUDE.md, sections 5 and 10).
 * Returns the chord's new band, or null if nobody is signed in.
 */
object RecordChordAttemptUseCase {
    fun forSignedInUser(): suspend (ChordAttempt) -> MasteryLevel? {
        return { attempt ->
            withContext(ioDispatcher) { // writes the file on the phone
                LearnerServices.forSignedInUser()?.recordAttempt(attempt)?.let(MasteryLevel::from)
            }
        }
    }
}
