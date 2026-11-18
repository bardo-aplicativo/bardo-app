package app.bardo.ui.mastery

import app.bardo.tutoring.MasteryLevel

/**
 * What the screen shows about a chord's mastery.
 *
 * @property level null while loading, or when nobody is signed in: then nothing is shown.
 */
data class ChordMasteryUiState(
    val isLoading: Boolean = true,
    val level: MasteryLevel? = null,
)
