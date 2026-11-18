package app.bardo.tutoring

import app.bardo.learner.bkt.MasteryBand

/** Where Tutoring reads a chord's band from the learner model. A fake in the tests. */
fun interface ChordMasterySource {
    /** The chord's current band, or null if nobody is signed in. */
    suspend fun bandOf(chordId: String): MasteryBand?
}
