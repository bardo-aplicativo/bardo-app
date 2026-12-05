package app.bardo.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * Colours of the lesson 3 fretboard (Figma "Lição-video", node 824:548). Not Material roles: they
 * belong to the drawing of the neck, so they live here, next to the palette (Color.kt).
 */
object FretboardColors {
    val wood: Color = BardoFretboardWood
    val wire: Color = BardoFretWire
    /** The circles on the right of the neck: "toque esta corda". */
    val toPlay: Color = BardoTunedOrange
    /** The string to play now. */
    val current: Color = BardoYellow
    /** A string that came out right. */
    val correct: Color = BardoTeal
    /** "Quase": close to the note. */
    val almost: Color = BardoYellow
    /** Muted, another note or the open string where a finger was needed. */
    val wrong: Color = BardoErrorRed
    /** The finger dots ("2", "3") and the chord name ("Em"). */
    val finger: Color = BardoTeal
    val fingerBorder: Color = BardoTealDeepest
    val onFinger: Color = BardoWhite
}
