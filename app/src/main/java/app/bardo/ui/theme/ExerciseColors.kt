package app.bardo.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * Colours of the exercise answers (Figma "fluxo exercícios", nodes 843:1016 and 843:1144). Read from
 * Figma, PROVISIONAL like the rest of the palette (CLAUDE.md, section 6).
 */
object ExerciseColors {
    /** The right answer, once tapped. */
    val right: Color = Color(0xFFC9FF5C)
    val onRight: Color = Color(0xFF486807)

    /** A wrong answer, once tapped. */
    val wrong: Color = BardoTunedOrange
    val onWrong: Color = Color(0xFF6F0006)
}
