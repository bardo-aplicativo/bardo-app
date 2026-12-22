package app.bardo.tutoring.lesson

import app.bardo.domain.ChordCatalog
import app.bardo.tutoring.MasteryLevel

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

    /**
     * The lesson after [chordId] on the same card (2026-12-18, "Próxima aula" at the end of a lesson), or null
     * for the last one of its card or an unknown chord. Only the catalog order: every chord lesson stays open.
     */
    /**
     * Where [lesson] sits on its card, as (number from 1, lessons on the card): "Aula 2 de 3" on the Objective
     * stage (2026-12-18). Null for a lesson that is not in the catalog.
     */
    fun placeOnCard(lesson: ChordLesson): Pair<Int, Int>? {
        val card = of(lesson.family)
        val index = card.indexOf(lesson)
        return if (index < 0) null else (index + 1) to card.size
    }

    fun lessonAfter(chordId: String): ChordLesson? {
        val lesson = byChordId(chordId) ?: return null
        val card = of(lesson.family)
        return card.getOrNull(card.indexOf(lesson) + 1)
    }

    /** What the Tom says on top of a chord list (2026-12-18), from the bands of its chords, in catalog order. */
    sealed interface Cheer {
        /** No chord practised yet: start with the first one. */
        data class Start(val index: Int) : Cheer

        /** Some chords practised: try the first one never practised. */
        data class TryNext(val index: Int) : Cheer

        /** Every chord practised, [left] of them not yet in "Domina". */
        data class KeepPractising(val left: Int) : Cheer

        /** Every chord in "Domina". */
        data object AllMastered : Cheer
    }

    /**
     * The Tom's line for a list whose chords have these bands ([levels], null for never practised). Only says
     * how many chords are in "Domina", never the number behind the band (CLAUDE.md, section 5), and changes
     * nothing in what opens: every chord lesson stays open.
     */
    fun cheer(levels: List<MasteryLevel?>): Cheer {
        require(levels.isNotEmpty()) { "a chord list has at least one chord" }
        val next = nextToStart(levels.map { it != null })
        return when {
            next != null && levels.all { it == null } -> Cheer.Start(next)
            next != null -> Cheer.TryNext(next)
            levels.all { it == MasteryLevel.MASTERED } -> Cheer.AllMastered
            else -> Cheer.KeepPractising(levels.count { it != MasteryLevel.MASTERED })
        }
    }
}
