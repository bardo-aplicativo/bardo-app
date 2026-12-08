package app.bardo.domain

/**
 * A chord described string by string (CLAUDE.md, section 3).
 *
 * [strings] always has 6 entries, ordered from the 6th string to the 1st.
 * In the BKT the skill is the whole chord: one mastery value per [id].
 */
data class Chord(
    val id: String,
    val symbol: String,
    val strings: List<StringTarget>,
) {
    init {
        require(strings.size == GuitarString.entries.size) { "a chord needs exactly 6 strings" }
        strings.forEachIndexed { index, target ->
            require(target.string == GuitarString.entries[index]) {
                "strings must be ordered from the 6th to the 1st"
            }
        }
        require(strings.any { it is StringTarget.Play }) { "a chord needs at least one string to play" }
    }

    /** Strings the student plays, in playing order (6th to 1st), skipping the muted ones. */
    val playOrder: List<StringTarget.Play> get() = strings.filterIsInstance<StringTarget.Play>()

    companion object {
        /**
         * Builds a chord from guitar tab notation, 6th string first.
         * [frets]: "x" = muted, "0" = open, "1".."9" = fret. Example: C major = "x32010".
         * [fingers]: same positions; "x" or "0" where no finger is used. Example: "x32010".
         */
        fun fromTab(id: String, symbol: String, frets: String, fingers: String): Chord {
            require(frets.length == 6 && fingers.length == 6) { "tab must have 6 characters" }
            val targets = GuitarString.entries.mapIndexed { i, string ->
                val fret = frets[i]
                if (fret == 'x' || fret == 'X') {
                    StringTarget.Muted(string)
                } else {
                    val fretNumber = fret.digitToInt()
                    val finger = fingers[i].takeIf { it.isDigit() && it != '0' }?.digitToInt()
                    StringTarget.Play(string, fretNumber, finger)
                }
            }
            return Chord(id, symbol, targets)
        }
    }
}
