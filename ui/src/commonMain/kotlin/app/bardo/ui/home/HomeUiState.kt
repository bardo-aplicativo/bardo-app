package app.bardo.ui.home

import app.bardo.tutoring.gamification.RewardUseCase
import app.bardo.tutoring.lesson.ChordFamily
import app.bardo.tutoring.lesson.PartsProgress

/**
 * What the Home shows.
 *
 * @property userName the name of the account that signed in on this phone ("Olá, <nome>!"); null
 *   only if the phone lost it, and then the screen shows a default name.
 * @property menuOpen true while the hamburger menu is on screen.
 * @property signingOut true while "Sair" talks to the server: a second tap does nothing.
 * @property signedOut one-time signal: the account was signed out, go to "Bem vindo de volta".
 * @property confirmingDelete the TEMPORARY "Excluir conta" asks "Tem certeza?".
 * @property deleting true while the account is being deleted: a second tap does nothing.
 * @property accountDeleted one-time signal: the account is gone, go back to the start of sign-up.
 * @property deleteFailed one-time signal: the server could not delete it (no internet?).
 * @property parts the student's "Partes do violão": its stars, and whether Módulos 2 and 3 are open.
 */
data class HomeUiState(
    val userName: String? = null,
    val menuOpen: Boolean = false,
    val signingOut: Boolean = false,
    val signedOut: Boolean = false,
    val confirmingDelete: Boolean = false,
    val deleting: Boolean = false,
    val accountDeleted: Boolean = false,
    val deleteFailed: Boolean = false,
    val parts: PartsProgress = PartsProgress(),
    /** Points, level, days in a row and achievements (gamification, 2026-12-16); null until read. */
    val practice: RewardUseCase.Summary? = null,
    /** How many chords of each Home card the student has at "Domina" (since 2026-12-17); empty until read. */
    val chordsMastered: Map<ChordFamily, Int> = emptyMap(),
    /** How many play-along songs have at least one star (since 2026-12-17); null until read. */
    val songsWithAStar: Int? = null,
    /** The song of the path to play next, the first still without a star (since 2026-12-18); null when none or unread. */
    val nextPathSong: String? = null,
) {
    /** The three lines: open the menu if it is closed, close it if it is open. */
    fun toggleMenu() = copy(menuOpen = !menuOpen)

    /** Tap outside the menu, or the phone's Back button. */
    fun closeMenu() = copy(menuOpen = false)

    /** "Sair" was tapped. Returns the same state if a sign-out is already running. */
    fun startSignOut() = if (signingOut) this else copy(signingOut = true)

    /** The session ended: the menu closes and the app leaves the Home. */
    fun finishSignOut() = copy(signingOut = false, signedOut = true, menuOpen = false)

    /** TEMPORARY "Excluir conta": the menu closes and "Tem certeza?" opens. */
    fun askDelete() = copy(menuOpen = false, confirmingDelete = true)

    fun cancelDelete() = copy(confirmingDelete = false)

    /** "Excluir" in "Tem certeza?". Returns the same state if a deletion is already running. */
    fun startDelete() = if (deleting) this else copy(confirmingDelete = false, deleting = true)

    fun finishDelete(deleted: Boolean) = copy(deleting = false, accountDeleted = deleted, deleteFailed = !deleted)
}
