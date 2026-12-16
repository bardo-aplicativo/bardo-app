package app.bardo.tutoring.guided

/**
 * The recording of a phrase, as the screen plays it (Android: MediaPlayer; site: the browser's audio).
 * The lesson always reads where the recording is ([positionMillis]) to know which note is sounding.
 */
interface PhraseMedia {
    /** How long the recording is, or null when unknown. */
    val durationMillis: Long?

    /** Where the recording is now, in milliseconds from its start. */
    val positionMillis: Long

    val isPlaying: Boolean

    /** The recording reached its end since the last [play]. */
    val hasEnded: Boolean

    fun play()
    fun pause()
    fun seekTo(millis: Long)

    /** Slower or faster without changing the pitch. */
    fun setSpeed(speed: Float)

    fun release()
}
