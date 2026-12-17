package app.bardo.tutoring.rhythm

import app.bardo.domain.GuitarString
import app.bardo.domain.StringTarget
import app.bardo.domain.audio.GuitarSignal
import app.bardo.domain.audio.PitchDefaults
import app.bardo.domain.audio.PitchDetector
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.test.fail

/**
 * The melody that plays along (decided on 2026-12-15): synthesized plucks go through the controller as
 * the microphone delivers them, as in [ChordTrackControllerTest]. Nothing goes to the BKT.
 */
class MelodyControllerTest {
    private val e3 = StringTarget.Play(GuitarString.FOURTH, 2, 2)
    private val g3 = StringTarget.Play(GuitarString.THIRD, 0, null)
    private val d3 = StringTarget.Play(GuitarString.FOURTH, 0, null)
    private val a3 = StringTarget.Play(GuitarString.THIRD, 2, 2)
    private val track = MelodyTrack(
        "test",
        listOf(MelodyTrack.MelodyNote(e3), MelodyTrack.MelodyNote(g3), MelodyTrack.MelodyNote(a3), MelodyTrack.MelodyNote(d3, beats = 2.0)),
        countInBars = 1,
    )
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var now = 0.0

    private class FakeMic : PitchDetector {
        var listener: PitchDetector.Listener? = null
        override fun start(listener: PitchDetector.Listener) { this.listener = listener }
        override fun stop() { listener = null }
    }

    private val mic = FakeMic()
    private val controller = MelodyController(track, mic, scope, clock = { synchronized(this) { now } })

    @AfterTest
    fun tearDown() = scope.cancel()

    private fun setNow(seconds: Double) = synchronized(this) { now = seconds }

    private fun play(signal: GuitarSignal) {
        val audio = signal.asPhoneHearsIt()
        val hop = PitchDefaults.HOP_SIZE
        var i = 0
        while (i + hop <= audio.size) {
            setNow((i + hop).toDouble() / signal.sampleRate + StrumTiming.INPUT_LATENCY_SECONDS)
            mic.listener?.onSamples(audio.copyOfRange(i, i + hop), hop, signal.sampleRate)
            i += hop
        }
    }

    private fun finish(): MelodyState {
        setNow(controller.endSeconds + 0.5)
        val until = System.currentTimeMillis() + 5_000
        while (controller.state.value.phase != TimedStrumState.Phase.FINISHED) {
            if (System.currentTimeMillis() > until) fail("timed out: ${controller.state.value}")
            Thread.sleep(10)
        }
        return controller.state.value
    }

    private fun signal() = GuitarSignal(seconds = controller.endSeconds + 0.5)

    @Test
    fun `the right notes on time are all right`() {
        setNow(0.0)
        controller.start()
        val signal = signal()
        track.notes.zip(controller.noteSeconds).forEach { (n, t) -> signal.pluck(n.target.expectedFrequencyHz, t + 0.04, stopAtSeconds = t + 0.95) }
        play(signal)
        val state = finish()
        assertEquals(List(4) { BeatResult.RIGHT }, state.notes)
        assertEquals(MelodyState.Summary(4, 4, correct = true), state.summary)
    }

    @Test
    fun `a wrong fret is a wrong note, a late pluck is late and a missing one is missed`() {
        setNow(0.0)
        controller.start()
        val signal = signal()
        val t = controller.noteSeconds
        signal.pluck(e3.expectedFrequencyHz, t[0], stopAtSeconds = t[0] + 0.95)
        signal.pluck(GuitarString.THIRD.frequencyAt(1), t[1], stopAtSeconds = t[1] + 0.95) // G#3, not G3
        signal.pluck(a3.expectedFrequencyHz, t[2] + 0.3, stopAtSeconds = t[2] + 0.95)
        play(signal)
        val state = finish()
        assertEquals(BeatResult.RIGHT, state.notes[0])
        assertEquals(BeatResult.WRONG_CHORD, state.notes[1])
        assertEquals(BeatResult.LATE, state.notes[2])
        assertEquals(BeatResult.MISSED, state.notes[3])
        assertFalse(state.summary!!.correct)
    }

    @Test
    fun `stopping in the middle gives no result`() {
        setNow(0.0)
        controller.start()
        assertTrue(mic.listener != null)
        controller.pause()
        assertEquals(TimedStrumState.Phase.READY, controller.state.value.phase)
        assertEquals(null, controller.state.value.summary)
        assertEquals(null, mic.listener)
    }

    @Test
    fun `pausing keeps the notes and continuing goes back a bar`() {
        setNow(0.0)
        controller.start()
        val t = controller.noteSeconds
        val signal = GuitarSignal(seconds = t[0] + 1.0)
        signal.pluck(e3.expectedFrequencyHz, t[0] + 0.04, stopAtSeconds = t[0] + 0.95)
        play(signal)
        controller.hold()
        val held = controller.state.value
        val at = held.pausedAtSeconds ?: fail("not held: $held")
        assertEquals(TimedStrumState.Phase.READY, held.phase)
        assertEquals(BeatResult.RIGHT, held.notes[0])
        assertEquals(null, mic.listener)

        setNow(100.0) // time passes while the melody waits
        controller.resume()
        val resumed = controller.state.value
        assertEquals(TimedStrumState.Phase.PLAYING, resumed.phase)
        assertEquals(BeatResult.RIGHT, resumed.notes[0])
        assertEquals(at, resumed.resumeAtSeconds)
        val bar = track.beatsPerBar * controller.beatSeconds
        assertEquals((at - bar).coerceAtLeast(0.0), controller.songSeconds()!!, 1e-9)
        assertTrue(mic.listener != null)
    }
}
