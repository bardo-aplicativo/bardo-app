package app.bardo.domain

/**
 * Chords available in the app. Mi menor was the only one of the November slice (CLAUDE.md, section 11);
 * since 2026-12-15 the open chords of the minor, major and seventh lessons are here too
 * ([app.bardo.tutoring.lesson.ChordLessonCatalog] decides which lesson uses which). No barre chords
 * yet: the string by string check was never tried with a barre.
 *
 * Frets and fingers in tab notation, 6th string first ([Chord.fromTab]).
 */
object ChordCatalog {
    // Minor
    val E_MINOR = Chord.fromTab(id = "e_minor", symbol = "Em", frets = "022000", fingers = "023000")
    val A_MINOR = Chord.fromTab(id = "a_minor", symbol = "Am", frets = "x02210", fingers = "x02310")
    val D_MINOR = Chord.fromTab(id = "d_minor", symbol = "Dm", frets = "xx0231", fingers = "xx0231")

    // Major
    val C_MAJOR = Chord.fromTab(id = "c_major", symbol = "C", frets = "x32010", fingers = "x32010")
    val G_MAJOR = Chord.fromTab(id = "g_major", symbol = "G", frets = "320003", fingers = "210003")
    val D_MAJOR = Chord.fromTab(id = "d_major", symbol = "D", frets = "xx0232", fingers = "xx0132")
    val A_MAJOR = Chord.fromTab(id = "a_major", symbol = "A", frets = "x02220", fingers = "x01230")
    val E_MAJOR = Chord.fromTab(id = "e_major", symbol = "E", frets = "022100", fingers = "023100")

    // Seventh
    val E_SEVEN = Chord.fromTab(id = "e_seven", symbol = "E7", frets = "020100", fingers = "020100")
    val A_SEVEN = Chord.fromTab(id = "a_seven", symbol = "A7", frets = "x02020", fingers = "x02030")
    val D_SEVEN = Chord.fromTab(id = "d_seven", symbol = "D7", frets = "xx0212", fingers = "xx0213")
    val G_SEVEN = Chord.fromTab(id = "g_seven", symbol = "G7", frets = "320001", fingers = "320001")
    val B_SEVEN = Chord.fromTab(id = "b_seven", symbol = "B7", frets = "x21202", fingers = "x21304")

    val all: List<Chord> = listOf(
        E_MINOR, A_MINOR, D_MINOR,
        C_MAJOR, G_MAJOR, D_MAJOR, A_MAJOR, E_MAJOR,
        E_SEVEN, A_SEVEN, D_SEVEN, G_SEVEN, B_SEVEN,
    )

    fun byId(id: String): Chord? = all.firstOrNull { it.id == id }
}
