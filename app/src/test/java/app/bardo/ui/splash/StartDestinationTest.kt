package app.bardo.ui.splash

import app.bardo.account.UserAccount
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Where the app opens. Before 2026-12-03 it always opened on "Bem vindo de volta" once someone had
 * signed in, asking for the password again; now a saved session goes straight to the home screen.
 */
class StartDestinationTest {

    private val known = UserAccount("bardopombo", "bardopombo@gmail.com")

    @Test
    fun `nobody ever signed in here sees the onboarding`() {
        assertEquals(StartDestination.ONBOARDING, StartDestination.decide(null, null) { true })
    }

    @Test
    fun `still signed in goes straight to the home screen`() {
        assertEquals(StartDestination.HOME, StartDestination.decide(known, "bardopombo@gmail.com") { true })
    }

    @Test
    fun `the e-mail matches whatever the capitals`() {
        assertEquals(StartDestination.HOME, StartDestination.decide(known, " BardoPombo@Gmail.com") { true })
    }

    @Test
    fun `after Sair the app asks to sign in again`() {
        assertEquals(StartDestination.WELCOME_BACK, StartDestination.decide(known, null) { true })
    }

    @Test
    fun `a session of another account asks to sign in again`() {
        assertEquals(StartDestination.WELCOME_BACK, StartDestination.decide(known, "outra@gmail.com") { true })
    }

    @Test
    fun `signed in without the questionnaire answered here goes to the questionnaire`() {
        assertEquals(StartDestination.PERSONALIZATION, StartDestination.decide(known, "bardopombo@gmail.com") { false })
    }
}
