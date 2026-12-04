package app.bardo.domain.tuning

/** What the tuner says about the string being tuned (Figma: the four "Afinador" screens). */
enum class TuningStatus {
    /** No clear note yet: "Toque a corda ‘Ré’". */
    NO_SOUND,

    /** The string sounds lower than it should: "Subir a afinação". */
    BELOW,

    /** The string sounds higher than it should: "Descer a afinação". */
    ABOVE,

    /** Close enough to the right note: "Isso mesmo!". */
    IN_TUNE,
}
