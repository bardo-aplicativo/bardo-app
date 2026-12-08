package app.bardo.domain.audio

/**
 * Values every pitch detector shares, on Android (TarsosDSP) and on iPhone, so the silence limit is
 * the same everywhere (CLAUDE.md, sections 4 and 16). Protected zone (CLAUDE.md, section 7).
 */
object PitchDefaults {
    /** Below this RMS it is silence. PROVISIONAL until measured on a real guitar. */
    const val SILENCE_RMS = 0.01f
}
