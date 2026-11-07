package app.bardo.learner.bkt

/**
 * The four BKT parameters (CLAUDE.md, section 5). Approved on 2026-11-06.
 * This is the ONLY place where these numbers may appear. Protected zone: do not change
 * without approval from all teams. Rationale: docs/bkt-faixas-e-parametros.md.
 */
data class BktParams(
    /** P(L0): chance the student already masters the chord before practicing. */
    val pInit: Double = 0.10,
    /** P(T): chance of learning the chord at each attempt. */
    val pTransit: Double = 0.10,
    /** P(G): chance of a correct attempt without mastering (luck, copying the diagram). */
    val pGuess: Double = 0.25,
    /** P(S): chance of a wrong attempt despite mastering (slip, microphone misreading). */
    val pSlip: Double = 0.10,
) {
    init {
        require(pInit in 0.0..1.0) { "pInit must be between 0 and 1" }
        require(pTransit in 0.0..1.0) { "pTransit must be between 0 and 1" }
        // Sanity rule from CLAUDE.md: above 0.5 the model degenerates.
        require(pGuess >= 0.0 && pGuess < 0.5) { "pGuess must be below 0.5" }
        require(pSlip >= 0.0 && pSlip < 0.5) { "pSlip must be below 0.5" }
    }

    companion object {
        val DEFAULT = BktParams()
    }
}
