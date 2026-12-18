package app.bardo.tutoring.rhythm

import app.bardo.tutoring.gamification.PracticeEvent
import app.bardo.tutoring.gamification.XpRules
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

    companion object {
        /**
         * The speed to try next, right after a pass at [current] that earned [stars] (2026-12-18), the same
         * steps as [suggested]: from [SLOW] to [NORMAL] with 1 star, from [NORMAL] to [FAST] with 3. Null
         * when the pass does not call for a faster speed.
         */
        fun stepUp(current: MelodySpeed, stars: Int): MelodySpeed? = when {
            current == SLOW && stars >= 1 -> NORMAL
            current == NORMAL && stars >= 3 -> FAST
            else -> null
        }

        /**
         * The speed the melody screen opens on (2026-12-18, the task grows with the student): [SLOW] until
         * the melody [melodyId] has a star at any speed, then [NORMAL], and [FAST] once it has 3 stars at
         * [NORMAL]. Records in [bests] by [PracticeEvent.melodySongId]. The student can still pick
         * any speed; nothing here touches the BKT.
         */
        /**
         * The fastest speed at which the melody [melodyId] has at least one star (2026-12-18, shown on its
         * card in the list); null before the first star.
         */
        fun fastestStarred(bests: Map<String, Int>, melodyId: String): MelodySpeed? =
            entries.lastOrNull { (bests[PracticeEvent.melodySongId(melodyId, it.beatsPerMinute)] ?: 0) >= XpRules.ONE_STAR_PERCENT }

        fun suggested(bests: Map<String, Int>, melodyId: String): MelodySpeed {
            fun best(speed: MelodySpeed) = bests[PracticeEvent.melodySongId(melodyId, speed.beatsPerMinute)] ?: 0
            return when {
                best(NORMAL) >= 100 -> FAST
                entries.any { best(it) >= XpRules.ONE_STAR_PERCENT } -> NORMAL
                else -> SLOW
            }
        }
    }
}
