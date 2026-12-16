package app.bardo.tutoring.rhythm

import app.bardo.tutoring.lesson.PlayAlong

/**
 * How fast a melody comes (2026-12-16, ISO 9241-110: the student adapts the task to their pace).
 * Only for melodies, which are outside the BKT: the chord play-along keeps the one tempo the BKT
 * attempt was decided with (CLAUDE.md, section 5). **Provisional** tempos.
 */
enum class MelodySpeed(val beatsPerMinute: Int) {
    SLOW(45),
    NORMAL(PlayAlong.BEATS_PER_MINUTE),
    FAST(80);

    /** [track] at this speed; the notes and their beats stay the same. */
    fun apply(track: MelodyTrack): MelodyTrack = track.copy(beatsPerMinute = beatsPerMinute)
}
