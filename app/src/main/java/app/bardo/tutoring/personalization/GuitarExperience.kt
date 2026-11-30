package app.bardo.tutoring.personalization

/** "Você já tocou violão?" (Figma: Questionário 2). Saved by name: do not rename the values. */
enum class GuitarExperience {
    OFTEN,
    SOMETIMES,
    ONCE_OR_TWICE,
    NEVER,
    ;

    /**
     * The level this answer already tells, so "Qual é o seu nível?" is skipped; null when the student
     * still has to choose. Who never played starts as a beginner (Figma "Fluxos", part 2).
     */
    val impliedLevel: SelfReportedLevel?
        get() = if (this == NEVER) SelfReportedLevel.BEGINNER else null
}
