package app.bardo.tutoring.rhythm

import app.bardo.domain.ChordCatalog
import app.bardo.domain.GuitarString
import app.bardo.domain.audio.GuitarSignal
import app.bardo.domain.audio.MicrophoneError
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
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.test.fail

/**
 * The lesson that scrolls sideways, from the microphone's sound to the attempt: synthesized strums
 * ([GuitarSignal]) go through the controller as the microphone delivers them, on a clock the test moves.
 * The microphone delivers each piece of sound [MIC_DELAY] after it was played, as a phone does.
 */
class TimedStrumControllerTest {
    private val em = ChordCatalog.E_MINOR
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var now = 0.0
    private val recorded = mutableListOf<ChordAttempt>()

    private class FakeMic : PitchDetector {
        var listener: PitchDetector.Listener? = null
        var starts = 0
        var stops = 0
        override fun start(listener: PitchDetector.Listener) { this.listener = listener; starts++ }
        override fun stop() { listener = null; stops++ }
    }

    private val mic = FakeMic()
    private val controller = TimedStrumController(
        chord = em,
        detector = mic,
        scope = scope,
        recordAttempt = { synchronized(recorded) { recorded += it }; MasteryLevel.LEARNING },
        clock = { synchronized(this) { now } },
        timeMillis = { 1_000L },
    )

    @AfterTest
    fun tearDown() = scope.cancel()

    private fun setNow(seconds: Double) = synchronized(this) { now = seconds }

    /** The whole chord strummed at [at] seconds into the track; [frets] changes some strings (Mi maior: 3rd string, fret 1). */
    private fun GuitarSignal.strum(at: Double, frets: Map<GuitarString, Int> = emptyMap()) {
        em.playOrder.forEachIndexed { i, t ->
            pluck(t.string.frequencyAt(frets[t.string] ?: t.fret), at + i * 0.012, 0.25 * (0.8 + 0.4 * ((i * 7) % 5) / 4.0), sustainSeconds = 1.5)
        }
    }

    /** Plays [signal] into the microphone, piece by piece, as the track's clock goes on. */
    private fun play(signal: GuitarSignal, upToSeconds: Double = Double.MAX_VALUE) {
        val audio = signal.asPhoneHearsIt()
        val hop = PitchDefaults.HOP_SIZE
        var i = 0
        while (i + hop <= audio.size && i.toDouble() / signal.sampleRate < upToSeconds) {
            setNow((i + hop).toDouble() / signal.sampleRate + MIC_DELAY)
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
        waitFor("the band") { controller.state.value.summary?.level != null }
    }

    private fun track() = GuitarSignal(seconds = controller.endSeconds + 0.5)

    @Test
    fun `every beat strummed right and in time is a right pass, one attempt`() {
        setNow(0.0)
        controller.start()
        val signal = track()
        controller.strumBeatSeconds.forEach { signal.strum(it) }
        play(signal)
        finishTrack()

        val state = controller.state.value
        assertEquals(List(16) { BeatResult.RIGHT }, state.beats)
        assertEquals(TimedStrumState.Summary(16, 16, correct = true, level = MasteryLevel.LEARNING), state.summary)
        val attempt = recorded.single()
        assertTrue(attempt.isCorrect)
        assertEquals(16, attempt.strums?.onTimeAndRight)
        assertEquals(emptyList(), attempt.strings)
        assertEquals(1, mic.starts)
        assertEquals(1, mic.stops)
    }

    @Test
    fun `late, wrong chord and missed beats count against the pass`() {
        setNow(0.0)
        controller.start()
        val signal = track()
        val beats = controller.strumBeatSeconds
        beats.forEachIndexed { i, t ->
            when (i) {
                3 -> signal.strum(t + 0.3)                                   // late
                7 -> signal.strum(t, mapOf(GuitarString.THIRD to 1))         // Mi maior
                10, 11 -> Unit                                              // not played
                else -> signal.strum(t)
            }
        }
        play(signal)
        finishTrack()

        val state = controller.state.value
        assertEquals(BeatResult.LATE, state.beats[3])
        assertEquals(BeatResult.WRONG_CHORD, state.beats[7])
        assertEquals(BeatResult.MISSED, state.beats[10])
        assertEquals(BeatResult.MISSED, state.beats[11])
        assertEquals(12, state.beats.count { it == BeatResult.RIGHT })
        assertFalse(state.summary!!.correct, "12 of 16 is under 80%")
        assertFalse(recorded.single().isCorrect)
    }

    /** The reference track in the phone's speaker: the chord alone on the checks to get ready, then on every beat, a little late. */
    private fun GuitarSignal.trackInSpeaker(level: Double = 0.3) {
        (controller.soundCheckSeconds + controller.strumBeatSeconds).forEach { beat ->
            em.playOrder.forEachIndexed { i, t -> pluck(t.string.frequencyAt(t.fret), beat + 0.08 + i * 0.018, 0.25 * level, sustainSeconds = 1.5) }
        }
    }

    @Test
    fun `the reference track alone in the speaker is not the student playing`() {
        // Since 2026-12-17: before, every beat of the track alone came out right.
        setNow(0.0)
        controller.start()
        val signal = track()
        signal.trackInSpeaker()
        play(signal)
        finishTrack()
        val state = controller.state.value
        assertEquals(List(16) { BeatResult.MISSED }, state.beats)
        assertTrue(state.trackTooLoud, "the screen asks to play louder or lower the volume")
        assertFalse(recorded.single().isCorrect)
    }

    @Test
    fun `over the reference track in the speaker, the student's strums count`() {
        setNow(0.0)
        controller.start()
        val signal = track()
        signal.trackInSpeaker(level = 0.2)
        controller.strumBeatSeconds.forEachIndexed { i, t -> if (i == 5) signal.strum(t, mapOf(GuitarString.THIRD to 1)) else signal.strum(t) }
        play(signal)
        finishTrack()
        val state = controller.state.value
        assertEquals(BeatResult.WRONG_CHORD, state.beats[5])
        assertEquals(15, state.beats.count { it == BeatResult.RIGHT }, "${state.beats}")
        assertFalse(state.trackTooLoud)
    }

    @Test
    fun `strums in the bar to get ready do not count`() {
        setNow(0.0)
        controller.start()
        val signal = track()
        signal.strum(1.0)
        signal.strum(2.0)
        controller.strumBeatSeconds.forEach { signal.strum(it) }
        play(signal)
        finishTrack()
        assertEquals(16, controller.state.value.summary?.onTimeAndRight)
    }

    @Test
    fun `leaving in the middle ends the pass with no attempt, and a new pass starts clean`() {
        setNow(0.0)
        controller.start()
        val signal = track()
        controller.strumBeatSeconds.forEach { signal.strum(it) }
        play(signal, upToSeconds = 9.0)
        controller.pause()
        assertEquals(TimedStrumState.Phase.READY, controller.state.value.phase)
        assertTrue(controller.state.value.beats.all { it == BeatResult.PENDING })
        assertEquals(1, mic.stops)
        Thread.sleep(200)
        assertTrue(recorded.isEmpty())
        assertNull(controller.songSeconds())

        controller.start()
        assertEquals(2, mic.starts)
        assertEquals(TimedStrumState.Phase.PLAYING, controller.state.value.phase)
    }

    @Test
    fun `a microphone that fails ends the pass and says why`() {
        setNow(0.0)
        controller.start()
        mic.listener!!.onError(MicrophoneError.PERMISSION_DENIED)
        val state = controller.state.value
        assertEquals(TimedStrumState.Phase.READY, state.phase)
        assertEquals(MicrophoneError.PERMISSION_DENIED, state.micError)
        assertTrue(recorded.isEmpty())
    }

    private companion object {
        const val MIC_DELAY = StrumTiming.INPUT_LATENCY_SECONDS
    }
}
