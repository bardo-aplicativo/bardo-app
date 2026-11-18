package app.bardo.learner

/**
 * An attempt already counted by the BKT on the phone but not yet saved on the server.
 *
 * @property id the attempt's id in the `chord_attempts` table. Created on the phone, so sending the
 *   same attempt twice (after a dropped connection) never creates a second row.
 * @property pKnownAfter P(L) of the chord right after this attempt, saved in `chord_mastery`.
 */
data class PendingAttempt(
    val id: String,
    val record: AttemptRecord,
    val pKnownAfter: Double,
)
