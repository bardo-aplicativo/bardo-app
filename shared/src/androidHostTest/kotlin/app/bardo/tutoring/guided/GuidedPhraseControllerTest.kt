package app.bardo.tutoring.guided

import app.bardo.domain.audio.MicrophoneError
import app.bardo.domain.audio.PitchDetector
import app.bardo.domain.audio.PitchReading
import app.bardo.tutoring.guided.GuidedPhraseState.Mode
import app.bardo.tutoring.guided.GuidedPhraseState.Status
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong

/**
 * The free study of the A major phrase (CLAUDE.md, section 18): "Ouvir" follows the recording's own
 * position; "Praticar" opens the microphone only when asked and closes it on every way out.
 */
class GuidedPhraseControllerTest {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val phrase = GuidedPhrases.A_MAJOR
    private val notes = phrase.melody.notes
    private val media = FakeMedia(durationMillis = phrase.melody.durationMillis)
    private val mic = FakeDetector()
    private val now = AtomicLong(0)

    /** The controller reads the clock once for each reading it takes: the test waits on it. */
    private val readingsTaken = AtomicInteger(0)
    private val controller = GuidedPhraseController(phrase, scope, { mic.frequencies() }, { readingsTaken.incrementAndGet(); now.get() })

    @After
    fun tearDown() = scope.cancel()

    private fun waitUntil(what: String, condition: () -> Boolean) {
        val deadline = System.currentTimeMillis() + 3_000
        while (!condition()) {
            check(System.currentTimeMillis() < deadline) { "timed out waiting for: $what (state ${controller.state.value})" }
            Thread.sleep(5)
        }
    }

    private val state get() = controller.state.value

    /** The student plays [hz] three times, 60 ms apart, as a steady note. */
    private fun play(hz: Double?) {
        repeat(3) {
            now.addAndGet(60)
            val taken = readingsTaken.get()
            mic.send(hz)
            waitUntil("reading of $hz taken") { readingsTaken.get() > taken }
        }
    }

    @Test
    fun listenFollowsThePositionOfTheRecordingNotTheFrames() {
        controller.attach(media)
        assertEquals(Status.LISTEN_READY, state.status)
        controller.play()
        assertTrue(media.isPlaying)
        media.positionMillis = phrase.positionAt(2.25) // the player moved on its own
        waitUntil("note 3") { state.index == 3 }
        assertEquals(2.25, state.beat, 0.01)
        media.positionMillis = phrase.positionAt(4.0)
        controller.pause()
        assertFalse(media.isPlaying)
        assertEquals(6, state.index) // read from the player when pausing
        assertEquals(Status.PAUSED, state.status)
    }

    @Test
    fun playingAgainStartsWhereTheLessonIs() {
        controller.attach(media)
        controller.goTo(4)
        assertEquals(phrase.positionAt(notes[4].beat), media.positionMillis)
        controller.play()
        assertEquals(phrase.positionAt(notes[4].beat), media.seeks.last())
    }

    @Test
    fun theSpeedChangesThePlayerOnlyNotThePitch() {
        controller.attach(media)
        controller.play()
        controller.setSpeed(PhraseSpeed.HALF)
        assertEquals(0.5f, media.lastSpeed)
        assertTrue(media.isPlaying)
        controller.setSpeed(PhraseSpeed.THREE_QUARTERS)
        assertEquals(0.75f, media.lastSpeed)
    }

    @Test
    fun atTheEndItFinishesOrRepeats() {
        controller.attach(media)
        controller.play()
        media.finish()
        waitUntil("finished") { state.status == Status.LISTEN_FINISHED }
        assertEquals(16.0, state.beat, 1e-9)
        assertEquals(22, state.index)

        controller.toggleRepeat()
        controller.play() // from the start again
        assertEquals(0L, media.positionMillis)
        media.finish()
        waitUntil("played again") { media.plays == 3 }
        assertTrue(state.playing)
        assertEquals(0L, media.positionMillis)
    }

    @Test
    fun aRecordingThatEndsBeforeThePhraseIsReported() {
        val short = FakeMedia(durationMillis = 8_000)
        controller.attach(short)
        controller.play()
        short.positionMillis = 8_000
        short.finish(atEnd = false)
        waitUntil("ended early") { state.status == Status.MEDIA_ENDED_EARLY }
        assertFalse(state.playing)
    }

    @Test
    fun practiceStopsTheRecordingAndOpensTheMicrophoneOnlyWhenAsked() {
        controller.attach(media)
        controller.play()
        controller.setMode(Mode.PRACTICE)
        assertFalse(media.isPlaying)
        assertEquals(Status.PRACTICE_READY, state.status)
        assertFalse(mic.listening)
        controller.startPractice()
        waitUntil("microphone open") { mic.listening }
        assertTrue(state.practicing)
    }

    @Test
    fun eachNoteWaitsForItsPitchWithNoHurry() {
        controller.setMode(Mode.PRACTICE)
        controller.startPractice()
        waitUntil("microphone open") { mic.listening }
        play(null) // silence
        play(330.0) // a wrong note
        now.addAndGet(5_000) // a long wait: no penalty
        assertEquals(0, state.index)
        assertEquals(330.0, state.heard!!.frequencyHz, 1e-9)
        play(null) // silence keeps the last sound on screen
        assertEquals(330.0, state.heard!!.frequencyHz, 1e-9)
        play(220.0) // A3
        waitUntil("next note") { state.index == 1 }
        assertEquals(Status.PRACTICE_NOTE_RIGHT, state.status)
        assertNull(state.heard)
    }

    @Test
    fun theWholePhrasePlayedRightEndsThePracticeAndClosesTheMicrophone() {
        controller.setMode(Mode.PRACTICE)
        controller.startPractice()
        waitUntil("microphone open") { mic.listening }
        notes.forEach { note ->
            now.addAndGet(500)
            play(note.frequencyHz)
        }
        waitUntil("finished") { state.status == Status.PRACTICE_FINISHED }
        waitUntil("microphone closed") { !mic.listening }
        assertFalse(state.practicing)
    }

    @Test
    fun theMicrophoneClosesOnPauseModeChangeAndWhenHidden() {
        controller.setMode(Mode.PRACTICE)
        controller.startPractice()
        waitUntil("open 1") { mic.listening }
        controller.stopPractice()
        waitUntil("closed by pause") { !mic.listening }
        assertEquals(Status.PRACTICE_PAUSED, state.status)

        controller.startPractice()
        waitUntil("open 2") { mic.listening }
        controller.onHidden()
        waitUntil("closed when hidden") { !mic.listening }

        controller.startPractice()
        waitUntil("open 3") { mic.listening }
        controller.setMode(Mode.LISTEN)
        waitUntil("closed by mode") { !mic.listening }
        assertEquals(3, mic.starts)
        assertEquals(3, mic.stops)
    }

    @Test
    fun previousAndNextMoveTheNoteBeingWaitedFor() {
        controller.setMode(Mode.PRACTICE)
        controller.startPractice()
        waitUntil("microphone open") { mic.listening }
        controller.next()
        controller.next()
        assertEquals(2, state.index)
        assertTrue(mic.listening)
        play(220.0) // A3 is not this note (C#4)
        assertEquals(2, state.index)
        play(notes[2].frequencyHz)
        waitUntil("note 3") { state.index == 3 }
        controller.previous()
        assertEquals(2, state.index)
    }

    @Test
    fun aMicrophoneErrorStopsPracticeAndListeningStillWorks() {
        controller.attach(media)
        controller.setMode(Mode.PRACTICE)
        controller.startPractice()
        waitUntil("microphone open") { mic.listening }
        mic.fail(MicrophoneError.PERMISSION_DENIED)
        waitUntil("stopped") { state.status == Status.MIC_STOPPED }
        assertEquals(MicrophoneError.PERMISSION_DENIED, state.micError)
        assertFalse(state.practicing)
        controller.setMode(Mode.LISTEN)
        controller.play()
        assertTrue(media.isPlaying)
    }

    @Test
    fun withoutTheRecordingPracticeStillWorks() {
        controller.attach(null)
        assertEquals(Status.MEDIA_UNAVAILABLE, state.status)
        controller.play()
        assertFalse(state.playing)
        controller.setMode(Mode.PRACTICE)
        controller.startPractice()
        waitUntil("microphone open") { mic.listening }
        play(220.0)
        waitUntil("next note") { state.index == 1 }
    }

    @Test
    fun theMicrophoneFlowDeliversEveryReadingAndClosesTheDetector() = runBlocking {
        val detector = FakeDetector()
        val readings = async(Dispatchers.Default) { detector.frequencies().take(5).toList() }
        waitUntil("started") { detector.listening }
        listOf(220.0, 220.0, null, Double.NaN, 220.0).forEach { detector.send(it) }
        assertEquals(listOf(220.0, 220.0, null, null, 220.0), withTimeout(3_000) { readings.await() })
        waitUntil("stopped") { !detector.listening }
        assertEquals(1, detector.stops)
    }

    private class FakeMedia(override var durationMillis: Long?) : PhraseMedia {
        @Volatile override var positionMillis = 0L
        @Volatile override var isPlaying = false
        @Volatile override var hasEnded = false
        @Volatile var lastSpeed = 1f
        @Volatile var plays = 0
        val seeks = mutableListOf<Long>()

        override fun play() { isPlaying = true; hasEnded = false; plays++ }
        override fun pause() { isPlaying = false }
        override fun seekTo(millis: Long) { positionMillis = millis; seeks += millis; hasEnded = false }
        override fun setSpeed(speed: Float) { lastSpeed = speed }
        override fun release() = Unit

        fun finish(atEnd: Boolean = true) {
            if (atEnd) positionMillis = durationMillis ?: 0
            isPlaying = false
            hasEnded = true
        }
    }

    /** A microphone that hears what the test says, delivering each reading like the real detector. */
    private class FakeDetector : PitchDetector {
        @Volatile private var listener: PitchDetector.Listener? = null
        @Volatile var starts = 0
        @Volatile var stops = 0
        val listening get() = listener != null

        override fun start(listener: PitchDetector.Listener) { starts++; this.listener = listener }
        override fun stop() { stops++; listener = null }

        fun send(hz: Double?) {
            listener?.onReading(PitchReading(hz, -20.0))
        }

        fun fail(error: MicrophoneError) { listener?.onError(error) }
    }
}
