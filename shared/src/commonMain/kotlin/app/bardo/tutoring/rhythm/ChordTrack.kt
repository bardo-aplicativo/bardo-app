package app.bardo.tutoring.rhythm

import app.bardo.domain.Chord
import app.bardo.tutoring.lesson.PlayAlong

/**
 * A track to play along with chords, scrolling sideways (CLAUDE.md, section 3): a bar to get ready,
 * then one strum down on every beat, with the chord of its bar. Since 2026-12-15 a track can change
 * chords from bar to bar.
 *
 * @property id names the track (for the list of play-along lessons and the tests).
 * @property bars the chord of each playing bar, in order.
 * @property strumBeats which beats of each bar ask for a strum, counted from 0 (since 2026-12-18, the
 *   variations of a lesson: `[0]` one strum per bar, `[0, 2]` on beats 1 and 3); every beat by default.
 *   The beats left out are rests: nothing is asked or checked there.
 */
data class ChordTrack(
    val id: String,
    val bars: List<Chord>,
    val beatsPerMinute: Int = PlayAlong.BEATS_PER_MINUTE,
    val beatsPerBar: Int = PlayAlong.BEATS_PER_BAR,
    val countInBars: Int = PlayAlong.COUNT_IN_BARS,
    val strumBeats: List<Int> = (0 until beatsPerBar).toList(),
) {
    init {
        require(bars.isNotEmpty()) { "a track has at least one bar" }
        require(beatsPerMinute > 0 && beatsPerBar > 0 && countInBars >= 0)
        require(strumBeats.isNotEmpty() && strumBeats.all { it in 0 until beatsPerBar } && strumBeats == strumBeats.sorted().distinct()) {
            "the strummed beats are distinct beats of the bar, in order"
        }
    }

    val beatSeconds: Double get() = 60.0 / beatsPerMinute

    /** The beats to get ready: counted, not strummed. */
    val countInBeats: Int get() = countInBars * beatsPerBar

    /** The chord of each beat that asks for a strum, in order. */
    val beatChords: List<Chord> get() = bars.flatMap { chord -> strumBeats.map { chord } }

    /** When each beat that asks for a strum comes, in seconds since the track started. */
    val strumBeatSeconds: List<Double>
        get() = bars.indices.flatMap { bar -> strumBeats.map { beat -> (countInBeats + bar * beatsPerBar + beat) * beatSeconds } }

    /** When each beat to get ready comes, in seconds since the track started. */
    val countInSeconds: List<Double> get() = (0 until countInBeats).map { it * beatSeconds }

    /**
     * Since 2026-12-17: the beats to get ready on which the reference track also plays the first chord alone
     * (the 1st and the 3rd), so the app hears how loud the track is in the microphone ([TrackEchoCheck]).
     */
    val soundCheckSeconds: List<Double> get() = countInSeconds.filterIndexed { i, _ -> i % 2 == 0 && i < countInBeats - 1 }

    /** Each chord of the track once, in the order it first comes. */
    val chords: List<Chord> get() = bars.distinctBy { it.id }

    companion object {
        /** One chord all along: the "Tocar junto" of the guided chord lessons ([PlayAlong]). */
        fun single(chord: Chord) = ChordTrack(id = chord.id, bars = List(PlayAlong.PLAYING_BARS) { chord })
    }
}
