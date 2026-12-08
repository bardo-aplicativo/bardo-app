package app.bardo.ui.theme

// COPY of the Android file, like Color.kt in this folder (CLAUDE.md, section 17).

import androidx.compose.ui.graphics.Color

/**
 * Colours of the tuner illustration (Figma "Afinador"). Not Material roles: they belong to the
 * drawing of the guitar head and to the needle, so they live here, next to the palette (Color.kt).
 */
object TunerColors {
    val stringIdle: Color = BardoStringCream
    val pegIdle: Color = BardoPegYellow
    /** The string and peg being tuned: the Bardo teal. */
    val selected: Color = BardoTeal
    val letterIdle: Color = BardoBlack
    val letterSelected: Color = BardoLightGray
    /** The needle while the string is off ("Subir"/"Descer a afinação"). */
    val needleOff: Color = BardoYellow
    val needleTuned: Color = BardoTunedOrange
}
