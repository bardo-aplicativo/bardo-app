package app.bardo.tutoring.gamification

/**
 * What the student earned with one [PracticeEvent], to show on the result screen.
 *
 * @property xp the points of this event; [totalXp] all of them.
 * @property levelUp true when this event reached a new [level].
 * @property daysInARow the days in a row with practice, counting today.
 * @property newAchievements the achievements won with this event.
 * @property stars 0 to 3 stars for a play-along pass ([XpRules.starsFor]); null for other events.
 * @property newRecord this pass beat the song's best score (not on the first time).
 * @property bestPercent the song's best score after this pass, in percent; null without a song.
 * @property todayXp the points of today so far, this event included.
 * @property dailyGoalReached this event reached [XpRules.DAILY_GOAL] for today.
 * @property challengeDone this pass did today's challenge, and [xp] holds [XpRules.DAILY_CHALLENGE].
 */
data class Reward(
    val xp: Int,
    val totalXp: Int,
    val level: Int,
    val levelProgress: Float,
    val levelUp: Boolean,
    val daysInARow: Int,
    val newAchievements: List<Achievement>,
    val stars: Int? = null,
    val newRecord: Boolean = false,
    val bestPercent: Int? = null,
    /** How many percentage points this pass fell short of the record it had to beat; null without one or when not short. */
    val shortOfRecord: Int? = null,
    val todayXp: Int = 0,
    val dailyGoalReached: Boolean = false,
    val challengeDone: Boolean = false,
    /** The first pass of today, and yesterday also had practice: the days in a row grew. */
    val streakExtended: Boolean = false,
)
