package app.bardo.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChordTest {

    @Test
    fun `every catalog chord has 6 strings ordered from 6th to 1st`() {
        for (chord in ChordCatalog.all) {
            assertEquals(6, chord.strings.size)
            assertEquals(listOf(6, 5, 4, 3, 2, 1), chord.strings.map { it.string.number })
        }
    }

    @Test
    fun `catalog ids are unique and searchable`() {
        assertEquals(ChordCatalog.all.size, ChordCatalog.all.map { it.id }.toSet().size)
        assertNotNull(ChordCatalog.byId("a_minor"))
    }

    @Test
    fun `A minor skips the 6th string and plays the rest in order`() {
        val am = ChordCatalog.A_MINOR
        assertTrue(am.strings[0] is StringTarget.Muted)
        assertEquals(listOf(5, 4, 3, 2, 1), am.playOrder.map { it.string.number })
        assertEquals(listOf(0, 2, 2, 1, 0), am.playOrder.map { it.fret })
        assertEquals(listOf(null, 2, 3, 1, null), am.playOrder.map { it.finger })
    }

    @Test
    fun `expected notes of C major`() {
        // C3, E3, G3, C4, E4
        val expected = listOf(130.81, 164.81, 196.00, 261.63, 329.63)
        val actual = ChordCatalog.C_MAJOR.playOrder.map { it.expectedFrequencyHz }
        expected.zip(actual).forEach { (e, a) -> assertEquals(e, a, 0.01) }
    }

    @Test(expected = IllegalArgumentException::class)
    fun `fretted string without finger is rejected`() {
        StringTarget.Play(GuitarString.FIFTH, fret = 3, finger = null)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `tab with wrong length is rejected`() {
        Chord.fromTab("bad", "?", frets = "x3201", fingers = "x3201")
    }
}
