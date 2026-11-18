package app.bardo.tutoring

import android.content.Context
import app.bardo.learner.sync.LearnerServices

/**
 * Gives a screen the mastery band of a chord, read from the learner model of the signed-in account.
 *
 * Only passes the band on. What Tutoring does in each band (hints, review, moving on) is still
 * pending (CLAUDE.md, section 5) and does not live here yet.
 */
class GetChordMasteryUseCase(private val source: ChordMasterySource) {

    /** The chord's band, or null if nobody is signed in. */
    suspend operator fun invoke(chordId: String): MasteryLevel? = source.bandOf(chordId)?.let(MasteryLevel::from)

    companion object {
        /** Reads from the signed-in account's learner model, on this phone (CLAUDE.md, section 10). */
        fun forSignedInUser(context: Context): GetChordMasteryUseCase {
            val appContext = context.applicationContext
            return GetChordMasteryUseCase { chordId -> LearnerServices.forSignedInUser(appContext)?.bandOf(chordId) }
        }
    }
}
