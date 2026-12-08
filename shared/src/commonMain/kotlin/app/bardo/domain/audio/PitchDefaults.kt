package app.bardo.domain.audio

/**
 * Values every pitch detector shares, on Android (TarsosDSP), on iPhone and in the browser, so the
 * limits are the same everywhere (CLAUDE.md, sections 4 and 16). Protected zone (CLAUDE.md, section 7).
 */
object PitchDefaults {
    /** Below this RMS it is silence. PROVISIONAL until measured on a real guitar. */
    const val SILENCE_RMS = 0.01f

    /** Below this confidence the reading counts as "no clear note". PROVISIONAL, as in the TarsosDSP test. */
    const val MIN_PROBABILITY = 0.85f

    /** 2048 samples ≈ 46 ms at 44.1 kHz: enough for the low E string (82 Hz). */
    const val BUFFER_SIZE = 2048

    /** A new analysis every 1024 new samples (≈ 23 ms at 44.1 kHz). */
    const val HOP_SIZE = 1024

    /** Level reported for digital silence (rms = 0). */
    const val SILENCE_DB = -120.0
}
