package app.bardo.learner

/** Attempts waiting to be sent to the server, oldest first. Read by the sync (app.bardo.learner.sync). */
interface PendingAttemptQueue {
    /** Attempts not sent yet, oldest first. */
    fun pending(): List<PendingAttempt>

    /** The server saved the attempt: it leaves the queue. */
    fun markSent(id: String)

    /**
     * The server refused the attempt's data for good (not a network problem). It leaves the queue so
     * the attempts after it can still be sent, but it is kept on the phone to find out why.
     */
    fun markRejected(id: String)
}
