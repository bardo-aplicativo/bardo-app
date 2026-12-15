package app.bardo.ui.practice

import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import app.bardo.domain.Chord
import app.bardo.tutoring.practice.PracticeStringState
import app.bardo.ui.resources.*

/** The chord's name in Portuguese ("Lá menor"), from strings.xml. */
val Chord.nameRes: StringResource
    get() = when (id) {
        "a_minor" -> Res.string.chord_name_a_minor
        "d_minor" -> Res.string.chord_name_d_minor
        "c_major" -> Res.string.chord_name_c_major
        "g_major" -> Res.string.chord_name_g_major
        "d_major" -> Res.string.chord_name_d_major
        "a_major" -> Res.string.chord_name_a_major
        "e_major" -> Res.string.chord_name_e_major
        "e_seven" -> Res.string.chord_name_e_seven
        "a_seven" -> Res.string.chord_name_a_seven
        "d_seven" -> Res.string.chord_name_d_seven
        "g_seven" -> Res.string.chord_name_g_seven
        "b_seven" -> Res.string.chord_name_b_seven
        else -> Res.string.chord_name_e_minor
    }

@Composable
fun chordName(chord: Chord): String = stringResource(chord.nameRes)

/**
 * A note name for a sentence or the screen reader: "Fá#" becomes "Fá sustenido". The fonts of the
 * app have no ♯, so short labels on screen keep "#".
 */
@Composable
fun spokenNoteName(noteName: String): String =
    if (noteName.endsWith("#")) stringResource(Res.string.practice_note_sharp, noteName.dropLast(1)) else noteName

/**
 * "Não toque a 6ª corda." for the strings of the chord that must not sound ("X"), found as the
 * strings missing from [strings]; null when all six sound.
 */
@Composable
fun mutedStringsInstruction(strings: List<PracticeStringState>): String? {
    val muted = (6 downTo 1).filter { n -> strings.none { it.stringNumber == n } }
    val which = when (muted.size) {
        0 -> return null
        1 -> stringResource(Res.string.practice_dont_play_one, muted[0])
        else -> stringResource(Res.string.practice_dont_play_two, muted[0], muted[1])
    }
    return stringResource(Res.string.practice_dont_play, which)
}
