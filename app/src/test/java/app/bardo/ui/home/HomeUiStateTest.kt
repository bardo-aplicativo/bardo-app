package app.bardo.ui.home

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeUiStateTest {

    @Test
    fun `the Home opens with the menu closed`() {
        assertFalse(HomeUiState(userName = "bardo_o_pombo67").menuOpen)
    }

    @Test
    fun `the three lines open the menu and, tapped again, close it`() {
        val open = HomeUiState().toggleMenu()
        assertTrue(open.menuOpen)
        assertFalse(open.toggleMenu().menuOpen)
    }

    @Test
    fun `tapping outside closes the menu, and does nothing when it is closed`() {
        assertFalse(HomeUiState(menuOpen = true).closeMenu().menuOpen)
        assertEquals(HomeUiState(), HomeUiState().closeMenu())
    }

    @Test
    fun `Sair closes the menu and signals the way out once it is done`() {
        val running = HomeUiState(menuOpen = true).startSignOut()
        assertTrue(running.signingOut)
        assertFalse(running.signedOut)

        val done = running.finishSignOut()
        assertFalse(done.signingOut)
        assertTrue(done.signedOut)
        assertFalse(done.menuOpen)
    }

    @Test
    fun `a second tap on Sair while it runs changes nothing`() {
        val running = HomeUiState(menuOpen = true).startSignOut()
        assertSame(running, running.startSignOut())
    }
}
