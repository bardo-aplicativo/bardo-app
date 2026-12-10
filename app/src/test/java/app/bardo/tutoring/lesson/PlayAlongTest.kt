package app.bardo.tutoring.lesson

import app.bardo.tutoring.lesson.PlayAlong.Round
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The slow beat of "Tocar junto", in three rounds: one bar to get ready, then a strum on every beat. */
class PlayAlongTest {

    @Test
    fun `one and a half seconds per beat at 40 beats per minute`() {
        assertEquals(40, PlayAlong.BEATS_PER_MINUTE)
        assertEquals(1_500L, PlayAlong.BEAT_MILLIS)
    }

    @Test
    fun `listen, then play with the sound, then on your own`() {
        assertEquals(listOf(Round.LISTEN, Round.WITH_SOUND, Round.ON_YOUR_OWN), Round.entries)
        assertEquals(Round.WITH_SOUND, Round.LISTEN.next)
        assertEquals(Round.ON_YOUR_OWN, Round.WITH_SOUND.next)
        assertNull(Round.ON_YOUR_OWN.next)
        assertEquals(listOf(1, 2, 3), Round.entries.map { it.number })
    }

    @Test
    fun `the app plays only in the first two rounds, and only the last is evaluated`() {
        assertTrue(Round.LISTEN.withSound && !Round.LISTEN.evaluated)
        assertTrue(Round.WITH_SOUND.withSound && !Round.WITH_SOUND.evaluated)
        assertTrue(!Round.ON_YOUR_OWN.withSound && Round.ON_YOUR_OWN.evaluated)
    }

    @Test
    fun `the evaluated round has 16 strums, as decided for the attempt`() {
        assertEquals(16, Round.ON_YOUR_OWN.strumBeats)
        assertEquals(20, Round.ON_YOUR_OWN.totalBeats)
        assertEquals(8, Round.LISTEN.strumBeats)
        assertEquals(8, Round.WITH_SOUND.strumBeats)
    }

    @Test
    fun `the first bar only counts`() {
        Round.entries.forEach { round ->
            (0 until 4).forEach { i ->
                val beat = PlayAlong.beat(i, round)
                assertTrue(beat.countIn)
                assertFalse(beat.strum)
                assertEquals(i + 1, beat.beatInBar)
                assertEquals(0, beat.bar)
            }
        }
    }

    @Test
    fun `then bars with a strum on every beat`() {
        val playing = (4 until Round.ON_YOUR_OWN.totalBeats).map { PlayAlong.beat(it, Round.ON_YOUR_OWN) }
        assertTrue(playing.all { it.strum })
        assertEquals(listOf(1, 1, 1, 1, 2, 2, 2, 2, 3, 3, 3, 3, 4, 4, 4, 4), playing.map { it.bar })
        assertEquals(listOf(1, 2, 3, 4), playing.take(4).map { it.beatInBar })
    }

    @Test
    fun `the strums come on the beats after the bar to get ready`() {
        assertEquals(listOf(6.0, 7.5, 9.0, 10.5, 12.0, 13.5, 15.0, 16.5), PlayAlong.strumSeconds(Round.LISTEN))
        assertEquals(listOf(0.0, 1.5, 3.0, 4.5), PlayAlong.countInSeconds())
    }

    @Test(expected = IllegalArgumentException::class)
    fun `there is no beat after the end`() {
        PlayAlong.beat(Round.ON_YOUR_OWN.totalBeats, Round.ON_YOUR_OWN)
    }
}
