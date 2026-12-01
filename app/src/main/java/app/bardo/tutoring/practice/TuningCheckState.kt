package app.bardo.tutoring.practice

import app.bardo.domain.audio.MicrophoneError

/**
 * What the tuning check screen shows (CLAUDE.md, section 11, "Conferência da afinação").
 * Built by [TuningCheckController]; the screen only shows it.
 */
data class TuningCheckState(
    val strings: List<TuningCheckString>,
    /** Index in [strings] of the string to play now; null when there is nothing to play. */
    val currentIndex: Int?,
    val phase: Phase,
    /** The last pluck of the current string had no clear note: play it again. */
    val noClearNote: Boolean = false,
    /** Latest sound level while listening, for the volume bar. */
    val levelDb: Double? = null,
    /** The microphone stopped with this error; [TuningCheckController.start] tries again. */
    val micError: MicrophoneError? = null,
) {
    val current: TuningCheckString? get() = currentIndex?.let(strings::get)
    val outOfTune: List<TuningCheckString> get() = strings.filter { it.status == TuningStatus.OUT_OF_TUNE }

    enum class Phase {
        /** The microphone is off. */
        IDLE,

        /** Waiting for the student to pluck the current open string. */
        LISTENING,

        /** Every string was played and some are out of tune: tune them with a tuner and check again. */
        NEEDS_TUNING,

        /** All six strings are in tune: the chord can be shown. */
        PASSED,
    }
}

/** One open string in the tuning check. [noteName] in Portuguese ("Mi", "Lá"...). */
data class TuningCheckString(
    val stringNumber: Int,
    val noteName: String,
    val status: TuningStatus = TuningStatus.NOT_CHECKED,
)

enum class TuningStatus { NOT_CHECKED, IN_TUNE, OUT_OF_TUNE }
