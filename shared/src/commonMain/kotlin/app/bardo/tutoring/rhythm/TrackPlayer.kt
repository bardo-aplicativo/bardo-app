package app.bardo.tutoring.rhythm

import app.bardo.tutoring.lesson.PlayAlong

/**
 * Plays the sounds of the play-along track ([PlayAlong.track]): the reference Mi menor and the
 * simple groove (decided in 2026-12-10 and 2026-12-14, CLAUDE.md, section 11). How each one sounds
 * is the Interface's; when it plays is the Tutoring's ([TimedStrumController]).
 */
fun interface TrackPlayer {
    /** Plays [sound] now. */
    fun play(sound: PlayAlong.TrackSound)

    companion object {
        /** No sound, for tests and for a device that cannot play one. */
        val NONE = TrackPlayer { }
    }
}
