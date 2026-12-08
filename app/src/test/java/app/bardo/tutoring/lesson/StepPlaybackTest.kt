package app.bardo.tutoring.lesson

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** "Iniciar", "Pausar", "Continuar" and "Repetir" of the parts of the guided lesson that play by themselves. */
class StepPlaybackTest {

    @Test
    fun `before Iniciar nothing is shown and time does not move it`() {
        val p = StepPlayback(3)
        assertEquals(-1, p.index)
        assertFalse(p.playing)
        assertFalse(p.started)
        assertFalse(p.finished)
        assertEquals(p, p.tick())
    }

    @Test
    fun `Iniciar shows the first step and each tick the next one`() {
        var p = StepPlayback(3).play()
        assertEquals(StepPlayback(3, 0, true), p)
        p = p.tick()
        assertEquals(1, p.index)
        assertTrue(p.started)
    }

    @Test
    fun `the last step stays for its time and then it is finished`() {
        var p = StepPlayback(3).play().tick().tick()
        assertEquals(2, p.index)
        assertTrue(p.playing)
        assertFalse(p.finished)
        p = p.tick()
        assertEquals(2, p.index)
        assertFalse(p.playing)
        assertTrue(p.finished)
        assertFalse(p.started)
    }

    @Test
    fun `Pausar keeps the step and Continuar goes on from it`() {
        var p = StepPlayback(4).play().tick().pause()
        assertEquals(1, p.index)
        assertTrue(p.started)
        assertEquals(p, p.tick())
        p = p.play()
        assertEquals(StepPlayback(4, 1, true), p)
    }

    @Test
    fun `Iniciar after the end starts over`() {
        val p = StepPlayback(2).play().tick().tick()
        assertTrue(p.finished)
        assertEquals(StepPlayback(2, 0, true), p.play())
    }

    @Test
    fun `Repetir starts over from anywhere`() {
        assertEquals(StepPlayback(3, 0, true), StepPlayback(3).play().tick().pause().restart())
        assertEquals(StepPlayback(3, 0, true), StepPlayback(3).restart())
    }
}
