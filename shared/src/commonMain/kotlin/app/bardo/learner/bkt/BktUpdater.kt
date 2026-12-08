package app.bardo.learner.bkt

/**
 * Updates P(L), the chance the student masters a chord, after one attempt.
 * Formula fixed in CLAUDE.md, section 5. Protected zone: do not change without approval.
 */
class BktUpdater(private val params: BktParams = BktParams.DEFAULT) {

    /** P(L) for a chord the student has never practiced. */
    val initial: Double get() = params.pInit

    fun update(pKnown: Double, correct: Boolean): Double {
        require(pKnown in 0.0..1.0) { "probability must be between 0 and 1, was $pKnown" }
        val s = params.pSlip
        val g = params.pGuess
        val posterior = if (correct) {
            pKnown * (1 - s) / (pKnown * (1 - s) + (1 - pKnown) * g)
        } else {
            pKnown * s / (pKnown * s + (1 - pKnown) * (1 - g))
        }
        return posterior + (1 - posterior) * params.pTransit
    }
}
