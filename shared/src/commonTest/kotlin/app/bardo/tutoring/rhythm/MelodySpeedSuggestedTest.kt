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

    @Test
    fun stepsUpAfterAPassThatEarnedEnoughStars() {
        assertEquals(MelodySpeed.NORMAL, MelodySpeed.stepUp(MelodySpeed.SLOW, 1))
        assertEquals(null, MelodySpeed.stepUp(MelodySpeed.SLOW, 0))
        assertEquals(null, MelodySpeed.stepUp(MelodySpeed.NORMAL, 2))
        assertEquals(MelodySpeed.FAST, MelodySpeed.stepUp(MelodySpeed.NORMAL, 3))
        assertEquals(null, MelodySpeed.stepUp(MelodySpeed.FAST, 3))
    }

    @Test
    fun fastestStarredIsTheQuickestSpeedWithAStar() {
        assertEquals(null, MelodySpeed.fastestStarred(emptyMap(), "twinkle"))
        assertEquals(null, MelodySpeed.fastestStarred(mapOf("melody-twinkle-80" to 49), "twinkle"))
        assertEquals(MelodySpeed.SLOW, MelodySpeed.fastestStarred(mapOf("melody-twinkle-45" to 50), "twinkle"))
        assertEquals(MelodySpeed.FAST, MelodySpeed.fastestStarred(mapOf("melody-twinkle-45" to 100, "melody-twinkle-80" to 60), "twinkle"))
        assertEquals(null, MelodySpeed.fastestStarred(mapOf("melody-ode_to_joy-60" to 100), "twinkle"))
    }
}
