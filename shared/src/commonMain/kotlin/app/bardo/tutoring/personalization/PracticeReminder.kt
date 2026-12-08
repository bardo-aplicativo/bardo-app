package app.bardo.tutoring.personalization

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.atTime
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.plus

/**
 * The practice the student puts in their calendar after "Sim" on "Você gostaria de ativar um
 * lembrete?" (decided on 2026-12-05). Built from their answers; the calendar app opens with it filled
 * in, and the student can change anything before saving.
 *
 * @property start the first practice.
 * @property durationMinutes from "Quanto tempo pretende praticar por dia?".
 * @property recurrence the repeat rule the calendar understands (RFC 5545 RRULE), from "por semana".
 */
data class PracticeReminder(val start: LocalDateTime, val durationMinutes: Int, val recurrence: String) {

    companion object {
        /** No time is asked in the questionnaire: 19:00 by default (decided on 2026-12-05). */
        val DEFAULT_TIME: LocalTime = LocalTime(19, 0)

        fun plan(answers: PersonalizationAnswers, now: LocalDateTime): PracticeReminder {
            val days = daysOf(answers.weeklyDays)
            return PracticeReminder(
                start = firstPractice(now, days),
                durationMinutes = minutesOf(answers.dailyTime),
                recurrence = ruleOf(answers.weeklyDays, days),
            )
        }

        fun minutesOf(time: DailyPracticeTime): Int = when (time) {
            DailyPracticeTime.FROM_15_TO_30_MINUTES -> 30
            DailyPracticeTime.FROM_1_TO_2_HOURS -> 60
            DailyPracticeTime.NOT_SURE_YET -> 30
        }

        /** The practice days; null for "1 dia" (any day: the weekday of the first practice). */
        private fun daysOf(weekly: WeeklyPracticeDays): Set<DayOfWeek>? = when (weekly) {
            WeeklyPracticeDays.ONE_DAY -> null
            WeeklyPracticeDays.TWO_OR_THREE_DAYS -> setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY)
            WeeklyPracticeDays.FOUR_OR_FIVE_DAYS -> DayOfWeek.entries.filter { it.isoDayNumber <= 5 }.toSet()
            WeeklyPracticeDays.EVERY_DAY -> DayOfWeek.entries.toSet()
        }

        private fun ruleOf(weekly: WeeklyPracticeDays, days: Set<DayOfWeek>?): String = when {
            weekly == WeeklyPracticeDays.EVERY_DAY -> "FREQ=DAILY"
            days == null -> "FREQ=WEEKLY"
            else -> "FREQ=WEEKLY;BYDAY=" + days.sorted().joinToString(",") { it.name.take(2) }
        }

        /** The next 19:00 still ahead of [now], on one of the practice [days]. */
        private fun firstPractice(now: LocalDateTime, days: Set<DayOfWeek>?): LocalDateTime {
            var candidate = now.date.atTime(DEFAULT_TIME)
            while (candidate <= now || (days != null && candidate.dayOfWeek !in days)) {
                candidate = candidate.date.plus(1, DateTimeUnit.DAY).atTime(DEFAULT_TIME)
            }
            return candidate
        }
    }
}
