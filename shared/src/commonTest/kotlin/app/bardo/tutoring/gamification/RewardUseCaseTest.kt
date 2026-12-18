package app.bardo.tutoring.gamification

import app.bardo.learner.progress.InMemoryPracticeStatsStore
import app.bardo.learner.progress.PracticeStats
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class RewardUseCaseTest {
    private val day = LocalDate(2026, 12, 16)

    @Test
    fun aRightPassEarnsPointsTheFirstOfTheDayAndAchievements() {
        val store = InMemoryPracticeStatsStore()
        val reward = RewardUseCase(store).reward(PracticeEvent.PlayAlong(PracticeEvent.Kind.MELODY, 30, 30, correct = true, bestRun = 30), day)
        val expected = XpRules.FINISHED + 30 * XpRules.PER_RIGHT + XpRules.CORRECT_BONUS + XpRules.PERFECT_BONUS + XpRules.FIRST_OF_DAY
        assertEquals(expected, reward.xp)
        assertEquals(expected, store.load().xp)
        assertEquals(2, reward.level) // 445 points
        assertTrue(reward.levelUp)
        assertEquals(1, reward.daysInARow)
        assertEquals(listOf(Achievement.FIRST_SONG, Achievement.PERFECT, Achievement.MELODIST, Achievement.STREAK_10), reward.newAchievements)
    }

    @Test
    fun anAchievementIsWonOnlyOnceAndTheDayBonusOncePerDay() {
        val store = InMemoryPracticeStatsStore()
        val useCase = RewardUseCase(store)
        val event = PracticeEvent.PlayAlong(PracticeEvent.Kind.CHORD, 4, 16, correct = false, bestRun = 2)
        useCase.reward(event, day)
        val second = useCase.reward(event, day)
        assertEquals(XpRules.FINISHED + 4 * XpRules.PER_RIGHT, second.xp)
        assertEquals(emptyList(), second.newAchievements)
        assertFalse(second.levelUp)
    }

    @Test
    fun daysInARowCountBackFromTodayOrYesterday() {
        val store = InMemoryPracticeStatsStore(PracticeStats(days = setOf("2026-12-13", "2026-12-14", "2026-12-15")))
        val reward = RewardUseCase(store).reward(PracticeEvent.StringPass(6, 6, correct = true), day)
        assertEquals(4, reward.daysInARow)
        assertTrue(Achievement.DAYS_3 in reward.newAchievements)
        assertEquals(3, XpRules.daysInARow(setOf("2026-12-13", "2026-12-14", "2026-12-15"), day))
        assertEquals(0, XpRules.daysInARow(setOf("2026-12-10"), day))
    }

    @Test
    fun starsGoByThePercentAndTheRecordIsKeptPerSong() {
        val store = InMemoryPracticeStatsStore()
        val use = RewardUseCase(store)
        fun pass(right: Int) = PracticeEvent.PlayAlong(PracticeEvent.Kind.MELODY, right, 10, right >= 8, right, songId = "melody-twinkle-60")
        val first = use.reward(pass(6), day)
        assertEquals(1, first.stars)
        assertFalse(first.newRecord) // the first time is not a record
        assertEquals(60, first.bestPercent)
        assertEquals(null, first.shortOfRecord) // nothing to beat yet
        val better = use.reward(pass(9), day)
        assertEquals(2, better.stars)
        assertTrue(better.newRecord)
        assertEquals(90, store.load().bests["melody-twinkle-60"])
        val worse = use.reward(pass(4), day)
        assertEquals(0, worse.stars)
        assertFalse(worse.newRecord)
        assertEquals(90, worse.bestPercent)
        assertEquals(50, worse.shortOfRecord) // 40% against the record of 90%
        assertEquals(null, use.reward(pass(9), day).shortOfRecord) // a tie is not short
        assertEquals(3, use.reward(pass(10), day).stars)
    }

    @Test
    fun theDailyGoalCountsOnlyTodaysPoints() {
        val store = InMemoryPracticeStatsStore()
        val use = RewardUseCase(store)
        val small = PracticeEvent.StringPass(strings = 6, right = 1, correct = false)
        val first = use.reward(small, day) // 20 + 10 + 25 for the first of the day = 55
        assertFalse(first.dailyGoalReached)
        val second = use.reward(small, day) // 30 more: 85
        assertFalse(second.dailyGoalReached)
        val third = use.reward(small, day) // 115: the goal of 100 is reached now, and only now
        assertTrue(third.dailyGoalReached)
        assertFalse(use.reward(small, day).dailyGoalReached)
        assertEquals(0, use.summary(LocalDate(2026, 12, 17)).todayXp)
        assertEquals(1f, use.summary(day).dailyGoalProgress)
    }

    @Test
    fun theWeekStripShowsTheLastSevenDaysEndingToday() {
        val days = setOf("2026-12-10", "2026-12-12", "2026-12-16", "2026-12-01")
        assertEquals(listOf(true, false, true, false, false, false, true), XpRules.lastWeek(days, day))
        val store = InMemoryPracticeStatsStore(PracticeStats(days = days))
        assertEquals(7, RewardUseCase(store).summary(day).week.size)
        assertEquals(List(7) { false }, XpRules.lastWeek(emptySet(), day))
    }

    @Test
    fun theWeekStripKnowsThePointsOfEachDay() {
        val dayXp = mapOf("2026-12-10" to 120, "2026-12-16" to 45, "2026-12-01" to 300)
        assertEquals(listOf(120, 0, 0, 0, 0, 0, 45), XpRules.lastWeekXp(dayXp, day))
        val store = InMemoryPracticeStatsStore(PracticeStats(dayXp = dayXp))
        assertEquals(listOf(120, 0, 0, 0, 0, 0, 45), RewardUseCase(store).summary(day).weekXp)
    }

    @Test
    fun theFirstPassOfADayAfterYesterdayExtendsTheStreakOnce() {
        val store = InMemoryPracticeStatsStore(PracticeStats(days = setOf("2026-12-15")))
        val useCase = RewardUseCase(store)
        val pass = PracticeEvent.PlayAlong(PracticeEvent.Kind.MELODY, 5, 10, correct = false, bestRun = 2)
        assertTrue(useCase.reward(pass, day).streakExtended)
        assertFalse(useCase.reward(pass, day).streakExtended) // second pass of the same day
        val fresh = RewardUseCase(InMemoryPracticeStatsStore())
        assertFalse(fresh.reward(pass, day).streakExtended) // the very first day is not a streak
    }

    @Test
    fun lockedBadgesThatCountUpSayHowFarTheStudentIs() {
        assertEquals(2 to 3, XpRules.progressTo(Achievement.DAYS_3, level = 1, daysInARow = 2))
        assertEquals(7 to 7, XpRules.progressTo(Achievement.DAYS_7, level = 1, daysInARow = 9))
        assertEquals(3 to 5, XpRules.progressTo(Achievement.LEVEL_5, level = 3, daysInARow = 0))
        assertEquals(null, XpRules.progressTo(Achievement.PERFECT, level = 3, daysInARow = 2))
    }

    @Test
    fun theNextLevelIsAlwaysSomePointsAway() {
        assertEquals(XpRules.PER_LEVEL, XpRules.toNextLevel(0))
        assertEquals(40, XpRules.toNextLevel(XpRules.PER_LEVEL * 2 - 40))
        assertEquals(XpRules.PER_LEVEL, XpRules.toNextLevel(XpRules.PER_LEVEL)) // just reached a level
    }
}
