package app.bardo.tutoring.personalization

import app.bardo.learner.profile.PersonalizationStore
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** The answers go to the learner model and come back the same. */
class PersonalizationAnswersTest {

    private val answers = PersonalizationAnswers(
        experience = GuitarExperience.NEVER,
        level = SelfReportedLevel.BEGINNER,
        goal = LearningGoal.PLAY_CHORDS,
        dailyTime = DailyPracticeTime.FROM_15_TO_30_MINUTES,
        weeklyDays = WeeklyPracticeDays.TWO_OR_THREE_DAYS,
        wantsReminder = true,
    )

    @Test
    fun `answers come back the same after being stored`() {
        assertEquals(answers, PersonalizationAnswers.fromStored(answers.toStored()))
    }

    @Test
    fun `a missing answer reads as not answered`() {
        assertNull(PersonalizationAnswers.fromStored(answers.toStored() - "goal"))
    }

    @Test
    fun `an unknown answer reads as not answered`() {
        assertNull(PersonalizationAnswers.fromStored(answers.toStored() + ("level" to "EXPERT")))
        assertNull(PersonalizationAnswers.fromStored(answers.toStored() + ("reminder" to "maybe")))
    }

    @Test
    fun `the use case saves the answers in the learner model`() = runBlocking {
        val store = object : PersonalizationStore {
            var saved: Map<String, String>? = null
            override fun load() = saved
            override fun save(answers: Map<String, String>) { saved = answers }
        }
        SavePersonalizationUseCase(store)(answers)
        assertEquals(answers, store.load()?.let(PersonalizationAnswers::fromStored))
    }

    @Test
    fun `no saved answers means it is the first time`() = runBlocking {
        val empty = object : PersonalizationStore {
            override fun load(): Map<String, String>? = null
            override fun save(answers: Map<String, String>) = Unit
        }
        assertNull(GetPersonalizationUseCase(empty)())
    }

    @Test
    fun `saved answers are read back`() = runBlocking {
        val saved = object : PersonalizationStore {
            override fun load(): Map<String, String>? = answers.toStored()
            override fun save(answers: Map<String, String>) = Unit
        }
        assertEquals(answers, GetPersonalizationUseCase(saved)())
    }
}
