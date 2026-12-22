package app.bardo.tutoring.rhythm

import app.bardo.domain.audio.StrumEcho
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Measuring the reference track in the bar to get ready (60 beats per minute: beats at 0, 1, 2 and 3 s; the track checks on 0 and 2). */
class TrackEchoCheckTest {
    private val track = ChordTrack.single(app.bardo.domain.ChordCatalog.E_MINOR)
    private fun check() = TrackEchoCheck(track.countInSeconds, track.soundCheckSeconds, track.strumBeatSeconds.first())

    @Test
    fun `the track plays alone on the 1st and 3rd beats to get ready`() {
        assertEquals(listOf(0.0, 2.0), track.soundCheckSeconds)
    }

    @Test
    fun `the quieter of the two checks is the track and is decided before the first beat`() {
        val check = check()
        assertTrue(check.heard(0.08, StrumEcho(-30.0)))
        assertTrue(check.heard(2.1, StrumEcho(-24.0))) // the student strummed over this one
        assertFalse(check.decideAt(2.5))
        assertTrue(check.decideAt(3.0))
        assertEquals(-30.0, check.echo?.levelDb)
        assertFalse(check.decideAt(3.5), "decided only once")
        assertFalse(check.heard(4.0, StrumEcho(-10.0)), "after the decision, sounds are the student's")
    }

    @Test
    fun `nothing heard with headphones or the volume down is no echo`() {
        val check = check()
        assertTrue(check.decideAt(3.0))
        assertNull(check.echo)
    }

    @Test
    fun `a student playing along on every beat to get ready is not taken for the track`() {
        val check = check()
        listOf(0.05, 1.05, 2.05, 3.05).forEach { check.heard(it, StrumEcho(-20.0)) }
        check.decideAt(3.0)
        assertNull(check.echo)
    }

    @Test
    fun `a soft tick on the other beats does not spoil the measure`() {
        val check = check()
        check.heard(0.05, StrumEcho(-30.0))
        check.heard(1.05, StrumEcho(-55.0))
        check.heard(2.05, StrumEcho(-31.0))
        check.decideAt(3.0)
        assertEquals(-31.0, check.echo?.levelDb)
    }

    @Test
    fun `a track with no bar to get ready has nothing to check`() {
        val bare = ChordTrack(id = "x", bars = listOf(app.bardo.domain.ChordCatalog.E_MINOR), countInBars = 0)
        val check = TrackEchoCheck(bare.countInSeconds, bare.soundCheckSeconds, bare.strumBeatSeconds.first())
        assertTrue(check.decided)
        assertNull(check.echo)
    }
}
