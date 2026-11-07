package app.bardo.domain

/**
 * Chords available in the app. Starts small on purpose: the lesson order and prerequisites
 * belong to Tutoring and are still pending (CLAUDE.md, section 5).
 */
object ChordCatalog {
    val E_MINOR = Chord.fromTab(id = "e_minor", symbol = "Em", frets = "022000", fingers = "023000")
    val A_MINOR = Chord.fromTab(id = "a_minor", symbol = "Am", frets = "x02210", fingers = "x02310")
    val C_MAJOR = Chord.fromTab(id = "c_major", symbol = "C", frets = "x32010", fingers = "x32010")

    val all: List<Chord> = listOf(E_MINOR, A_MINOR, C_MAJOR)

    fun byId(id: String): Chord? = all.firstOrNull { it.id == id }
}
