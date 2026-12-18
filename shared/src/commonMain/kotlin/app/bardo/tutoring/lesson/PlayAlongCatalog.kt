package app.bardo.tutoring.lesson

import app.bardo.tutoring.gamification.PracticeEvent
import app.bardo.tutoring.gamification.XpRules

import app.bardo.domain.ChordCatalog
import app.bardo.domain.GuitarString
import app.bardo.domain.StringTarget
import app.bardo.tutoring.rhythm.ChordTrack
import app.bardo.tutoring.rhythm.MelodyTrack
import app.bardo.tutoring.rhythm.MelodyTrack.MelodyNote

/**
 * The play-along lessons that change chords, scrolling sideways (decided on 2026-12-15): one strum down
 * on every beat, two bars of each chord. Each chord of a track gets its own attempt in the BKT
 * (CLAUDE.md, section 5).
 *
 * **Provisional:** plain exercises with the chords of the lessons, until the team chooses songs;
 * change only here.
 */
object PlayAlongCatalog {
    val E_MINOR_A_MINOR = ChordTrack("em_am", with(ChordCatalog) { listOf(E_MINOR, E_MINOR, A_MINOR, A_MINOR, E_MINOR, E_MINOR, A_MINOR, E_MINOR) })
    val C_G_SEVEN = ChordTrack("c_g7", with(ChordCatalog) { listOf(C_MAJOR, C_MAJOR, G_SEVEN, G_SEVEN, C_MAJOR, C_MAJOR, G_SEVEN, C_MAJOR) })
    val G_C_D = ChordTrack("g_c_d", with(ChordCatalog) { listOf(G_MAJOR, G_MAJOR, C_MAJOR, C_MAJOR, D_MAJOR, D_MAJOR, G_MAJOR, G_MAJOR) })
    val A_D_E = ChordTrack("a_d_e", with(ChordCatalog) { listOf(A_MAJOR, A_MAJOR, D_MAJOR, D_MAJOR, E_MAJOR, E_MAJOR, A_MAJOR, A_MAJOR) })

    val chordTracks: List<ChordTrack> = listOf(E_MINOR_A_MINOR, C_G_SEVEN, G_C_D, A_D_E)

    /**
     * Four variations of the Mi menor play-along (asked by the team on 2026-12-18: "a aula do side
     * scroll pode ter infinitas possibilidades"), from the easiest: one long strum per bar, two strums
     * per bar (beats 1 and 3), a waltz in 3 and Mi menor against Mi maior (one finger apart). Same tempo
     * and same rule as every chord track: one attempt per chord, 80% of its strums right and in time
     * (CLAUDE.md, section 5). **Provisional:** change only here.
     */
    val E_MINOR_LONG = ChordTrack("em_long", List(8) { ChordCatalog.E_MINOR }, strumBeats = listOf(0))
    val E_MINOR_HALF = ChordTrack("em_half", List(6) { ChordCatalog.E_MINOR }, strumBeats = listOf(0, 2))
    val E_MINOR_WALTZ = ChordTrack("em_waltz", List(6) { ChordCatalog.E_MINOR }, beatsPerBar = 3)
    val E_MINOR_E_MAJOR = ChordTrack("em_e", with(ChordCatalog) { listOf(E_MINOR, E_MINOR, E_MAJOR, E_MAJOR, E_MINOR, E_MINOR, E_MAJOR, E_MINOR) })

    val eMinorVariations: List<ChordTrack> = listOf(E_MINOR_LONG, E_MINOR_HALF, E_MINOR_WALTZ, E_MINOR_E_MAJOR)

    fun chordTrack(id: String): ChordTrack? = (chordTracks + eMinorVariations).firstOrNull { it.id == id }

    /** Whether [track] is one of the variations of a lesson, named by itself and not by its chords. */
    fun isVariation(track: ChordTrack): Boolean = eMinorVariations.any { it.id == track.id }

    /**
     * The record key of a chord track: its chords ("chords-Em-Am"), or, for a variation, its own id, so
     * the Mi menor variations do not share one record ("variation-em_long").
     */
    fun trackSongId(track: ChordTrack): String =
        if (isVariation(track)) "variation-${track.id}" else PracticeEvent.chordSongId(track.chords.map { it.symbol })

    // The notes of the melodies, in the first position (frets 0 to 3), on the 5th, 4th and 3rd strings.
    private val C3 = StringTarget.Play(GuitarString.FIFTH, 3, 3)
    private val D3 = StringTarget.Play(GuitarString.FOURTH, 0, null)
    private val E3 = StringTarget.Play(GuitarString.FOURTH, 2, 2)
    private val F3 = StringTarget.Play(GuitarString.FOURTH, 3, 3)
    private val G3 = StringTarget.Play(GuitarString.THIRD, 0, null)
    private val A3 = StringTarget.Play(GuitarString.THIRD, 2, 2)

    /** Each note with how many beats it lasts. */
    private fun notes(vararg n: Pair<StringTarget.Play, Int>) = n.map { (t, beats) -> MelodyNote(t, beats.toDouble()) }
    private infix fun StringTarget.Play.x(beats: Int) = this to beats

    /**
     * Melodies that play along (decided on 2026-12-15): one note at a time, evaluated but **outside the
     * BKT**. Both are in the public domain. **Provisional:** until the team chooses songs; change only here.
     */
    val ODE_TO_JOY = MelodyTrack(
        "ode_to_joy",
        notes(
            E3 x 1, E3 x 1, F3 x 1, G3 x 1, G3 x 1, F3 x 1, E3 x 1, D3 x 1,
            C3 x 1, C3 x 1, D3 x 1, E3 x 1, E3 x 1, D3 x 1, D3 x 2,
            E3 x 1, E3 x 1, F3 x 1, G3 x 1, G3 x 1, F3 x 1, E3 x 1, D3 x 1,
            C3 x 1, C3 x 1, D3 x 1, E3 x 1, D3 x 1, C3 x 1, C3 x 2,
        ),
    )
    val TWINKLE = MelodyTrack(
        "twinkle",
        notes(
            C3 x 1, C3 x 1, G3 x 1, G3 x 1, A3 x 1, A3 x 1, G3 x 2,
            F3 x 1, F3 x 1, E3 x 1, E3 x 1, D3 x 1, D3 x 1, C3 x 2,
            G3 x 1, G3 x 1, F3 x 1, F3 x 1, E3 x 1, E3 x 1, D3 x 2,
            G3 x 1, G3 x 1, F3 x 1, F3 x 1, E3 x 1, E3 x 1, D3 x 2,
            C3 x 1, C3 x 1, G3 x 1, G3 x 1, A3 x 1, A3 x 1, G3 x 2,
            F3 x 1, F3 x 1, E3 x 1, E3 x 1, D3 x 1, D3 x 1, C3 x 2,
        ),
    )

    val melodies: List<MelodyTrack> = listOf(TWINKLE, ODE_TO_JOY)

    /** The best score of the melody [melodyId] at any speed, from [bests] (record key "melody-<id>-<tempo>"). */
    fun melodyBest(bests: Map<String, Int>, melodyId: String): Int? =
        bests.filterKeys { it.startsWith("melody-$melodyId-") }.values.maxOrNull()

    /** Every song of the play-along list, melodies and chord tracks (the total on the Home card). */
    val songCount: Int get() = melodies.size + eMinorVariations.size + chordTracks.size

    /**
     * How many songs have at least one star in [bests] ([XpRules.ONE_STAR_PERCENT], any speed): the
     * number on the Home card "Músicas infantis" (since 2026-12-17). Not the BKT.
     */
    fun songsWithAStar(bests: Map<String, Int>): Int =
        melodies.count { (melodyBest(bests, it.id) ?: 0) >= XpRules.ONE_STAR_PERCENT } +
            (eMinorVariations + chordTracks).count { (bests[trackSongId(it)] ?: 0) >= XpRules.ONE_STAR_PERCENT }

    /** Every song, in the order of the list: the melodies, the Mi menor variations, then the chord tracks. */
    val songs: List<PlayAlongSong>
        get() = melodies.map { PlayAlongSong.Melody(it) } + (eMinorVariations + chordTracks).map { PlayAlongSong.Chords(it) }

    /**
     * The song after [id] in the list, for "Próxima música" at the end of a pass (since 2026-12-17:
     * the student plays on without going back to the list); null after the last one.
     */
    fun songAfter(id: String): PlayAlongSong? {
        val all = songs
        val i = all.indexOfFirst { it.id == id }
        return if (i < 0) null else all.getOrNull(i + 1)
    }

    fun melody(id: String): MelodyTrack? = melodies.firstOrNull { it.id == id }
}
