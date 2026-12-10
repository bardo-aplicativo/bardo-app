package app.bardo.tutoring.rhythm

/**
 * The sound of the chord as it should come out, which the app plays on the beats of a round with
 * sound ([app.bardo.tutoring.lesson.PlayAlong.Round.withSound]), for the student to hear what a right
 * Mi menor sounds like (decided in 2026-12-10, CLAUDE.md, section 11). How it sounds is the
 * Interface's; when it plays is the Tutoring's.
 */
fun interface ReferenceSound {
    /** One strum down of the whole chord, now. */
    fun strum()

    companion object {
        /** No sound, for tests and for a device that cannot play one. */
        val NONE = ReferenceSound { }
    }
}
