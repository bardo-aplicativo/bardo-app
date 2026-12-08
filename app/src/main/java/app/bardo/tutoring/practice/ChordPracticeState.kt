package app.bardo.tutoring.practice

import app.bardo.domain.audio.MicrophoneError
import app.bardo.tutoring.MasteryLevel

/** Everything the practice screen shows. Built by [ChordPracticeController]; the screen only shows it. */
data class ChordPracticeState(
    val chordSymbol: String,
    val strings: List<PracticeStringState>,
    /** Index in [strings] of the string to play now; null once every string was played or skipped. */
    val currentIndex: Int?,
    val phase: Phase,
    /** Latest sound level while listening, for the volume bar. */
    val levelDb: Double? = null,
    val summary: Summary? = null,
    /** The microphone stopped with this error; [ChordPracticeController.start] tries again. */
    val micError: MicrophoneError? = null,
    /** Too many results in a row were not right: the screen offers help (ChordPracticeController.WRONG_IN_A_ROW_FOR_HELP). */
    val needsHelp: Boolean = false,
) {
    val current: PracticeStringState? get() = currentIndex?.let(strings::get)

    enum class Phase {
        /** The microphone is off (before starting, or the screen went to the background). */
        IDLE,

        /** Waiting for the student to pluck the current string. */
        LISTENING,

        /** The current string has a result: the student chooses "next" or "repeat". */
        SHOWING_RESULT,

        /** Every string was played: the attempt is over. */
        FINISHED,
    }

    /**
     * @property correctAttempt the whole attempt counts as correct (CLAUDE.md, section 5).
     * @property level the chord's band after the attempt; null if nobody is signed in or it could not be saved.
     */
    data class Summary(
        val correctStrings: Int,
        val totalStrings: Int,
        val correctAttempt: Boolean,
        val level: MasteryLevel?,
    )
}
