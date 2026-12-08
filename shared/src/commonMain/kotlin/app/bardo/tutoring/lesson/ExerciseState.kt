package app.bardo.tutoring.lesson

/**
 * One question of a tutorial exercise, step by step, as in Figma:
 * 1. [ASKING]: the four answers;
 * 2. [SHOWING_ANSWER]: the tapped answer turns green (right) or orange (wrong), the callout on the
 *    picture appears;
 * 3. [FEEDBACK]: the card from the bottom: "Isso mesmo!" or "Boa tentativa!".
 * "Tentar novamente" goes back to [ASKING].
 */
data class ExerciseState(val phase: Phase = Phase.ASKING, val chosen: PartsExerciseAnswer? = null) {

    enum class Phase { ASKING, SHOWING_ANSWER, FEEDBACK }

    val isRight: Boolean get() = chosen?.correct == true

    /** An answer was tapped. Only while asking: a second tap changes nothing. */
    fun choose(answer: PartsExerciseAnswer) = if (phase == Phase.ASKING) ExerciseState(Phase.SHOWING_ANSWER, answer) else this

    /** After a moment showing the colour, the card comes up. */
    fun showFeedback() = if (phase == Phase.SHOWING_ANSWER) copy(phase = Phase.FEEDBACK) else this

    /** "Tentar novamente". */
    fun retry() = ExerciseState()
}
