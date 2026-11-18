package app.bardo.learner.sync

/** The server refused the attempt's data for good: sending it again would fail the same way. */
class AttemptRejectedException(message: String, cause: Throwable? = null) : Exception(message, cause)
