package app.bardo.tutoring

import app.bardo.learner.bkt.MasteryBand

/**
 * The mastery band of a chord, as Tutoring hands it to the screens (CLAUDE.md, section 5).
 * The UI never imports the learner model, so it gets this type instead of the learner's band,
 * and never the probability behind it.
 */
enum class MasteryLevel {
    /** "Não domina". */
    NOT_MASTERED,

    /** "Está aprendendo". */
    LEARNING,

    /** "Domina". */
    MASTERED,
    ;

    companion object {
        fun from(band: MasteryBand): MasteryLevel = when (band) {
            MasteryBand.NOT_MASTERED -> NOT_MASTERED
            MasteryBand.LEARNING -> LEARNING
            MasteryBand.MASTERED -> MASTERED
        }
    }
}
