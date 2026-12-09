package app.bardo.tutoring.rhythm

/**
 * When a strum counts as "in time" in the lesson that scrolls sideways (decided in 2026-12-09,
 * CLAUDE.md, section 3).
 */
object StrumTiming {
    /** Decided in 2026-12-09 (provisional, to measure with students): up to 0.15 s before or after the beat. */
    const val TOLERANCE_SECONDS = 0.15

    /**
     * PROVISIONAL (`⏳ PENDENTE`, CLAUDE.md, section 3): how long the phone takes to hand over the
     * sound it just heard, beyond what the app already measures. It differs on each phone; until
     * there is a way to measure it, this estimate.
     */
    const val INPUT_LATENCY_SECONDS = 0.05

    /**
     * The check of a strum arrives about half a second after it (the app needs 0.35 s of sound):
     * a beat with no strum is only "missed" after this.
     */
    const val RESULT_DELAY_SECONDS = 0.7
}
