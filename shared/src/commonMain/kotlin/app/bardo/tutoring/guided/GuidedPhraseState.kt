package app.bardo.tutoring.guided

import app.bardo.domain.audio.MicrophoneError

/** What the guided phrase screen shows ([GuidedPhraseController]). */
data class GuidedPhraseState(
    val mode: Mode = Mode.LISTEN,
    /** Where the lesson is, in beats from the first note. */
    val beat: Double = 0.0,
    /** The note shown as "Agora". */
    val index: Int = 0,
    val speed: PhraseSpeed = PhraseSpeed.NORMAL,
    val repeat: Boolean = false,
    /** "Ouvir": the recording is playing. */
    val playing: Boolean = false,
    /** "Praticar": the microphone is open. */
    val practicing: Boolean = false,
    /** The recording can be played (still loading, or missing, when false). */
    val mediaReady: Boolean = false,
    val status: Status = Status.LISTEN_READY,
    /** The last pitch heard while practicing; changes with every reading, so it is never read aloud. */
    val heard: Heard? = null,
    val micError: MicrophoneError? = null,
) {
    enum class Mode { LISTEN, PRACTICE }

    /** The sentence under the lesson; it changes only on events, so a screen reader can announce it. */
    enum class Status {
        LISTEN_READY,
        LOADING,
        MEDIA_UNAVAILABLE,
        PLAYING,
        PAUSED,
        NOTE_SELECTED,
        LISTEN_FINISHED,
        MEDIA_ENDED_EARLY,
        PRACTICE_READY,
        PRACTICE_WAITING,
        PRACTICE_NOTE_RIGHT,
        PRACTICE_PAUSED,
        PRACTICE_FINISHED,
        MIC_STOPPED,
    }

    /** A pitch heard by the microphone and how far it is from the note, in cents (null: not a guitar note). */
    data class Heard(val frequencyHz: Double, val cents: Double?)
}
