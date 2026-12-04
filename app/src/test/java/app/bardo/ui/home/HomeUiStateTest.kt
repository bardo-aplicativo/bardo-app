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

    @Test
    fun `Excluir conta closes the menu and asks first`() {
        val asking = HomeUiState(menuOpen = true).askDelete()
        assertFalse(asking.menuOpen)
        assertTrue(asking.confirmingDelete)
        assertFalse(asking.cancelDelete().confirmingDelete)
    }

    @Test
    fun `deleting runs once and then signals the way out`() {
        val running = HomeUiState().askDelete().startDelete()
        assertTrue(running.deleting)
        assertFalse(running.confirmingDelete)
        assertSame(running, running.startDelete())
        assertTrue(running.finishDelete(deleted = true).accountDeleted)
    }

    @Test
    fun `a failed deletion keeps the student on the Home with a message`() {
        val failed = HomeUiState().askDelete().startDelete().finishDelete(deleted = false)
        assertFalse(failed.accountDeleted)
        assertTrue(failed.deleteFailed)
        assertFalse(failed.deleting)
    }
}
