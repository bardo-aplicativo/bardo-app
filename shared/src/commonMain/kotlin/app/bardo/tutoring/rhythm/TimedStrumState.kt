package app.bardo.tutoring.rhythm

import app.bardo.domain.audio.MicrophoneError
import app.bardo.tutoring.MasteryLevel
import app.bardo.tutoring.lesson.PlayAlong

/**
 * What the lesson that scrolls sideways shows ([TimedStrumController]).
 *
 * @property round which of the three rounds of "Tocar junto" this is (revised in 2026-12-10).
 * @property speed how fast the chords come (revised in 2026-12-14); chosen before "Começar".
 * @property beats one result per beat that asks for a strum in [round], in order.
 * @property lastBeat the beat the last strum went to, for the big feedback; null before the first.
 * @property streak RIGHT beats in a row up to now (the combo); 0 after a beat that was not.
 * @property levelDb the microphone volume, for the bar; null with the microphone closed.
 */
data class TimedStrumState(
    val chordSymbol: String,
    val round: PlayAlong.Round,
    val speed: PlayAlong.Speed,
    val phase: Phase,
    val beats: List<BeatResult>,
    val lastBeat: Int? = null,
    val streak: Int = 0,
    val levelDb: Double? = null,
    val micError: MicrophoneError? = null,
    val summary: Summary? = null,
) {
    enum class Phase { READY, PLAYING, FINISHED }

    /**
     * @property correct whether the pass counts as right for the BKT (StrumAttempt.isCorrect).
     * @property stars 0 to 3 ([StrumStars]); only for the screen, never for the BKT.
     * @property bestStreak the longest run of RIGHT beats.
     * @property level the mastery band after this attempt; null while it is being saved, or if saving failed.
     */
    data class Summary(
        val onTimeAndRight: Int,
        val beats: Int,
        val correct: Boolean,
        val level: MasteryLevel?,
        val stars: Int = StrumStars.of(onTimeAndRight, beats),
        val bestStreak: Int = 0,
    )
}
