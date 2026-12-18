package app.bardo.tutoring.rhythm

import app.bardo.domain.audio.MicrophoneError
import app.bardo.tutoring.MasteryLevel

/**
 * What the lesson that scrolls sideways shows ([TimedStrumController]).
 *
 * @property chordSymbol the chord of the first bar.
 * @property beatChords the chord of each beat that asks for a strum (empty in older states: [chordSymbol] all along).
 * @property beats one result per beat that asks for a strum, in order.
 * @property lastBeat the beat the last strum went to, for the big feedback; null before the first.
 * @property trackTooLoud since 2026-12-17: a sound near the last beat was not louder than the reference
 *   track in the speaker, so it was not counted; the screen asks to play louder or lower the volume.
 * @property levelDb the microphone volume, for the bar; null with the microphone closed.
 */
data class TimedStrumState(
    val chordSymbol: String,
    val phase: Phase,
    val beatChords: List<String> = emptyList(),
    val beats: List<BeatResult>,
    val lastBeat: Int? = null,
    val levelDb: Double? = null,
    val micError: MicrophoneError? = null,
    val summary: Summary? = null,
    val trackTooLoud: Boolean = false,
) {
    enum class Phase { READY, PLAYING, FINISHED }

    /**
     * @property correct whether the pass counts as right for the BKT (StrumAttempt.isCorrect).
     * @property level the mastery band of the first chord after this attempt; null while it is being saved, or if saving failed.
     * @property perChord how each chord came out, when the track changes chords; empty with one chord all along.
     */
    data class Summary(
        val onTimeAndRight: Int,
        val beats: Int,
        val correct: Boolean,
        val level: MasteryLevel?,
        val perChord: List<ChordSummary> = emptyList(),
    ) {
        /**
         * The chord of the track that came out worst, to practise next (2026-12-18): the lowest share of
         * beats right and in time, the first one on a tie. Null with one chord, or when every chord came out
         * whole. Shown at the end of the pass; never changes the BKT.
         */
        val toPractise: ChordSummary?
            get() = perChord.takeIf { it.size > 1 }
                ?.filter { it.beats > 0 && it.onTimeAndRight < it.beats }
                ?.minByOrNull { it.onTimeAndRight.toDouble() / it.beats }
    }

    /** One chord of a track that changes chords: its own attempt for the BKT (decided on 2026-12-15). */
    data class ChordSummary(val chordSymbol: String, val onTimeAndRight: Int, val beats: Int, val correct: Boolean, val level: MasteryLevel?)
}
