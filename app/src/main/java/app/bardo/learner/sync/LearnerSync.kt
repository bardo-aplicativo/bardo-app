package app.bardo.learner.sync

import app.bardo.learner.PendingAttemptQueue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Sends the attempts waiting on the phone to the server, oldest first.
 *
 * - Without internet, or if the server fails, it stops and keeps the attempt: the next [sendPending]
 *   tries again from the same point, so the order is kept.
 * - The queue belongs to [ownerId]. If another account is signed in (or nobody is), nothing is sent,
 *   so one student's attempts never end up in someone else's account.
 * - An attempt the server refuses for good ([AttemptRejectedException]) is set aside so it does not
 *   block the ones after it.
 */
class LearnerSync(
    private val queue: PendingAttemptQueue,
    private val ownerId: String,
    private val uploader: AttemptUploader,
) {
    private val mutex = Mutex()

    /** @return how many attempts the server saved in this call. */
    suspend fun sendPending(): Int = mutex.withLock {
        if (queue.pending().isEmpty()) return 0
        val signedIn = try {
            uploader.currentUserId()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        }
        if (signedIn != ownerId) return 0

        var sent = 0
        for (attempt in queue.pending()) {
            try {
                uploader.upload(attempt, ownerId)
                queue.markSent(attempt.id)
                sent++
            } catch (e: CancellationException) {
                throw e
            } catch (e: AttemptRejectedException) {
                queue.markRejected(attempt.id)
            } catch (e: Exception) {
                break // no internet or server problem: try again later, from this attempt
            }
        }
        sent
    }
}
