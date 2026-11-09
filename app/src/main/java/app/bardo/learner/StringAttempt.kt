package app.bardo.learner

import app.bardo.domain.GuitarString
import app.bardo.domain.audio.StringCheckResult

/**
 * What happened on one string during a chord attempt. Kept in the history so Tutoring can
 * choose hints and the BKT parameters can be tuned later with real data.
 *
 * @property firstResult result of the first time the student played this string;
 *   null if the string was skipped before being played.
 */
data class StringAttempt(
    val string: GuitarString,
    val firstResult: StringCheckResult?,
    val repeated: Boolean,
    val skipped: Boolean,
)
