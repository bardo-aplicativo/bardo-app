package app.bardo.tutoring.personalization

/**
 * Everything the student answered in "Personalizando o Bardo".
 *
 * For now the app only keeps the answers. Which point of the course each answer leads to is still
 * pending (Figma "Fluxos", Pontos para a equipe decidir), so Tutoring does not use them yet.
 */
data class PersonalizationAnswers(
    val experience: GuitarExperience,
    val level: SelfReportedLevel,
    val goal: LearningGoal,
    val dailyTime: DailyPracticeTime,
    val weeklyDays: WeeklyPracticeDays,
    /**
     * "Sim" on "Você gostaria de ativar um lembrete?". The app then opens the calendar with the
     * practice filled in ([PracticeReminder]); the Bardo itself sends no notifications yet.
     */
    val wantsReminder: Boolean,
) {
    /** The answers as the learner model keeps them: question id to answer id. */
    fun toStored(): Map<String, String> = mapOf(
        EXPERIENCE to experience.name,
        LEVEL to level.name,
        GOAL to goal.name,
        DAILY_TIME to dailyTime.name,
        WEEKLY_DAYS to weeklyDays.name,
        REMINDER to wantsReminder.toString(),
    )

    companion object {
        private const val EXPERIENCE = "experience"
        private const val LEVEL = "level"
        private const val GOAL = "goal"
        private const val DAILY_TIME = "daily_time"
        private const val WEEKLY_DAYS = "weekly_days"
        private const val REMINDER = "reminder"

        /** Reads saved answers back; null if any is missing or unknown. */
        fun fromStored(stored: Map<String, String>): PersonalizationAnswers? = try {
            PersonalizationAnswers(
                experience = GuitarExperience.valueOf(stored.getValue(EXPERIENCE)),
                level = SelfReportedLevel.valueOf(stored.getValue(LEVEL)),
                goal = LearningGoal.valueOf(stored.getValue(GOAL)),
                dailyTime = DailyPracticeTime.valueOf(stored.getValue(DAILY_TIME)),
                weeklyDays = WeeklyPracticeDays.valueOf(stored.getValue(WEEKLY_DAYS)),
                wantsReminder = stored.getValue(REMINDER).toBooleanStrict(),
            )
        } catch (e: NoSuchElementException) {
            null
        } catch (e: IllegalArgumentException) {
            null
        }
    }
}
