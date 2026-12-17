package app.bardo.tutoring.gamification

import app.bardo.learner.lesson.LessonProgressStores
import app.bardo.learner.progress.PracticeStatsStore
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

/**
 * Gives the points of a [PracticeEvent], marks today as a practice day and finds the new
 * achievements (decided on 2026-12-16). The rules are in [XpRules]; the Learner only keeps the numbers.
 */
class RewardUseCase(private val store: PracticeStatsStore) {

    fun reward(event: PracticeEvent, today: LocalDate): Reward {
        val before = store.load()
        val firstOfDay = today.toString() !in before.days
        val xp = XpRules.xpFor(event) + if (firstOfDay) XpRules.FIRST_OF_DAY else 0
        val days = before.days + today.toString()
        val total = before.xp + xp
        val level = XpRules.level(total)
        val inARow = XpRules.daysInARow(days, today)
        val won = XpRules.achievementsFor(event, level, inARow).map { it.id }.toSet() - before.achievements
        val play = event as? PracticeEvent.PlayAlong
        val song = play?.songId
        val oldBest = song?.let { before.bests[it] }
        val best = if (song == null) null else maxOf(oldBest ?: 0, play.percent)
        val bests = if (song == null || best == null) before.bests else before.bests + (song to best)
        val key = today.toString()
        val todayBefore = before.dayXp[key] ?: 0
        val dayXp = (before.dayXp + (key to todayBefore + xp)).entries
            .sortedByDescending { it.key }.take(XpRules.DAYS_KEPT).associate { it.key to it.value }
        store.save(before.copy(xp = total, days = days, achievements = before.achievements + won, bests = bests, dayXp = dayXp))
        return Reward(
            xp = xp,
            totalXp = total,
            level = level,
            levelProgress = XpRules.levelProgress(total),
            levelUp = level > XpRules.level(before.xp),
            daysInARow = inARow,
            newAchievements = won.mapNotNull(Achievement::byId).sortedBy { it.ordinal },
            stars = play?.let(XpRules::starsFor),
            newRecord = oldBest != null && play != null && play.percent > oldBest,
            bestPercent = best,
            todayXp = todayBefore + xp,
            dailyGoalReached = todayBefore < XpRules.DAILY_GOAL && todayBefore + xp >= XpRules.DAILY_GOAL,
        )
    }

    /** The best score of each song, in percent, by its record key ([PracticeEvent.chordSongId], [PracticeEvent.melodySongId]). */
    fun bests(): Map<String, Int> = store.load().bests

    /** What the student has so far, for the Home. */
    fun summary(today: LocalDate): Summary {
        val stats = store.load()
        return Summary(
            totalXp = stats.xp,
            level = XpRules.level(stats.xp),
            levelProgress = XpRules.levelProgress(stats.xp),
            daysInARow = XpRules.daysInARow(stats.days, today),
            achievements = stats.achievements.mapNotNull(Achievement::byId).sortedBy { it.ordinal },
            todayXp = stats.dayXp[today.toString()] ?: 0,
        )
    }

    data class Summary(
        val totalXp: Int,
        val level: Int,
        val levelProgress: Float,
        val daysInARow: Int,
        val achievements: List<Achievement>,
        val todayXp: Int = 0,
    ) {
        /** How far today's points are towards [XpRules.DAILY_GOAL], from 0 to 1. */
        val dailyGoalProgress: Float get() = (todayXp.toFloat() / XpRules.DAILY_GOAL).coerceAtMost(1f)
    }

    companion object {
        /** The account that signed in on this device; with none (the web preview), a guest on this device. */
        fun forAccount(email: String?) = RewardUseCase(LessonProgressStores.practiceStatsForAccount(email ?: GUEST))

        private const val GUEST = "convidado"

        /** Today, on the student's clock. */
        @OptIn(ExperimentalTime::class)
        fun today(): LocalDate = Clock.System.todayIn(TimeZone.currentSystemDefault())
    }
}
