package app.bardo.ui.practice

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalResources
import app.bardo.R
import app.bardo.tutoring.practice.PracticeStringState

/**
 * "Coloque o dedo 2 na corda 5, casa 2 e o dedo 3 na corda 4, casa 2." (Figma "Lição-pratica"),
 * built from the practice strings, in the order of the finger numbers.
 */
@Composable
fun fingerInstruction(strings: List<PracticeStringState>): String {
    val res = LocalResources.current
    val items = strings.filter { !it.isOpen && it.finger != null }.sortedBy { it.finger }
        .map { res.getString(R.string.practice_place_finger_item, it.finger!!, it.stringNumber, it.fret) }
    return res.getString(R.string.practice_place_fingers, items.joinToString(res.getString(R.string.practice_and)))
}
