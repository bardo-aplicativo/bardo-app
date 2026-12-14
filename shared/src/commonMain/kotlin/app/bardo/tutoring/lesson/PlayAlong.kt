package app.bardo.tutoring.lesson

/**
 * "Tocar junto" of the guided lesson 3: the whole chord on a slow beat, one strum down on every beat,
 * with the chords scrolling sideways along the neck (CLAUDE.md, sections 3 and 11).
 *
 * - **Rounds** (revised in 2026-12-10): first the app plays and the student listens, then they play
 *   together, then the student plays alone and the app listens ([Round]). Only the last is evaluated.
 * - **Speed** (revised in 2026-12-14, after the team tried it, as in Simply Guitar's 60% to 120%):
 *   the student picks 75%, 100% or 125% of [BASE_BEATS_PER_MINUTE] ([Speed]).
 * - **The track** (revised in 2026-12-14): a simple groove to play along with ([track]). With the
 *   microphone open, only sounds the strum check can tell apart from a strum: see [track].
 *
 * **Provisional:** the team has not chosen a song for this part. Until then it is this plain beat:
 * one bar to get ready, then bars of four beats. Change only here.
 */
object PlayAlong {
    const val BASE_BEATS_PER_MINUTE = 40
    const val BEATS_PER_BAR = 4
    const val COUNT_IN_BARS = 1
    const val COUNT_IN_BEATS: Int = COUNT_IN_BARS * BEATS_PER_BAR

    /** How fast the chords come, as a part of [BASE_BEATS_PER_MINUTE]: 30, 40 or 50 beats per minute. */
    enum class Speed(val percent: Int) {
        SLOW(75),
        NORMAL(100),
        FAST(125),
        ;

        val beatsPerMinute: Int get() = BASE_BEATS_PER_MINUTE * percent / 100
        val beatMillis: Long get() = 60_000L / beatsPerMinute
        val beatSeconds: Double get() = beatMillis / 1000.0
    }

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

        /** "Agora é com você": the app listens; only the light part of the track plays. The only evaluated round. */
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
     * The sounds of the track. Only [CHORD] is the guitar; the rest is a simple groove: [COUNT] counts
     * the bar to get ready, [KICK] and [SNARE] mark the beats, [SHAKER] the half beats between them.
     */
    enum class TrackSound { CHORD, KICK, SNARE, SHAKER, COUNT }

    /** [sound] plays [atSeconds] after the round started. */
    data class TrackEvent(val atSeconds: Double, val sound: TrackSound)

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
    fun strumSeconds(round: Round, speed: Speed): List<Double> =
        (COUNT_IN_BEATS until round.totalBeats).map { it * speed.beatSeconds }

    /** When each beat of the bar to get ready comes, in seconds since the round started. */
    fun countInSeconds(speed: Speed): List<Double> = (0 until COUNT_IN_BEATS).map { it * speed.beatSeconds }

    /**
     * What the app plays in [round], in time order:
     * - the bar to get ready: [TrackSound.COUNT] on every beat;
     * - in the rounds with sound (microphone closed): the chord on every beat, the kick on beats 1
     *   and 3, the snare on 2 and 4, and the shaker half way between beats;
     * - in the evaluated round (microphone open): only the shaker, half way between beats. Nothing
     *   sounds on a beat, where the student strums, and a strum half a beat from every beat is never
     *   matched to one (CLAUDE.md, section 3), so the microphone hearing the track cannot move or
     *   change a result; the controller also leaves out what it hears right after its own sounds.
     */
    fun track(round: Round, speed: Speed): List<TrackEvent> {
        val beat = speed.beatSeconds
        val events = countInSeconds(speed).map { TrackEvent(it, TrackSound.COUNT) }.toMutableList()
        strumSeconds(round, speed).forEachIndexed { i, t ->
            if (round.withSound) {
                events += TrackEvent(t, TrackSound.CHORD)
                events += TrackEvent(t, if (i % 2 == 0) TrackSound.KICK else TrackSound.SNARE)
            }
            events += TrackEvent(t + beat / 2, TrackSound.SHAKER)
        }
        return events.sortedBy { it.atSeconds }
    }
}
