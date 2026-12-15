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
 * A track that changes chords (decided on 2026-12-15): Mi menor for a bar, then Lá menor. Synthesized
 * strums go through the controller as the microphone delivers them, as in [TimedStrumControllerTest].
 */
class ChordTrackControllerTest {
    private val em = ChordCatalog.E_MINOR
    private val am = ChordCatalog.A_MINOR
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
        track = ChordTrack("test", listOf(em, am)),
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
    fun `each chord on its own beats is right, and each chord gets its own attempt`() {
        setNow(0.0)
        controller.start()
        assertEquals(listOf("Em", "Em", "Em", "Em", "Am", "Am", "Am", "Am"), controller.state.value.beatChords)
        val signal = GuitarSignal(seconds = controller.endSeconds + 0.5)
        controller.strumBeatSeconds.forEachIndexed { i, t -> signal.strum(if (i < 4) em else am, t) }
        play(signal)
        finishTrack()

        val state = controller.state.value
        assertEquals(List(8) { BeatResult.RIGHT }, state.beats)
        assertEquals(listOf("e_minor", "a_minor"), recorded.map { it.chordId })
        assertTrue(recorded.all { it.isCorrect && it.strums?.beats == 4 })
        assertEquals(
            listOf(
                TimedStrumState.ChordSummary("Em", 4, 4, correct = true, level = MasteryLevel.LEARNING),
                TimedStrumState.ChordSummary("Am", 4, 4, correct = true, level = MasteryLevel.LEARNING),
            ),
            state.summary!!.perChord,
        )
    }

    @Test
    fun `not changing chords leaves the beats of the second chord wrong, and only its attempt fails`() {
        setNow(0.0)
        controller.start()
        val signal = GuitarSignal(seconds = controller.endSeconds + 0.5)
        controller.strumBeatSeconds.forEach { signal.strum(em, it) }
        play(signal)
        finishTrack()

        val state = controller.state.value
        assertEquals(List(4) { BeatResult.RIGHT } + List(4) { BeatResult.WRONG_CHORD }, state.beats)
        assertEquals(listOf(true, false), recorded.map { it.isCorrect })
        assertEquals(listOf(true, false), state.summary!!.perChord.map { it.correct })
    }
}
