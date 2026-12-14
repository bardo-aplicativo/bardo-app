package app.bardo.tutoring.rhythm

import app.bardo.domain.ChordCatalog
import app.bardo.domain.GuitarString
import app.bardo.domain.audio.GuitarSignal
import app.bardo.domain.audio.MicrophoneError
import app.bardo.domain.audio.PitchDefaults
import app.bardo.domain.audio.PitchDetector
import app.bardo.learner.ChordAttempt
import app.bardo.tutoring.MasteryLevel
import app.bardo.tutoring.lesson.PlayAlong
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import java.io.File
import javax.sound.sampled.AudioSystem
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
 * Most tests are on the evaluated round ([PlayAlong.Round.ON_YOUR_OWN]); the last ones on the rounds
 * where the app plays the reference chord.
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

    /** What the app played, and when, on the test's clock. */
    private val played = mutableListOf<Pair<Double, PlayAlong.TrackSound>>()

    /** When the app strummed the reference chord. */
    private val sounded: List<Double>
        get() = synchronized(played) { played.filter { it.second == PlayAlong.TrackSound.CHORD }.map { it.first } }

    private fun newController(firstRound: PlayAlong.Round) = TimedStrumController(
        chord = em,
        detector = mic,
        scope = scope,
        recordAttempt = { synchronized(recorded) { recorded += it }; MasteryLevel.LEARNING },
        sound = { s -> synchronized(played) { played += synchronized(this) { now } to s } },
        firstRound = firstRound,
        clock = { synchronized(this) { now } },
        timeMillis = { 1_000L },
    )

    private val controller = newController(PlayAlong.Round.ON_YOUR_OWN)

    @AfterTest
    fun tearDown() = scope.cancel()

    private fun setNow(seconds: Double) = synchronized(this) { now = seconds }

    /** The whole chord strummed at [at] seconds into the track; [frets] changes some strings (Mi maior: 3rd string, fret 1). */
    private fun GuitarSignal.strum(at: Double, frets: Map<GuitarString, Int> = emptyMap()) {
        em.playOrder.forEachIndexed { i, t ->
            pluck(t.string.frequencyAt(frets[t.string] ?: t.fret), at + i * 0.012, 0.25 * (0.8 + 0.4 * ((i * 7) % 5) / 4.0), sustainSeconds = 1.5)
        }
    }

    /**
     * Plays [signal] into the microphone, piece by piece, as the track's clock goes on. With [track],
     * each piece waits until the app played the sounds due by then, as a real clock would.
     */
    private fun play(signal: GuitarSignal, upToSeconds: Double = Double.MAX_VALUE, track: List<PlayAlong.TrackEvent>? = null) {
        val audio = signal.asPhoneHearsIt()
        val hop = PitchDefaults.HOP_SIZE
        var i = 0
        while (i + hop <= audio.size && i.toDouble() / signal.sampleRate < upToSeconds) {
            val t = (i + hop).toDouble() / signal.sampleRate + MIC_DELAY
            setNow(t)
            if (track != null) {
                val due = track.count { it.atSeconds <= t - 0.03 }
                waitFor("the app's sounds up to $t s") { synchronized(played) { played.size } >= due }
            }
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
        assertEquals(TimedStrumState.Summary(16, 16, correct = true, level = MasteryLevel.LEARNING, stars = 3, bestStreak = 16), state.summary)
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

    @Test
    fun `the lesson starts with the round where the app plays and the student listens`() {
        val fresh = newController(PlayAlong.Round.entries.first())
        assertEquals(PlayAlong.Round.LISTEN, fresh.state.value.round)
        assertEquals(8, fresh.state.value.beats.size)
    }

    @Test
    fun `listening, the app strums the chord on every beat, the microphone stays closed and nothing is recorded`() {
        val listen = newController(PlayAlong.Round.LISTEN)
        setNow(0.0)
        listen.start()
        val beats = PlayAlong.strumSeconds(PlayAlong.Round.LISTEN, PlayAlong.Speed.NORMAL)
        // the clock goes on in steps of 10 ms, as the screen's frames would
        var t = 0.0
        while (t <= beats.last() + 0.05) {
            setNow(t)
            val due = beats.count { it <= t }
            waitFor("the strum of beat $due") { sounded.size >= due }
            t += 0.01
        }
        assertEquals(8, sounded.size)
        sounded.zip(beats).forEach { (played, beat) ->
            assertTrue(played - beat in 0.0..0.03, "strum at $played for the beat at $beat")
        }
        waitFor("every beat shown as played") { listen.state.value.beats.all { it == BeatResult.PLAYED_BY_BARDO } }

        setNow(listen.endSeconds + 0.1)
        waitFor("the next round") { listen.state.value.round == PlayAlong.Round.WITH_SOUND }
        assertEquals(TimedStrumState.Phase.READY, listen.state.value.phase)
        assertEquals(0, mic.starts)
        Thread.sleep(100)
        assertTrue(recorded.isEmpty())
    }

    @Test
    fun `after playing with the sound comes the round on your own, which opens the microphone`() {
        val together = newController(PlayAlong.Round.WITH_SOUND)
        setNow(0.0)
        together.start()
        assertEquals(0, mic.starts)
        setNow(together.endSeconds + 0.1)
        waitFor("the round on your own") { together.state.value.round == PlayAlong.Round.ON_YOUR_OWN }
        assertEquals(16, together.state.value.beats.size)
        assertTrue(recorded.isEmpty())

        setNow(100.0)
        together.start()
        assertEquals(1, mic.starts)
        assertEquals(0, sounded.size, "every strum came too late, so they stayed quiet")
    }

    @Test
    fun `a strum the app reaches too late stays quiet`() {
        val listen = newController(PlayAlong.Round.LISTEN)
        setNow(0.0)
        listen.start()
        setNow(PlayAlong.strumSeconds(PlayAlong.Round.LISTEN, PlayAlong.Speed.NORMAL)[2] + 0.01) // the first two beats long gone
        waitFor("the third strum") { sounded.size == 1 }
        waitFor("three beats shown as played") { listen.state.value.beats.count { it == BeatResult.PLAYED_BY_BARDO } == 3 }
    }

    @Test
    fun `listen again and skip to your own turn`() {
        controller.listenAgain()
        assertEquals(PlayAlong.Round.LISTEN, controller.state.value.round)
        controller.skipToOwnTurn()
        assertEquals(PlayAlong.Round.ON_YOUR_OWN, controller.state.value.round)
        assertEquals(TimedStrumState.Phase.READY, controller.state.value.phase)
    }

    @Test
    fun `the whole track of a round with sound plays on time`() {
        val listen = newController(PlayAlong.Round.LISTEN)
        setNow(0.0)
        listen.start()
        val track = PlayAlong.track(PlayAlong.Round.LISTEN, PlayAlong.Speed.NORMAL)
        var t = 0.0
        while (t <= track.last().atSeconds + 0.05) {
            setNow(t)
            val due = track.count { it.atSeconds <= t }
            waitFor("sound $due") { synchronized(played) { played.size } >= due }
            t += 0.01
        }
        val heard = synchronized(played) { played.toList() }
        assertEquals(track.map { it.sound }.sorted(), heard.map { it.second }.sorted())
        track.forEach { e ->
            assertTrue(heard.any { (at, s) -> s == e.sound && at - e.atSeconds in 0.0..0.03 }, "$e")
        }
    }

    @Test
    fun `the speed is chosen before starting and sets when the beats come`() {
        controller.setSpeed(PlayAlong.Speed.SLOW)
        assertEquals(PlayAlong.Speed.SLOW, controller.state.value.speed)
        assertEquals(2.0, controller.beatSeconds)
        assertEquals(8.0, controller.strumBeatSeconds.first())
        setNow(0.0)
        controller.start()
        controller.setSpeed(PlayAlong.Speed.FAST)
        assertEquals(PlayAlong.Speed.SLOW, controller.state.value.speed, "not while playing")
        controller.pause()
        controller.skipToOwnTurn()
        assertEquals(PlayAlong.Speed.SLOW, controller.state.value.speed, "kept for the next round")
    }

    /**
     * The evaluated round with the phone's speaker playing the track into its own microphone: the
     * real shaker sound of the app ([SHAKER_FILE]) loud, as near the microphone as it gets, and
     * delayed by the time the phone takes to play it. Every beat must come out as with the strums alone.
     */
    @Test
    fun `the track heard by the microphone does not change the results`() {
        for (speed in PlayAlong.Speed.entries) {
            val alone = evaluatedRound(speed, trackPeak = 0.0, outputDelay = 0.0)
            assertEquals(BeatResult.WRONG_CHORD, alone[5], "$speed: $alone")
            assertEquals(BeatResult.MISSED, alone[9], "$speed: $alone")
            assertTrue(alone.count { it == BeatResult.RIGHT } >= 13, "$speed: $alone")
            for (outputDelay in listOf(0.0, 0.1, 0.2)) {
                val withTrack = evaluatedRound(speed, trackPeak = 0.6, outputDelay = outputDelay)
                assertEquals(alone, withTrack, "speed $speed, the phone playing $outputDelay s late")
            }
        }
    }

    /** One evaluated round: right strums, but beat 5 is a Mi maior and beat 9 is not played. */
    private fun evaluatedRound(speed: PlayAlong.Speed, trackPeak: Double, outputDelay: Double): List<BeatResult> {
        val c = newController(PlayAlong.Round.ON_YOUR_OWN)
        c.setSpeed(speed)
        synchronized(played) { played.clear() }
        setNow(0.0)
        c.start()
        val signal = GuitarSignal(seconds = c.endSeconds + 0.5)
        c.strumBeatSeconds.forEachIndexed { i, t ->
            when (i) {
                5 -> signal.strum(t, mapOf(GuitarString.THIRD to 1))
                9 -> Unit
                else -> signal.strum(t)
            }
        }
        val track = PlayAlong.track(PlayAlong.Round.ON_YOUR_OWN, speed)
        if (trackPeak > 0) track.forEach { e -> signal.addSound(shaker, e.atSeconds + outputDelay, trackPeak) }
        play(signal, track = track)
        assertEquals(track.size, synchronized(played) { played.size }, "every sound of the track played")
        setNow(c.endSeconds + 0.5)
        waitFor("the end") { c.state.value.phase == TimedStrumState.Phase.FINISHED }
        return c.state.value.beats.also { c.pause() }
    }

    @Test
    fun `the summary has the stars and the longest run of right beats`() {
        setNow(0.0)
        controller.start()
        val signal = track()
        controller.strumBeatSeconds.forEachIndexed { i, t -> if (i != 3) signal.strum(t) }
        play(signal)
        finishTrack()
        val summary = controller.state.value.summary!!
        assertEquals(15, summary.onTimeAndRight)
        assertEquals(3, summary.stars)
        assertEquals(12, summary.bestStreak)
        assertEquals(12, controller.state.value.streak)
    }

    /** Adds [sound] (at 22 050 Hz, the app's sounds) at [atSeconds], scaled so its loudest point is [peak]. */
    private fun GuitarSignal.addSound(sound: FloatArray, atSeconds: Double, peak: Double) {
        val gain = peak / sound.maxOf { kotlin.math.abs(it) }
        val start = (atSeconds * sampleRate).toInt()
        for (i in samples.indices) {
            val source = (i - start) * 22_050.0 / sampleRate
            val k = source.toInt()
            if (k < 0 || k + 1 >= sound.size) continue
            val frac = source - k
            samples[i] += gain * (sound[k] * (1 - frac) + sound[k + 1] * frac)
        }
    }

    private val shaker: FloatArray by lazy {
        AudioSystem.getAudioInputStream(File(SHAKER_FILE)).use { input ->
            val bytes = input.readAllBytes()
            FloatArray(bytes.size / 2) { i -> ((bytes[2 * i + 1].toInt() shl 8) or (bytes[2 * i].toInt() and 0xFF)).toShort() / 32768f }
        }
    }

    private companion object {
        /** The app's shaker (VCSL, CC0), as the Interface plays it. Tests run in the shared module's folder. */
        const val SHAKER_FILE = "../ui/src/commonMain/sounds/groove_shaker.wav"

        const val MIC_DELAY = StrumTiming.INPUT_LATENCY_SECONDS
    }
}
