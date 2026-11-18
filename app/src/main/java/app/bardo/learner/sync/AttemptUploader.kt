package app.bardo.learner.sync

import app.bardo.learner.PendingAttempt

/** Sends attempts to the server. [SupabaseAttemptUploader] in the app, a fake in the tests. */
interface AttemptUploader {
    /** Id of the account signed in right now, or null if nobody is signed in. */
    suspend fun currentUserId(): String?

    /**
     * Saves the attempt, its strings and the new P(L) of the chord. Sending the same attempt again
     * must not create duplicates.
     *
     * @throws AttemptRejectedException if the server refuses the data for good.
     * @throws Exception any other error (no internet, server down): the attempt is tried again later.
     */
    suspend fun upload(attempt: PendingAttempt, userId: String)
}
