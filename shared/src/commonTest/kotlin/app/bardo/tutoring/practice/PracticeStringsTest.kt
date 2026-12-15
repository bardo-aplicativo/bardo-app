package app.bardo.tutoring.practice

import app.bardo.domain.ChordCatalog
import kotlin.test.Test
import kotlin.test.assertEquals

class PracticeStringsTest {

    @Test
    fun miMenorHasTheSixStringsAsBefore() {
        val strings = PracticeStrings.of(ChordCatalog.E_MINOR)
        assertEquals(listOf(6, 5, 4, 3, 2, 1), strings.map { it.stringNumber })
        assertEquals(listOf("Mi", "Si", "Mi", "Sol", "Si", "Mi"), strings.map { it.noteName })
    }

    @Test
    fun mutedStringsAreLeftOut() {
        assertEquals(listOf(5, 4, 3, 2, 1), PracticeStrings.of(ChordCatalog.A_MINOR).map { it.stringNumber })
        assertEquals(listOf(4, 3, 2, 1), PracticeStrings.of(ChordCatalog.D_MAJOR).map { it.stringNumber })
    }

    @Test
    fun sharpsUseTheHashSign() {
        // Ré maior: the 1st string on the 2nd fret is F#4; the fonts have no ♯.
        assertEquals("Fá#", PracticeStrings.of(ChordCatalog.D_MAJOR).last().noteName)
    }
}
