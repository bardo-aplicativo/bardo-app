package app.bardo.ui.home

/**
 * What the Home shows.
 *
 * @property userName the name of the account that signed in on this phone ("Olá, <nome>!"); null
 *   only if the phone lost it, and then the screen shows a default name.
 * @property menuOpen true while the hamburger menu is on screen.
 * @property signingOut true while "Sair" talks to the server: a second tap does nothing.
 * @property signedOut one-time signal: the account was signed out, go to "Bem vindo de volta".
 */
data class HomeUiState(
    val userName: String? = null,
    val menuOpen: Boolean = false,
    val signingOut: Boolean = false,
    val signedOut: Boolean = false,
) {
    /** The three lines: open the menu if it is closed, close it if it is open. */
    fun toggleMenu() = copy(menuOpen = !menuOpen)

    /** Tap outside the menu, or the phone's Back button. */
    fun closeMenu() = copy(menuOpen = false)

    /** "Sair" was tapped. Returns the same state if a sign-out is already running. */
    fun startSignOut() = if (signingOut) this else copy(signingOut = true)

    /** The session ended: the menu closes and the app leaves the Home. */
    fun finishSignOut() = copy(signingOut = false, signedOut = true, menuOpen = false)
}
