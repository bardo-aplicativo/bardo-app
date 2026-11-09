package app.bardo.domain.audio

/**
 * Pitch detection algorithms compared in the TarsosDSP test (docs/teste-tarsos.md).
 * Our own names, so that nothing outside this package needs to import TarsosDSP.
 */
enum class PitchAlgorithm {
    /** Classic YIN. The default. */
    YIN,

    /** YIN computed with FFT: same idea, faster. */
    FFT_YIN,

    /** McLeod Pitch Method. */
    MPM,
}
