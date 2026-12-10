package app.bardo.tutoring.lesson

import app.bardo.tutoring.practice.PracticeStringState
import org.junit.Assert.assertEquals
import org.junit.Test

/** The slow demonstration of Mi menor: the fingers, then the strings from the 6th to the 1st. */
class ChordDemoTest {

    // Mi menor as the practice shows it (ChordCatalog.E_MINOR: frets 022000, fingers 023000).
    private val eMinor = listOf(
        PracticeStringState(6, 0, null, "Mi"),
        PracticeStringState(5, 2, 2, "Si"),
        PracticeStringState(4, 2, 3, "Mi"),
        PracticeStringState(3, 0, null, "Sol"),
        PracticeStringState(2, 0, null, "Si"),
        PracticeStringState(1, 0, null, "Mi"),
    )

    @Test
    fun `finger 2 then finger 3, then the six strings from the 6th`() {
        val steps = ChordDemo.steps(eMinor)
        assertEquals(
            listOf(
                ChordDemo.Step.PlaceFinger(index = 1, stringNumber = 5, fret = 2, finger = 2),
                ChordDemo.Step.PlaceFinger(index = 2, stringNumber = 4, fret = 2, finger = 3),
            ),
            steps.take(2),
        )
        assertEquals(listOf(6, 5, 4, 3, 2, 1), steps.drop(2).map { (it as ChordDemo.Step.PlayString).stringNumber })
        assertEquals(listOf("Mi", "Si", "Mi", "Sol", "Si", "Mi"), steps.drop(2).map { (it as ChordDemo.Step.PlayString).noteName })
    }

    @Test
    fun `the fingers stay down once they were shown`() {
        val steps = ChordDemo.steps(eMinor)
        assertEquals(emptySet<Int>(), ChordDemo.fingersDown(steps, -1))
        assertEquals(setOf(1), ChordDemo.fingersDown(steps, 0))
        assertEquals(setOf(1, 2), ChordDemo.fingersDown(steps, 1))
        assertEquals(setOf(1, 2), ChordDemo.fingersDown(steps, steps.lastIndex))
    }

    @Test
    fun `slow enough to follow with the guitar`() {
        assert(ChordDemo.STEP_MILLIS >= 2_000L)
    }
}
