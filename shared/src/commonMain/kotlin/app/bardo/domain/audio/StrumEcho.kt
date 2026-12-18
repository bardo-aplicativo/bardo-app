package app.bardo.domain.audio

/**
 * What the reference track sounds like in the microphone when it plays from the phone's speaker
 * (decided by the team on 2026-12-17: the track plays during the pass, without headphones). Measured
 * on the chord or note the track plays alone in the bar to get ready, before the student plays.
 * Protected zone (CLAUDE.md, section 7).
 *
 * @property levelDb how loud the track alone is (RMS of the stretch that is checked, in dB, 0 = full scale).
 * @property peaks the frequencies that stood out in it ([SpectrumPeaks]); empty for a melody.
 */
data class StrumEcho(val levelDb: Double, val peaks: List<SpectralPeak> = emptyList()) {
    /**
     * How loud the track makes the note [hz]: its own peak there, or, for a note the track did not
     * play while it was measured (another chord of the song), the median of its peaks; null with no peaks.
     */
    fun noteDb(hz: Double): Double? {
        val near = peaks.filter { kotlin.math.abs(StringChecker.cents(it.frequencyHz, hz)) <= ChordStrumChecker.MATCH_CENTS }
        near.maxOfOrNull { it.levelDb }?.let { return it }
        val levels = peaks.map { it.levelDb }.sorted()
        return levels.getOrNull(levels.size / 2)
    }

    companion object {
        /**
         * PROVISIONAL, confirm with a real guitar and a phone speaker. A strum or pluck counts as the
         * student's only when it is at least this much louder than the track alone: the track by itself
         * (or a strum much softer than it) is not the student playing.
         */
        const val MARGIN_DB = 6.0

        /** The quieter of the [heard] measures (the student may have played over one of them), or null if none. */
        fun quietest(heard: List<StrumEcho>): StrumEcho? {
            return heard.minByOrNull { it.levelDb }
        }
    }
}
