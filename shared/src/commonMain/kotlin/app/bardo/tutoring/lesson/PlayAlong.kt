package app.bardo.tutoring.lesson

/**
 * "Tocar junto" of the guided lesson 3: the whole chord on a slow beat, one strum down on every beat,
 * with the chords scrolling sideways along the neck (CLAUDE.md, sections 3 and 11).
 *
 * Revised in 2026-12-10, after the team tried it: it was too fast and the student had never heard
 * how the chord should sound. Now it is slower and comes in three [Round]s, as in rhythm games:
 * first the app plays and the student listens, then they play together, then the student plays
 * alone and the app listens. Only the last round is evaluated (the microphone would hear the app's
 * own sound in the others).
 *
 * **Provisional:** the team has not chosen a song for this part. Until then it is this plain beat:
 * one bar to get ready, then bars of four beats at [BEATS_PER_MINUTE]. Change only here.
 */
object PlayAlong {
    const val BEATS_PER_MINUTE = 40
    const val BEATS_PER_BAR = 4
    const val COUNT_IN_BARS = 1

    const val BEAT_MILLIS: Long = 60_000L / BEATS_PER_MINUTE
    const val COUNT_IN_BEATS: Int = COUNT_IN_BARS * BEATS_PER_BAR

    /**
     * @property withSound the app strums the reference Mi menor on every beat, and the microphone stays off.
     * @property evaluated the microphone checks every strum and the round is an attempt (CLAUDE.md, section 5).
     * @property playingBars the bars with a strum, after the bar to get ready.
     */
    enum class Round(val withSound: Boolean, val evaluated: Boolean, val playingBars: Int) {
        /** "Ouça": the app plays the chord on every beat; the student listens and watches. */
        LISTEN(withSound = true, evaluated = false, playingBars = 2),

        /** "Toque junto com o Bardo": the app plays and the student plays with it. Not evaluated. */
        WITH_SOUND(withSound = true, evaluated = false, playingBars = 2),

        /** "Agora é com você": the app is quiet and listens. The only evaluated round. */
        ON_YOUR_OWN(withSound = false, evaluated = true, playingBars = 4),
        ;

        val strumBeats: Int get() = playingBars * BEATS_PER_BAR
        val totalBeats: Int get() = COUNT_IN_BEATS + strumBeats

        /** 1 for the first round. */
        val number: Int get() = ordinal + 1

        /** The round after this one, or null after the last. */
        val next: Round? get() = entries.getOrNull(ordinal + 1)
    }

    /**
     * @property countIn the bar to get ready: count, do not strum yet.
     * @property beatInBar 1 to [BEATS_PER_BAR].
     * @property bar the playing bar, 1 to the round's [Round.playingBars]; 0 while counting in.
     */
    data class Beat(val index: Int, val countIn: Boolean, val beatInBar: Int, val bar: Int) {
        /** A strum down on this beat. */
        val strum: Boolean get() = !countIn
    }

    /** The beat number [index] of [round], from 0 to its [Round.totalBeats] − 1. */
    fun beat(index: Int, round: Round): Beat {
        require(index in 0 until round.totalBeats) { "beat $index out of 0 until ${round.totalBeats}" }
        val countIn = index < COUNT_IN_BEATS
        val bar = if (countIn) 0 else (index - COUNT_IN_BEATS) / BEATS_PER_BAR + 1
        return Beat(index, countIn, index % BEATS_PER_BAR + 1, bar)
    }

    /** When each beat that asks for a strum comes in [round], in seconds since the round started. */
    fun strumSeconds(round: Round): List<Double> = (COUNT_IN_BEATS until round.totalBeats).map { it * BEAT_MILLIS / 1000.0 }

    /** When each beat of the bar to get ready comes, in seconds since the round started. */
    fun countInSeconds(): List<Double> = (0 until COUNT_IN_BEATS).map { it * BEAT_MILLIS / 1000.0 }
}
