package app.bardo.tutoring.rhythm

import app.bardo.domain.Chord
import app.bardo.domain.ChordCatalog
import app.bardo.domain.audio.GuitarSignal
import app.bardo.domain.audio.PitchDefaults
import app.bardo.domain.audio.PitchDetector
import app.bardo.learner.ChordAttempt
import app.bardo.tutoring.MasteryLevel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.test.fail

/**
 * A variation with rests (2026-12-18, "Duas batidas"): two bars of Mi menor, a strum only on beats 1
 * and 3. Synthesized strums go through the controller as in [ChordTrackControllerTest].
 */
class RestBeatsControllerTest {
    private val em = ChordCatalog.E_MINOR
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var now = 0.0
    private val recorded = mutableListOf<ChordAttempt>()

    private class FakeMic : PitchDetector {
        var listener: PitchDetector.Listener? = null
        override fun start(listener: PitchDetector.Listener) { this.listener = listener }
        override fun stop() { listener = null }
    }

    private val mic = FakeMic()
    private val controller = TimedStrumController(
        track = ChordTrack("test", listOf(em, em), strumBeats = listOf(0, 2)),
        detector = mic,
        scope = scope,
        recordAttempt = { synchronized(recorded) { recorded += it }; if (it.isCorrect) MasteryLevel.LEARNING else MasteryLevel.NOT_MASTERED },
        clock = { synchronized(this) { now } },
        timeMillis = { 1_000L },
    )

    @AfterTest
    fun tearDown() = scope.cancel()

    private fun setNow(seconds: Double) = synchronized(this) { now = seconds }

    private fun GuitarSignal.strum(chord: Chord, at: Double) {
        chord.playOrder.forEachIndexed { i, t ->
            pluck(t.expectedFrequencyHz, at + i * 0.012, 0.25 * (0.8 + 0.4 * ((i * 7) % 5) / 4.0), sustainSeconds = 1.5)
        }
    }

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

    private fun waitFor(what: String, condition: () -> Boolean) {
        val until = System.currentTimeMillis() + 5_000
        while (!condition()) {
            if (System.currentTimeMillis() > until) fail("timed out waiting for $what: ${controller.state.value}")
            Thread.sleep(10)
        }
    }

    private fun finishTrack() {
        setNow(controller.endSeconds + 0.5)
        waitFor("the end of the track") { controller.state.value.phase == TimedStrumState.Phase.FINISHED }
        waitFor("the bands") { controller.state.value.summary?.perChord?.all { it.level != null } == true }
    }

    @Test
    fun `strums on the counted beats are ignored and the attempt counts only the strummed ones`() {
        setNow(0.0)
        controller.start()
        assertEquals(listOf(4.0, 6.0, 8.0, 10.0), controller.strumBeatSeconds)
        val signal = GuitarSignal(seconds = controller.endSeconds + 0.5)
        // The student strums on every beat, the rests too.
        (0 until 8).forEach { signal.strum(em, 4.0 + it) }
        play(signal)
        finishTrack()

        assertEquals(List(4) { BeatResult.RIGHT }, controller.state.value.beats)
        assertEquals(listOf("e_minor"), recorded.map { it.chordId })
        assertTrue(recorded.single().isCorrect)
        assertEquals(4, recorded.single().strums?.beats)
    }

    @Test
    fun `a missed strummed beat counts, a silent rest does not`() {
        setNow(0.0)
        controller.start()
        val signal = GuitarSignal(seconds = controller.endSeconds + 0.5)
        listOf(4.0, 6.0, 8.0).forEach { signal.strum(em, it) } // the last strummed beat is missed
        play(signal)
        finishTrack()

        assertEquals(List(3) { BeatResult.RIGHT } + BeatResult.MISSED, controller.state.value.beats)
        assertEquals(false, recorded.single().isCorrect) // 3 of 4 is below 80%
    }
}
