package app.bardo.ui.personalization

import app.bardo.tutoring.personalization.PracticeReminder

import app.bardo.tutoring.personalization.DailyPracticeTime
import app.bardo.tutoring.personalization.GuitarExperience
import app.bardo.tutoring.personalization.LearningGoal
import app.bardo.tutoring.personalization.PersonalizationAnswers
import app.bardo.tutoring.personalization.SelfReportedLevel
import app.bardo.tutoring.personalization.WeeklyPracticeDays

/**
 * Where the student is in "Personalizando o Bardo" and what they have answered so far.
 *
 * Each answer moves to the next screen. An answer for a screen that is no longer showing (a second
 * tap during the transition) is ignored.
 */
data class PersonalizationUiState(
    val step: PersonalizationStep = PersonalizationStep.INTRO,
    val experience: GuitarExperience? = null,
    val level: SelfReportedLevel? = null,
    val goal: LearningGoal? = null,
    val dailyTime: DailyPracticeTime? = null,
    val weeklyDays: WeeklyPracticeDays? = null,
    /** The last answer was given and is being saved: no more taps. */
    val saving: Boolean = false,
    /** Saved: time to go to the home screen. */
    val finished: Boolean = false,
    /** "Sim" on the reminder: the practice to put in the calendar before going on (2026-12-05). */
    val reminder: PracticeReminder? = null,
) {
    fun start() = if (step == PersonalizationStep.INTRO) copy(step = PersonalizationStep.EXPERIENCE) else this

    /** "Nunca toquei" skips "Qual é o seu nível?" and goes straight to the goal, as a beginner. */
    fun withExperience(answer: GuitarExperience): PersonalizationUiState {
        if (step != PersonalizationStep.EXPERIENCE) return this
        val implied = answer.impliedLevel ?: return copy(experience = answer, step = PersonalizationStep.LEVEL)
        return copy(experience = answer, level = implied, step = PersonalizationStep.GOAL)
    }

    fun withLevel(answer: SelfReportedLevel) =
        if (step == PersonalizationStep.LEVEL) copy(level = answer, step = PersonalizationStep.GOAL) else this

    fun withGoal(answer: LearningGoal) =
        if (step == PersonalizationStep.GOAL) copy(goal = answer, step = PersonalizationStep.DAILY_TIME) else this

    fun withDailyTime(answer: DailyPracticeTime) =
        if (step == PersonalizationStep.DAILY_TIME) copy(dailyTime = answer, step = PersonalizationStep.WEEKLY_DAYS) else this

    fun withWeeklyDays(answer: WeeklyPracticeDays) =
        if (step == PersonalizationStep.WEEKLY_DAYS) copy(weeklyDays = answer, step = PersonalizationStep.REMINDER) else this

    /** All the answers, with the last one; null if this is not the moment to finish. */
    fun answersWith(wantsReminder: Boolean): PersonalizationAnswers? {
        if (step != PersonalizationStep.REMINDER || saving || finished) return null
        return PersonalizationAnswers(
            experience = experience ?: return null,
            level = level ?: return null,
            goal = goal ?: return null,
            dailyTime = dailyTime ?: return null,
            weeklyDays = weeklyDays ?: return null,
            wantsReminder = wantsReminder,
        )
    }

    /**
     * The screen before this one, keeping the answers; null on the first screen. A skipped level
     * question is skipped going back too.
     */
    fun previous(): PersonalizationUiState? {
        if (step == PersonalizationStep.INTRO || saving || finished) return null
        var before = PersonalizationStep.entries[step.ordinal - 1]
        if (before == PersonalizationStep.LEVEL && experience?.impliedLevel != null) before = PersonalizationStep.EXPERIENCE
        return copy(step = before)
    }
}
