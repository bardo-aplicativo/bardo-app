package app.bardo.tutoring.gamification

import app.bardo.learner.lesson.LessonProgressStores
import app.bardo.learner.progress.PracticeStatsStore
import app.bardo.tutoring.lesson.PlayAlongCatalog
import app.bardo.tutoring.lesson.SongPath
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
        val key = today.toString()
        val play = event as? PracticeEvent.PlayAlong
        // Today's challenge, as the list showed it before this pass (SongPath.dailyChallenge).
        val challenge = SongPath.dailyChallenge(before.bests, today)?.let { PlayAlongCatalog.trackSongId(it.track) }
        val challengeDone = play != null && challenge != null && play.songId == challenge &&
            XpRules.starsFor(play) >= 1 && key !in before.challengeDays
        val xp = XpRules.xpFor(event) + (if (firstOfDay) XpRules.FIRST_OF_DAY else 0) +
            (if (challengeDone) XpRules.DAILY_CHALLENGE else 0)
        val days = before.days + today.toString()
        val total = before.xp + xp
        val level = XpRules.level(total)
        val inARow = XpRules.daysInARow(days, today)
        val won = XpRules.achievementsFor(event, level, inARow).map { it.id }.toSet() - before.achievements
        val song = play?.songId
        val oldBest = song?.let { before.bests[it] }
        val best = if (song == null) null else maxOf(oldBest ?: 0, play.percent)
        val bests = if (song == null || best == null) before.bests else before.bests + (song to best)
        val todayBefore = before.dayXp[key] ?: 0
        val dayXp = (before.dayXp + (key to todayBefore + xp)).entries
            .sortedByDescending { it.key }.take(XpRules.DAYS_KEPT).associate { it.key to it.value }
        val challengeDays = if (challengeDone) (before.challengeDays + key).sortedDescending().take(XpRules.DAYS_KEPT).toSet() else before.challengeDays
        store.save(
            before.copy(xp = total, days = days, achievements = before.achievements + won, bests = bests, dayXp = dayXp, challengeDays = challengeDays),
        )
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
            shortOfRecord = if (oldBest != null && play != null && play.percent < oldBest) oldBest - play.percent else null,
            todayXp = todayBefore + xp,
            dailyGoalReached = todayBefore < XpRules.DAILY_GOAL && todayBefore + xp >= XpRules.DAILY_GOAL,
            challengeDone = challengeDone,
            streakExtended = firstOfDay && inARow > 1,
        )
    }

    /** The best score of each song, in percent, by its record key ([PracticeEvent.chordSongId], [PracticeEvent.melodySongId]). */
    fun bests(): Map<String, Int> = store.load().bests

    /** Whether today's challenge was already done ([SongPath.dailyChallenge]). */
    fun challengeDoneOn(today: LocalDate): Boolean = today.toString() in store.load().challengeDays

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
            challengeSongId = SongPath.dailyChallenge(stats.bests, today)?.id,
            challengeDone = today.toString() in stats.challengeDays,
            week = XpRules.lastWeek(stats.days, today),
            weekXp = XpRules.lastWeekXp(stats.dayXp, today),
        )
    }

    data class Summary(
        val totalXp: Int,
        val level: Int,
        val levelProgress: Float,
        val daysInARow: Int,
        val achievements: List<Achievement>,
        val todayXp: Int = 0,
        /** Today's challenge song ([SongPath.dailyChallenge]); null before the first star. */
        val challengeSongId: String? = null,
        /** Today's challenge already done. */
        val challengeDone: Boolean = false,
        /** The last 7 days, oldest first and today last: whether each had practice ([XpRules.lastWeek]). */
        val week: List<Boolean> = emptyList(),
        /** The points of each of those days, same order ([XpRules.lastWeekXp]). */
        val weekXp: List<Int> = emptyList(),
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
