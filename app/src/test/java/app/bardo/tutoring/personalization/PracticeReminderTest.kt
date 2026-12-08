package app.bardo.tutoring.personalization

import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Test

class PracticeReminderTest {

    private fun answers(daily: DailyPracticeTime, weekly: WeeklyPracticeDays) = PersonalizationAnswers(
        experience = GuitarExperience.entries.first(),
        level = SelfReportedLevel.BEGINNER,
        goal = LearningGoal.PLAY_SONGS,
        dailyTime = daily,
        weeklyDays = weekly,
        wantsReminder = true,
    )

    // Saturday, 5 December 2026, 11:07.
    private val saturdayMorning = LocalDateTime(2026, 12, 5, 11, 7)

    @Test
    fun `every day starts today at 19h`() {
        val r = PracticeReminder.plan(answers(DailyPracticeTime.FROM_15_TO_30_MINUTES, WeeklyPracticeDays.EVERY_DAY), saturdayMorning)
        assertEquals(LocalDateTime(2026, 12, 5, 19, 0), r.start)
        assertEquals("FREQ=DAILY", r.recurrence)
        assertEquals(30, r.durationMinutes)
    }

    @Test
    fun `after 19h it starts tomorrow`() {
        val r = PracticeReminder.plan(answers(DailyPracticeTime.FROM_1_TO_2_HOURS, WeeklyPracticeDays.EVERY_DAY), LocalDateTime(2026, 12, 5, 20, 7))
        assertEquals(LocalDateTime(2026, 12, 6, 19, 0), r.start)
        assertEquals(60, r.durationMinutes)
    }

    @Test
    fun `weekdays start on the next weekday`() {
        val r = PracticeReminder.plan(answers(DailyPracticeTime.NOT_SURE_YET, WeeklyPracticeDays.FOUR_OR_FIVE_DAYS), saturdayMorning)
        assertEquals(DayOfWeek.MONDAY, r.start.dayOfWeek)
        assertEquals(LocalDateTime(2026, 12, 7, 19, 0), r.start)
        assertEquals("FREQ=WEEKLY;BYDAY=MO,TU,WE,TH,FR", r.recurrence)
    }

    @Test
    fun `two or three days a week is monday, wednesday and friday`() {
        val r = PracticeReminder.plan(answers(DailyPracticeTime.FROM_15_TO_30_MINUTES, WeeklyPracticeDays.TWO_OR_THREE_DAYS), saturdayMorning)
        assertEquals("FREQ=WEEKLY;BYDAY=MO,WE,FR", r.recurrence)
        assertEquals(DayOfWeek.MONDAY, r.start.dayOfWeek)
    }

    @Test
    fun `one day a week repeats on the weekday of the first practice`() {
        val r = PracticeReminder.plan(answers(DailyPracticeTime.FROM_15_TO_30_MINUTES, WeeklyPracticeDays.ONE_DAY), saturdayMorning)
        assertEquals("FREQ=WEEKLY", r.recurrence)
        assertEquals(LocalDateTime(2026, 12, 5, 19, 0), r.start)
    }
}
