package app.bardo.learner.bkt

/**
 * Band limits (CLAUDE.md, section 5). Approved on 2026-11-06. Protected zone.
 *
 * Not mastered: 0 <= P(L) < 0.40 · Learning: 0.40 <= P(L) < 0.95 · Mastered: P(L) >= 0.95
 */
object MasteryBands {
    const val LEARNING_FROM = 0.40
    const val MASTERED_FROM = 0.95

    fun of(pKnown: Double): MasteryBand {
        require(pKnown in 0.0..1.0) { "probability must be between 0 and 1, was $pKnown" }
        return when {
            pKnown >= MASTERED_FROM -> MasteryBand.MASTERED
            pKnown >= LEARNING_FROM -> MasteryBand.LEARNING
            else -> MasteryBand.NOT_MASTERED
        }
    }
}
