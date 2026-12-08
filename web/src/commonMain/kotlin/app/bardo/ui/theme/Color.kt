package app.bardo.ui.theme

// COPY of app/src/main/java/app/bardo/ui/theme/Color.kt for the web version, until the screens move to a
// module shared by Android and the browser (CLAUDE.md, section 17). Change both files together.

import androidx.compose.ui.graphics.Color

// Colours read from the Figma screens (login flow, file "Bardo"). PROVISIONAL: the Identity team has
// not approved the palette yet (CLAUDE.md, section 6). Screens never use these values directly: they
// go through MaterialTheme.colorScheme (see Theme.kt), so swapping the palette touches only this file.

/** Figma "Primária": splash background, links, highlighted text. */
internal val BardoTeal = Color(0xFF00A1A1)

/** Figma "Primária escura": titles and the left panel of the login screens. */
internal val BardoTealDark = Color(0xFF186066)

/** Not named in Figma: the answer buttons of "Personalizando o Bardo" ("Botão Formulário"). */
internal val BardoTealDeepest = Color(0xFF0E4247)

/** Figma "Secundária": main buttons. */
internal val BardoYellow = Color(0xFFFABE0D)

/** Figma "grays/gray-6": text field background. */
internal val BardoInputGray = Color(0xFFF2F2F7)

internal val BardoWhite = Color(0xFFFFFFFF)
internal val BardoBlack = Color(0xFF000000)

/** Not in Figma yet (no error state was designed): Material 3's default error red. */
internal val BardoErrorRed = Color(0xFFB3261E)

/** Not named in Figma: light grey on dark teal (Home module titles and dashed dividers). */
internal val BardoLightGray = Color(0xFFD9D9D9)

/** Not in Figma yet: neutral grey for dividers and placeholders. */
internal val BardoNeutralGray = Color(0xFF8E8E93)

// Tuner illustration (Figma "Afinador", picture of the guitar head). The drawables keep the colours
// that never change; these are the ones the app animates when another string is chosen.

/** Figma tuner: strings that are not being tuned. */
internal val BardoStringCream = Color(0xFFFFEED8)

/** Figma tuner: pegs that are not being tuned. */
internal val BardoPegYellow = Color(0xFFF6B810)

/** Figma tuner: the needle and the box when the string is tuned ("Isso mesmo!"). */
internal val BardoTunedOrange = Color(0xFFFE975C)

// Lesson 3 fretboard (Figma "Lição-video", node 824:548: the neck with Mi menor).

/** Figma lesson: the wood of the neck. */
internal val BardoFretboardWood = Color(0xFF95613A)

/** Figma lesson: the strings and the fret wires on the wood. */
internal val BardoFretWire = Color(0xFFF1ECE4)
