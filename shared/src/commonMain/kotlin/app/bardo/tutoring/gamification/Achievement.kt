package app.bardo.tutoring.gamification

/**
 * The achievements of the game side (decided on 2026-12-16). Decoration and motivation only: none
 * of them depends on the BKT or changes it. The names shown are in strings.xml.
 */
enum class Achievement(val id: String) {
    /** The first pass played to the end, of any play-along. */
    FIRST_SONG("first_song"),

    /** A pass with every beat or note right and in time. */
    PERFECT("perfect"),

    /** A track that changes chords, right (80%). */
    CHORD_CHANGER("chord_changer"),

    /** A melody, right (80%). */
    MELODIST("melodist"),

    /** 10 right in a row in one pass. */
    STREAK_10("streak_10"),

    /** Practice on 3 days in a row. */
    DAYS_3("days_3"),

    /** Practice on 7 days in a row. */
    DAYS_7("days_7"),

    /** Level 5. */
    LEVEL_5("level_5"),
    ;

    companion object {
        fun byId(id: String): Achievement? = entries.firstOrNull { it.id == id }
    }
}
