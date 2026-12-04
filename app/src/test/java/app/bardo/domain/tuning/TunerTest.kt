package app.bardo.domain.tuning

import app.bardo.domain.GuitarString
import app.bardo.domain.audio.PitchDetector
import app.bardo.domain.audio.PitchReading
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TunerTest {

    private class FakeDetector : PitchDetector {
        var listener: PitchDetector.Listener? = null
        override fun start(listener: PitchDetector.Listener) { this.listener = listener }
        override fun stop() { listener = null }
        fun play(hz: Double?) = listener?.onReading(PitchReading(hz, -20.0))
    }

    private var now = 0L
    private val detector = FakeDetector()
    private val tuner = Tuner(detector, clock = { now })

    /** Plays [hz] for [millis], 40 readings per second. */
    private fun play(hz: Double?, millis: Long) {
        val end = now + millis
        while (now <= end) { detector.play(hz); now += 25 }
    }

    @Test
    fun `starts on the 6th string, waiting for a note`() {
        assertEquals(GuitarString.SIXTH, tuner.state.value.string)
        assertEquals(TuningStatus.NO_SOUND, tuner.state.value.status)
    }

    @Test
    fun `a tuned string says Isso mesmo after about one second`() {
        tuner.start()
        play(82.4069, 500)
        assertEquals(TuningStatus.NO_SOUND, tuner.state.value.status)
        play(82.4069, 600)
        assertEquals(TuningStatus.IN_TUNE, tuner.state.value.status)
    }

    @Test
    fun `a high string says Descer, a low one says Subir`() {
        tuner.start()
        tuner.select(GuitarString.FOURTH)
        play(152.0, 1100) // about +60 cents
        assertEquals(TuningStatus.ABOVE, tuner.state.value.status)
        tuner.select(GuitarString.THIRD)
        play(190.0, 1100) // about -54 cents
        assertEquals(TuningStatus.BELOW, tuner.state.value.status)
    }

    @Test
    fun `choosing another string starts over`() {
        tuner.start()
        play(82.4069, 1100)
        tuner.select(GuitarString.FIFTH)
        assertEquals(GuitarString.FIFTH, tuner.state.value.string)
        assertNull(tuner.state.value.cents)
    }

    @Test
    fun `pause closes the microphone and clears the answer`() {
        tuner.start()
        play(82.4069, 1100)
        tuner.pause()
        assertNull(detector.listener)
        assertEquals(TuningStatus.NO_SOUND, tuner.state.value.status)
        tuner.start()
        assertTrue(detector.listener != null)
        assertFalse(tuner.state.value.status == TuningStatus.IN_TUNE)
    }
}
