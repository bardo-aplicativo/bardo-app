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
}
