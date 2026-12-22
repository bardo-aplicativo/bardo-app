package app.bardo.tutoring.gamification

/** Something the student finished that earns points. */
sealed interface PracticeEvent {
    /**
     * A play-along pass played to the end ("Tocar junto": one chord, a track that changes chords or a melody).
     *
     * @property right how many beats or notes came out right and in time, of [total].
     * @property bestRun the most right ones in a row.
     * @property songId which song (and speed) it was, to keep its record; null: no record.
     */
    data class PlayAlong(
        val kind: Kind,
        val right: Int,
        val total: Int,
        val correct: Boolean,
        val bestRun: Int,
        val songId: String? = null,
    ) : PracticeEvent {
        /** Right and in time, in percent. */
        val percent: Int get() = if (total == 0) 0 else right * 100 / total
    }

    /** A pass through the strings of a chord, to the summary (lesson stage 4). */
    data class StringPass(val strings: Int, val right: Int, val correct: Boolean) : PracticeEvent

    enum class Kind { CHORD, CHORD_TRACK, MELODY }

    companion object {
        /** The record key of a chord play-along: its chords in order ("chords-Em-Am"). */
        fun chordSongId(chords: List<String>): String = "chords-" + chords.distinct().joinToString("-")

        /** The record key of a melody at one speed ("melody-twinkle-60"). */
        fun melodySongId(melodyId: String, beatsPerMinute: Int): String = "melody-$melodyId-$beatsPerMinute"
    }
}
