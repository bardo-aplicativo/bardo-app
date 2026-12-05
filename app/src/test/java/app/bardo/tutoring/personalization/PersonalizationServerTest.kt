package app.bardo.tutoring.personalization

import app.bardo.learner.profile.PersonalizationStore
import app.bardo.learner.sync.PersonalizationRemote
import java.io.IOException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The answers also live on the server, so a new version of the app does not ask again (2026-12-05). */
class PersonalizationServerTest {

    private val answers = PersonalizationAnswers(
        experience = GuitarExperience.entries.first(),
        level = SelfReportedLevel.entries.first(),
        goal = LearningGoal.entries.first(),
        dailyTime = DailyPracticeTime.FROM_15_TO_30_MINUTES,
        weeklyDays = WeeklyPracticeDays.TWO_OR_THREE_DAYS,
        wantsReminder = true,
    )

    private class MemoryStore(var saved: Map<String, String>? = null, var synced: Boolean = false) : PersonalizationStore {
        override fun load() = saved
        override fun save(answers: Map<String, String>) { saved = answers; synced = false }
        override fun isSynced() = synced
        override fun markSynced() { synced = true }
    }

    private class FakeServer(var saved: Map<String, String>? = null, var offline: Boolean = false) : PersonalizationRemote {
        var saves = 0
        override suspend fun fetch(): Map<String, String>? {
            if (offline) throw IOException("no internet")
            return saved
        }
        override suspend fun save(answers: Map<String, String>): Boolean {
            if (offline) throw IOException("no internet")
            saves++
            saved = answers
            return true
        }
    }

    @Test
    fun `a new version of the app finds the answers on the server and does not ask again`() = runBlocking {
        val phone = MemoryStore()
        val server = FakeServer(saved = answers.toStored())
        assertEquals(answers, GetPersonalizationUseCase(phone, server)())
        assertEquals(answers.toStored(), phone.saved)
        assertTrue(phone.synced)
    }

    @Test
    fun `nothing anywhere means the first time`() = runBlocking {
        assertNull(GetPersonalizationUseCase(MemoryStore(), FakeServer())())
    }

    @Test
    fun `without internet and nothing on the phone, the questionnaire is asked`() = runBlocking {
        assertNull(GetPersonalizationUseCase(MemoryStore(), FakeServer(saved = answers.toStored(), offline = true))())
    }

    @Test
    fun `answering saves on the phone and on the server`() = runBlocking {
        val phone = MemoryStore()
        val server = FakeServer()
        SavePersonalizationUseCase(phone, server)(answers)
        assertEquals(answers.toStored(), phone.saved)
        assertEquals(answers.toStored(), server.saved)
        assertTrue(phone.synced)
    }

    @Test
    fun `answers saved offline reach the server on the next start`() = runBlocking {
        val phone = MemoryStore()
        val server = FakeServer(offline = true)
        SavePersonalizationUseCase(phone, server)(answers)
        assertFalse(phone.synced)
        assertNull(server.saved)

        server.offline = false
        assertEquals(answers, GetPersonalizationUseCase(phone, server)())
        assertEquals(answers.toStored(), server.saved)
        assertTrue(phone.synced)

        // Already on the server: not sent again.
        GetPersonalizationUseCase(phone, server)()
        assertEquals(1, server.saves)
    }
}
