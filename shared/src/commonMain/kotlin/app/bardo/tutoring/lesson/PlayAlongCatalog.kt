package app.bardo.tutoring.lesson

import app.bardo.domain.ChordCatalog
import app.bardo.tutoring.rhythm.ChordTrack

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

    fun chordTrack(id: String): ChordTrack? = chordTracks.firstOrNull { it.id == id }
}
