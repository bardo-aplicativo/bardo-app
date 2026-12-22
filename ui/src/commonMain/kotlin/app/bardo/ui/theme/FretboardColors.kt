package app.bardo.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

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

    /** Dark text on the light result colours (orange, teal, yellow), for 4.5:1 contrast (WCAG 1.4.3). */
    val onLight: Color = BardoBlack

    // The neck that scrolls sideways ("Tocar junto"), made from the same palette.
    /** The lit top of the wood and the shade at its bottom. */
    val woodLight: Color = lerp(BardoFretboardWood, BardoWhite, 0.12f)
    val woodDark: Color = lerp(BardoFretboardWood, BardoBlack, 0.35f)
    /** The edge of the neck (binding). */
    val binding: Color = lerp(BardoFretboardWood, BardoBlack, 0.6f)
    /** The strings, a little warmer than the fret wires. */
    val string: Color = BardoStringCream
    /** The shade under a string or a card. */
    val shadow: Color = BardoBlack.copy(alpha = 0.28f)
    /** The part of the neck that already passed the line. */
    val passed: Color = BardoTealDeepest.copy(alpha = 0.45f)
    /** The glow around the yellow line. */
    val glow: Color = BardoYellow.copy(alpha = 0.28f)
}
