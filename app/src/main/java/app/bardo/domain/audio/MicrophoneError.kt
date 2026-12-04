package app.bardo.domain.audio

/**
 * The only two microphone errors (docs/componentes.md, section 3). Any other failure to open or read
 * the microphone is reported as [MIC_BUSY], which already asks the student to try again.
 */
enum class MicrophoneError {
    /** The app is not allowed to use the microphone. */
    PERMISSION_DENIED,

    /** The microphone could not be opened or read (usually another app is using it). */
    MIC_BUSY,
}
