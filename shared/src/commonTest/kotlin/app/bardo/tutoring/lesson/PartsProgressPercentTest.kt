package app.bardo.tutoring.lesson

import kotlin.test.Test
import kotlin.test.assertEquals

/** The arc of "Lição Concluída!" after the change from Math.round to roundToInt: 0, 33, 67 and 100. */
class PartsProgressPercentTest {

    @Test
    fun eachStarIsAThirdRounded() {
        var progress = PartsProgress()
        val seen = mutableListOf(progress.percent)
        PartsTutorial.entries.forEach { t ->
            progress = progress.withWatched(t).withExerciseDone(t)
            seen += progress.percent
        }
        assertEquals(listOf(0, 33, 67, 100), seen)
    }
}
