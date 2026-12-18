package app.bardo.learner.progress

/**
 * The game side of practising (decided on 2026-12-16): points, the days with practice and the
 * achievements already won. Kept on the phone, one file per account. **Separate from the BKT**:
 * none of it changes the mastery of any chord, and the BKT never reads it.
 *
 * @property days the days with practice, as ISO dates ("2026-12-16").
 * @property bests the best score of each song, in percent right and in time, by the song's id.
 * @property dayXp the points of each recent day, by ISO date (only the last weeks are kept).
 * @property challengeDays the recent days the daily challenge was done, as ISO dates.
 */
data class PracticeStats(
    val xp: Int = 0,
    val days: Set<String> = emptySet(),
    val achievements: Set<String> = emptySet(),
    val bests: Map<String, Int> = emptyMap(),
    val dayXp: Map<String, Int> = emptyMap(),
    val challengeDays: Set<String> = emptySet(),
)
