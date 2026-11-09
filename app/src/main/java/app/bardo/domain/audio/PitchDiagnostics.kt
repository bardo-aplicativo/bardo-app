package app.bardo.domain.audio

/**
 * Raw result of one analysis window, with everything the TarsosDSP test screen shows.
 * The rest of the app uses [PitchReading], which is already filtered.
 *
 * @property frequencyHz frequency reported by the algorithm. TarsosDSP returns -1 when there is no clear note.
 * @property probability how confident the algorithm is (0 to 1).
 * @property isPitched whether the algorithm thinks this window has a note at all.
 * @property rms volume of the window (0 = silence, 1 = maximum).
 * @property processingMs time the algorithm took to analyze this window.
 */
data class PitchDiagnostics(
    val frequencyHz: Float,
    val probability: Float,
    val isPitched: Boolean,
    val rms: Float,
    val processingMs: Double,
)
