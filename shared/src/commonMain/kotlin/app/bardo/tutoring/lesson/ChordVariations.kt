package app.bardo.tutoring.lesson

import app.bardo.domain.Chord
import app.bardo.domain.ChordCatalog
import app.bardo.tutoring.gamification.XpRules
import app.bardo.tutoring.rhythm.ChordTrack

/**
 * Four play-along variations for every chord lesson, scrolling sideways (asked by the team on
 * 2026-12-18: first "crie umas 4 variações" for Mi menor, then "faça o mesmo com as outras aulas"),
 * from the easiest: one long strum per bar, two strums per bar (beats 1 and 3), a waltz in 3, and the
 * chord against a partner a few fingers away. Same tempo and same rule as every chord track: one
 * attempt per chord, 80% of its strums right and in time (CLAUDE.md, section 5).
 *
 * **Provisional:** the partners and the lengths; change only here.
 */
object ChordVariations {
    enum class Kind { LONG, HALF, WALTZ, MINOR_MAJOR, SEVENTH, NEIGHBOUR }

    /** One variation: what kind it is, its track, the chord it practises and, for a pair, the other chord. */
    class Variation(val kind: Kind, val track: ChordTrack, val chord: Chord, val partner: Chord? = null)

    /** The chord each lesson is paired with, and why: the major or minor of the same root, the chord without the seventh, or a usual neighbour. */
    private val partners: Map<String, Pair<Chord, Kind>> = with(ChordCatalog) {
        mapOf(
            E_MINOR.id to (E_MAJOR to Kind.MINOR_MAJOR),
            A_MINOR.id to (A_MAJOR to Kind.MINOR_MAJOR),
            D_MINOR.id to (D_MAJOR to Kind.MINOR_MAJOR),
            C_MAJOR.id to (A_MINOR to Kind.NEIGHBOUR),
            G_MAJOR.id to (C_MAJOR to Kind.NEIGHBOUR),
            D_MAJOR.id to (D_MINOR to Kind.MINOR_MAJOR),
            A_MAJOR.id to (A_MINOR to Kind.MINOR_MAJOR),
            E_MAJOR.id to (E_MINOR to Kind.MINOR_MAJOR),
            E_SEVEN.id to (E_MAJOR to Kind.SEVENTH),
            A_SEVEN.id to (A_MAJOR to Kind.SEVENTH),
            D_SEVEN.id to (D_MAJOR to Kind.SEVENTH),
            G_SEVEN.id to (G_MAJOR to Kind.SEVENTH),
            B_SEVEN.id to (E_MAJOR to Kind.NEIGHBOUR),
        )
    }

    /** The first part of the ids: "em" for Mi menor, as its variations were named first (their records stay). */
    private fun prefix(chord: Chord) = if (chord.id == ChordCatalog.E_MINOR.id) "em" else chord.id

    /** The four variations of [chord], easiest first; three when it has no partner. */
    fun forChord(chord: Chord): List<Variation> {
        val p = prefix(chord)
        val pair = partners[chord.id]?.let { (other, kind) ->
            val id = if (chord.id == ChordCatalog.E_MINOR.id) "em_e" else "${p}_pair"
            Variation(kind, ChordTrack(id, listOf(chord, chord, other, other, chord, chord, other, chord)), chord, other)
        }
        return listOfNotNull(
            Variation(Kind.LONG, ChordTrack("${p}_long", List(8) { chord }, strumBeats = listOf(0)), chord),
            Variation(Kind.HALF, ChordTrack("${p}_half", List(6) { chord }, strumBeats = listOf(0, 2)), chord),
            Variation(Kind.WALTZ, ChordTrack("${p}_waltz", List(6) { chord }, beatsPerBar = 3), chord),
            pair,
        )
    }

    /** Every variation, lesson by lesson, in the order of [ChordLessonCatalog]. */
    val all: List<Variation> by lazy { ChordLessonCatalog.all.flatMap { forChord(it.chord) } }

    fun byTrackId(id: String): Variation? = all.firstOrNull { it.track.id == id }

    /**
     * How many of [chord]'s variations have at least one star (shown under each chord of the picker
     * since 2026-12-18, so the student sees which chords still have variations to play).
     */
    fun starred(chord: Chord, bests: Map<String, Int>): Int =
        forChord(chord).count { (bests[PlayAlongCatalog.trackSongId(it.track)] ?: 0) >= XpRules.ONE_STAR_PERCENT }

    /**
     * The chord whose variations to show first (2026-12-18): the first chord of the lessons, in their order,
     * with a variation still without a star; the first chord once every variation has one.
     */
    fun chordToPlay(bests: Map<String, Int>): Chord {
        val chords = ChordLessonCatalog.all.map { it.chord }
        return chords.firstOrNull { starred(it, bests) < forChord(it).size } ?: chords.first()
    }
}
