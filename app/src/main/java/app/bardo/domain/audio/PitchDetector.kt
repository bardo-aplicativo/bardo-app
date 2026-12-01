package app.bardo.domain.audio

/**
 * The only door between the app and the pitch detection library (CLAUDE.md, section 4).
 *
 * The TarsosDSP implementation will live in this package and is the only place allowed to
 * import TarsosDSP classes. Audio source: MediaRecorder.AudioSource.VOICE_RECOGNITION.
 * Everything else (screens, tutoring, tests) depends on this interface, so it can use a fake.
 */
interface PitchDetector {
    /** Starts listening to the microphone. Readings arrive on [listener] until [stop]. */
    fun start(listener: Listener)

    fun stop()

    fun interface Listener {
        fun onReading(reading: PitchReading)

        /**
         * The microphone stopped (or never started): no more readings until [start] is called again.
         * Called at most once per [start]. The default ignores it.
         */
        fun onError(error: MicrophoneError) {}
    }
}
