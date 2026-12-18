package app.bardo.tutoring.lesson

import app.bardo.domain.ChordCatalog

/**
 * The guided chord lessons, by card of the Home and in the order they are shown (decided on 2026-12-15).
 * Mi menor is still the first one and keeps lesson 3's video.
 *
 * **Provisional:** the list and the order wait for the Figma file of the chord lessons; change only here.
 * All the lessons of a card are open: what Tutoring does in each mastery band is still pending
 * (CLAUDE.md, section 5).
 */
object ChordLessonCatalog {
    val E_MINOR = ChordLesson(ChordCatalog.E_MINOR, ChordFamily.MINOR, LessonVideo.E_MINOR_CHORD)

    val all: List<ChordLesson> = listOf(
        E_MINOR,
        ChordLesson(ChordCatalog.A_MINOR, ChordFamily.MINOR),
        ChordLesson(ChordCatalog.D_MINOR, ChordFamily.MINOR),
        ChordLesson(ChordCatalog.C_MAJOR, ChordFamily.MAJOR),
        ChordLesson(ChordCatalog.G_MAJOR, ChordFamily.MAJOR),
        ChordLesson(ChordCatalog.D_MAJOR, ChordFamily.MAJOR),
        ChordLesson(ChordCatalog.A_MAJOR, ChordFamily.MAJOR),
        ChordLesson(ChordCatalog.E_MAJOR, ChordFamily.MAJOR),
        ChordLesson(ChordCatalog.E_SEVEN, ChordFamily.SEVENTH),
        ChordLesson(ChordCatalog.A_SEVEN, ChordFamily.SEVENTH),
        ChordLesson(ChordCatalog.D_SEVEN, ChordFamily.SEVENTH),
        ChordLesson(ChordCatalog.G_SEVEN, ChordFamily.SEVENTH),
        ChordLesson(ChordCatalog.B_SEVEN, ChordFamily.SEVENTH),
    )

    /** The lessons of one card, in order. */
    fun of(family: ChordFamily): List<ChordLesson> = all.filter { it.family == family }

    /**
     * Where the lesson path of a card says "Comece aqui": the first lesson, in the card's order, that was
     * never practised ([practised] in the same order), or null when all were. Only the order of the
     * catalog: it does not look at the bands, whose rules are still pending (CLAUDE.md, section 5).
     */
    fun nextToStart(practised: List<Boolean>): Int? = practised.indexOfFirst { !it }.takeIf { it >= 0 }

    fun byChordId(chordId: String): ChordLesson? = all.firstOrNull { it.chord.id == chordId }
}
