package app.bardo.domain.audio

/**
 * One analysis window from the microphone.
 *
 * @property frequencyHz the detected pitch, or null when no clear note was heard
 *   (silence, noise, or a muted string).
 * @property levelDb sound level, used by the UI volume bar and the "noisy room" warning.
 */
data class PitchReading(
    val frequencyHz: Double?,
    val levelDb: Double,
)
