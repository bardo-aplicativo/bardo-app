package app.bardo.tutoring.gamification

import app.bardo.learner.progress.InMemoryPracticeStatsStore
import app.bardo.learner.progress.PracticeStats
import app.bardo.tutoring.lesson.PlayAlongCatalog
import app.bardo.tutoring.lesson.SongPath
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DailyChallengeTest {
    private val day = LocalDate(2026, 12, 18)
    private fun key(i: Int) = PlayAlongCatalog.trackSongId(SongPath.songs[i].track)

    @Test
    fun noChallengeBeforeTheFirstStar() {
        assertNull(SongPath.dailyChallenge(emptyMap(), day))
        assertNull(SongPath.dailyChallenge(mapOf(key(0) to 40), day))
    }

    @Test
    fun theChallengeIsAStarredSongShortOfThreeStarsAndChangesWithTheDay() {
        val bests = mapOf(key(0) to 100, key(1) to 60, key(2) to 85)
        val picks = (0 until 6).map { SongPath.dailyChallenge(bests, LocalDate(2026, 12, 18 + it))!!.id }.toSet()
        assertEquals(setOf(SongPath.songs[1].id, SongPath.songs[2].id), picks)
        assertEquals(SongPath.dailyChallenge(bests, day), SongPath.dailyChallenge(bests, day))
        // Every starred song with 3 stars: any of them.
        assertEquals(SongPath.songs[0], SongPath.dailyChallenge(mapOf(key(0) to 100), day))
    }

    @Test
    fun oneStarInTheChallengeGivesTheBonusOnceADay() {
        val bests = mapOf(key(0) to 60)
        val store = InMemoryPracticeStatsStore(PracticeStats(days = setOf(day.toString()), bests = bests))
        val use = RewardUseCase(store)
        fun pass(right: Int, song: String = key(0)) = PracticeEvent.PlayAlong(PracticeEvent.Kind.CHORD_TRACK, right, 10, right >= 8, right, songId = song)
        assertFalse(use.reward(pass(3), day).challengeDone) // no star: no bonus
        assertFalse(use.reward(pass(10, key(1)), day).challengeDone) // another song (3 stars: never the challenge)
        val done = use.reward(pass(6), day)
        assertTrue(done.challengeDone)
        assertEquals(XpRules.FINISHED + 6 * XpRules.PER_RIGHT + XpRules.DAILY_CHALLENGE, done.xp)
        assertTrue(use.challengeDoneOn(day))
        assertFalse(use.reward(pass(7), day).challengeDone) // once a day
        assertNotEquals(true, use.challengeDoneOn(LocalDate(2026, 12, 19)))
    }

    @Test
    fun theHomeSummaryNamesTodaysChallengeAndWhetherItIsDone() {
        val store = InMemoryPracticeStatsStore(PracticeStats(bests = mapOf(key(0) to 60)))
        val use = RewardUseCase(store)
        assertNull(RewardUseCase(InMemoryPracticeStatsStore()).summary(day).challengeSongId)
        assertEquals(SongPath.songs[0].id, use.summary(day).challengeSongId)
        assertFalse(use.summary(day).challengeDone)
        use.reward(PracticeEvent.PlayAlong(PracticeEvent.Kind.CHORD_TRACK, 6, 10, false, 6, songId = key(0)), day)
        assertTrue(use.summary(day).challengeDone)
    }
}
