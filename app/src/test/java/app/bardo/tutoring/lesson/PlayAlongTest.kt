package app.bardo.tutoring.lesson

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The slow beat of "Tocar junto": one bar to get ready, then a strum on every beat. */
class PlayAlongTest {

    @Test
    fun `one second per beat at 60 beats per minute`() {
        assertEquals(1_000L, PlayAlong.BEAT_MILLIS)
        assertEquals(20, PlayAlong.TOTAL_BEATS)
    }

    @Test
    fun `the first bar only counts`() {
        (0 until 4).forEach { i ->
            val beat = PlayAlong.beat(i)
            assertTrue(beat.countIn)
            assertFalse(beat.strum)
            assertEquals(i + 1, beat.beatInBar)
            assertEquals(0, beat.bar)
        }
    }

    @Test
    fun `then four bars with a strum on every beat`() {
        val playing = (4 until PlayAlong.TOTAL_BEATS).map(PlayAlong::beat)
        assertTrue(playing.all { it.strum })
        assertEquals(listOf(1, 1, 1, 1, 2, 2, 2, 2, 3, 3, 3, 3, 4, 4, 4, 4), playing.map { it.bar })
        assertEquals(listOf(1, 2, 3, 4), playing.take(4).map { it.beatInBar })
    }

    @Test(expected = IllegalArgumentException::class)
    fun `there is no beat after the end`() {
        PlayAlong.beat(PlayAlong.TOTAL_BEATS)
    }
}
