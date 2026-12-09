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

        /**
         * The raw sound, for what a single note is not enough to check (a whole chord, [ChordStrumListener]):
         * [count] new samples in -1..1, about every 23 ms, before the reading made from them. The array
         * is reused: copy what you keep. The default ignores it.
         */
        fun onSamples(samples: FloatArray, count: Int, sampleRate: Int) {}
    }
}
