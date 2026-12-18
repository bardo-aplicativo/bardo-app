package app.bardo.tutoring.rhythm

import kotlin.test.Test
import kotlin.test.assertEquals

class MelodySpeedSuggestedTest {
    @Test
    fun slowUntilAStarThenNormalThenFastAfterThreeStarsAtNormal() {
        assertEquals(MelodySpeed.SLOW, MelodySpeed.suggested(emptyMap(), "twinkle"))
        assertEquals(MelodySpeed.SLOW, MelodySpeed.suggested(mapOf("melody-twinkle-45" to 49), "twinkle"))
        assertEquals(MelodySpeed.NORMAL, MelodySpeed.suggested(mapOf("melody-twinkle-45" to 50), "twinkle"))
        assertEquals(MelodySpeed.NORMAL, MelodySpeed.suggested(mapOf("melody-twinkle-60" to 90), "twinkle"))
        assertEquals(MelodySpeed.FAST, MelodySpeed.suggested(mapOf("melody-twinkle-60" to 100), "twinkle"))
    }

    @Test
    fun looksOnlyAtThatMelody() {
        assertEquals(MelodySpeed.SLOW, MelodySpeed.suggested(mapOf("melody-ode_to_joy-60" to 100), "twinkle"))
    }
}
