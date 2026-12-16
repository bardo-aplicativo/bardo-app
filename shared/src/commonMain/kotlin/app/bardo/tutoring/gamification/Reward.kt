package app.bardo.tutoring.gamification

/**
 * What the student earned with one [PracticeEvent], to show on the result screen.
 *
 * @property xp the points of this event; [totalXp] all of them.
 * @property levelUp true when this event reached a new [level].
 * @property daysInARow the days in a row with practice, counting today.
 * @property newAchievements the achievements won with this event.
 */
data class Reward(
    val xp: Int,
    val totalXp: Int,
    val level: Int,
    val levelProgress: Float,
    val levelUp: Boolean,
    val daysInARow: Int,
    val newAchievements: List<Achievement>,
)
