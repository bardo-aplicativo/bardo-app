package app.bardo.tutoring.lesson

import app.bardo.tutoring.lesson.PlayAlongCatalog.MelodyCheer
import kotlin.test.Test
import kotlin.test.assertEquals

class MelodyCheerTest {
    private val twinkle = PlayAlongCatalog.TWINKLE
    private val ode = PlayAlongCatalog.ODE_TO_JOY

    @Test
    fun startsWithTheFirstMelody() {
        assertEquals(MelodyCheer.Start(twinkle), PlayAlongCatalog.melodyCheer(emptyMap()))
    }

    @Test
    fun pointsToTheFirstMelodyWithoutAStarAtAnySpeed() {
        assertEquals(MelodyCheer.EarnStar(twinkle), PlayAlongCatalog.melodyCheer(mapOf("melody-twinkle-60" to 30)))
        val twinkleStarred = mapOf("melody-twinkle-60" to 30, "melody-twinkle-45" to 70)
        assertEquals(MelodyCheer.EarnStar(ode), PlayAlongCatalog.melodyCheer(twinkleStarred))
    }

    @Test
    fun thenAsksForThreeStarsThenCelebrates() {
        val both = mapOf("melody-twinkle-45" to 100, "melody-ode_to_joy-60" to 80)
        assertEquals(MelodyCheer.GoForThree(ode), PlayAlongCatalog.melodyCheer(both))
        val all = mapOf("melody-twinkle-45" to 100, "melody-ode_to_joy-80" to 100)
        assertEquals(MelodyCheer.AllDone, PlayAlongCatalog.melodyCheer(all))
    }
}
