package app.bardo.tutoring.rhythm

import app.bardo.concurrency.guarded
import app.bardo.concurrency.newGuard
import app.bardo.domain.Chord
import app.bardo.domain.audio.ChordStrumListener
import app.bardo.domain.audio.MicrophoneError
import app.bardo.domain.audio.PitchDetector
import app.bardo.domain.audio.PitchReading
import app.bardo.domain.audio.Strum
import app.bardo.domain.audio.StrumEcho
import app.bardo.learner.ChordAttempt
import app.bardo.learner.StrumAttempt
import app.bardo.time.currentTimeMillis
import app.bardo.tutoring.MasteryLevel
import app.bardo.tutoring.lesson.PlayAlong
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.time.TimeSource

/**
 * The lesson that scrolls sideways (decided in 2026-12-09, CLAUDE.md, section 3): the chord comes
 * along the guitar neck on the beat of [PlayAlong] (one bar to get ready, then four bars of one
 * strum down per beat) and the student strums it in time. The microphone hears each strum
 * ([ChordStrumListener]) and [StrumScorer] matches it to its beat.
 *
 * - **The clock:** the track starts at [start]; [songSeconds] says where it is, for the screen to
 *   move the chords. The sound's own time is turned into the track's with the moment each piece of
 *   sound arrives (the earliest arrival, so a late delivery does not move the strums) minus
 *   [StrumTiming.INPUT_LATENCY_SECONDS].
 * - **The attempt:** the whole pass is one attempt ([StrumAttempt]), right with 80% of the beats right
 *   and in time. It goes to [recordAttempt] (the learner model, the BKT) when the track ends.
 * - **Pausing** (the screen left) ends the pass without an attempt: a pass in time cannot go on from the middle.
 * - **Changing chords** (since 2026-12-15, [ChordTrack]): one [ChordStrumListener] per chord of the track
 *   hears the same sound; a strum counts only from the listener of the chord its beat asks for. At the
 *   end, each chord of the track gets its own attempt, over its own beats ([StrumAttempt]).
 */
class TimedStrumController(
    private val track: ChordTrack,
    private val detector: PitchDetector,
    private val scope: CoroutineScope,
    private val recordAttempt: suspend (ChordAttempt) -> MasteryLevel?,
    private val clock: () -> Double = monotonicSeconds(),
    private val timeMillis: () -> Long = ::currentTimeMillis,
) {
    /** One chord all along, on the beat of [PlayAlong]: the "Tocar junto" of a guided chord lesson. */
    constructor(
        chord: Chord,
        detector: PitchDetector,
        scope: CoroutineScope,
        recordAttempt: suspend (ChordAttempt) -> MasteryLevel?,
        clock: () -> Double = monotonicSeconds(),
        timeMillis: () -> Long = ::currentTimeMillis,
    ) : this(ChordTrack.single(chord), detector, scope, recordAttempt, clock, timeMillis)

    private val guard = newGuard()
    private val beatChords = track.beatChords

    val beatSeconds: Double = track.beatSeconds
    val beatsPerMinute: Int = track.beatsPerMinute

    /** The beats of a bar: 4, or 3 in a waltz (a variation of the Mi menor, 2026-12-18). */
    val beatsPerBar: Int = track.beatsPerBar

    /** When each beat that asks for a strum comes, in seconds since the track started. */
    val strumBeatSeconds: List<Double> = track.strumBeatSeconds

    /** When each beat to get ready comes, in seconds since the track started. */
    val countInSeconds: List<Double> = track.countInSeconds

    /** The beats to get ready on which the track plays the chord alone ([TrackEchoCheck]). */
    val soundCheckSeconds: List<Double> = track.soundCheckSeconds

    /** When the track is over: the last beat, plus the time its check takes to arrive. */
    val endSeconds: Double = strumBeatSeconds.last() + StrumTiming.TOLERANCE_SECONDS + StrumTiming.RESULT_DELAY_SECONDS + 0.1

    private val _state = MutableStateFlow(readyState())
    val state: StateFlow<TimedStrumState> = _state.asStateFlow()

    private var scorer = newScorer()
    private var startedAt: Double? = null
    private var micOn = false
    private var ticker: Job? = null
    private var pass = 0
    private var echoCheck = newEchoCheck()
    private var listener: Listener? = null

    /** Where the track is, in seconds since it started (negative never); null when not playing. */
    fun songSeconds(): Double? = guard.guarded { startedAt?.let { clock() - it } }

    /** "Começar": the bar to get ready starts now, and the microphone opens. The screen checks the permission first. */
    fun start() {
        guard.guarded {
            if (_state.value.phase == TimedStrumState.Phase.PLAYING) return
            pass++
            scorer = newScorer()
            startedAt = clock()
            echoCheck = newEchoCheck()
            _state.value = readyState().copy(phase = TimedStrumState.Phase.PLAYING)
            micOn = true // before start: an immediate error must not be lost
            detector.start(Listener(pass).also { listener = it })
            val thisPass = pass
            ticker = scope.launch {
                while (isActive) {
                    delay(TICK_MILLIS)
                    if (!tick(thisPass)) break
                }
            }
        }
    }

    /** The screen left or went to the background: the pass ends without an attempt. */
    fun pause() {
        guard.guarded {
            if (_state.value.phase != TimedStrumState.Phase.PLAYING) return
            stopPlaying()
            _state.value = readyState()
        }
    }

    /** "Tentar de novo" after a pass: back to the start, waiting for "Começar". */
    fun reset() {
        guard.guarded {
            stopPlaying()
            _state.value = readyState()
        }
    }

    /** Hears the microphone for one pass; anything from an older pass is ignored. */
    private inner class Listener(private val passNumber: Int) : PitchDetector.Listener {
        private val strums = track.chords.map { chord -> ChordStrumListener(chord) { onStrum(passNumber, chord, it) } }
        private var heard = 0L
        private var soundOffset = Double.POSITIVE_INFINITY

        override fun onReading(reading: PitchReading) {
            _state.update { if (it.phase == TimedStrumState.Phase.PLAYING && pass == passNumber) it.copy(levelDb = reading.levelDb) else it }
        }

        override fun onSamples(samples: FloatArray, count: Int, sampleRate: Int) {
            guard.guarded {
                heard += count
                soundOffset = minOf(soundOffset, clock() - heard.toDouble() / sampleRate)
                // Where the sound is in the song: the echo is decided here too, so it is never late for the first beat.
                val start = startedAt
                if (pass == passNumber && start != null && echoCheck.decideAt(heardAt(heard.toDouble() / sampleRate) - start)) useEcho(echoCheck.echo)
            }
            strums.forEach { it.onSamples(samples, count, sampleRate) }
        }

        /** When the sound [atSeconds] into the microphone stream was heard, on the app's clock. */
        fun heardAt(atSeconds: Double): Double = soundOffset + atSeconds - StrumTiming.INPUT_LATENCY_SECONDS

        override fun onError(error: MicrophoneError) = onMicError(passNumber, error)

        /** The reference track heard alone: strums not louder than it are not the student's ([TrackEchoCheck]). */
        fun useEcho(echo: StrumEcho?) = strums.forEach { it.echo = echo }

        private fun onStrum(passNumber: Int, chord: Chord, strum: Strum) {
            guard.guarded {
                val start = startedAt
                if (pass != passNumber || start == null || _state.value.phase != TimedStrumState.Phase.PLAYING) return
                val at = heardAt(strum.atSeconds) - start
                if (echoCheck.heard(at, StrumEcho(strum.levelDb, strum.peaks))) return
                // Every listener hears this strum: only the one of the chord the beat asks for counts.
                val nearest = strumBeatSeconds.indices.minByOrNull { abs(strumBeatSeconds[it] - at) } ?: return
                if (beatChords[nearest].id != chord.id) return
                if (strum.underTrack) {
                    // Maybe only the track: not scored. Near a beat, the screen asks to play louder or lower the volume.
                    if (abs(strumBeatSeconds[nearest] - at) <= beatSeconds / 2) _state.update { it.copy(trackTooLoud = true) }
                    return
                }
                val beat = scorer.strum(at, strum.check) ?: return
                _state.update { it.copy(beats = scorer.beats, lastBeat = beat, trackTooLoud = false) }
            }
        }
    }

    /** Moves the track on. Returns false when the pass is over. */
    private fun tick(passNumber: Int): Boolean = guard.guarded {
        val start = startedAt
        if (pass != passNumber || start == null || _state.value.phase != TimedStrumState.Phase.PLAYING) return false
        val now = clock() - start
        if (echoCheck.decideAt(now)) listener?.useEcho(echoCheck.echo)
        scorer.passTime(now)
        _state.update { it.copy(beats = scorer.beats) }
        if (now < endSeconds) return true
        finish()
        false
    }

    private fun finish() {
        stopPlaying(cancelTicker = false)
        val beats = scorer.beats
        val whole = StrumAttempt(beats = beats.size, onTimeAndRight = scorer.onTimeAndRight)
        // One attempt per chord of the track, over the beats of that chord (decided on 2026-12-15).
        val attempts = track.chords.map { chord ->
            val mine = beats.indices.filter { beatChords[it].id == chord.id }
            val strums = StrumAttempt(beats = mine.size, onTimeAndRight = mine.count { beats[it] == BeatResult.RIGHT })
            chord to ChordAttempt(chordId = chord.id, strings = emptyList(), timestampMillis = timeMillis(), strums = strums)
        }
        val perChord = if (attempts.size == 1) emptyList() else attempts.map { (chord, attempt) ->
            val strums = attempt.strums!!
            TimedStrumState.ChordSummary(chord.symbol, strums.onTimeAndRight, strums.beats, strums.isCorrect, level = null)
        }
        _state.update {
            it.copy(
                phase = TimedStrumState.Phase.FINISHED,
                beats = beats,
                levelDb = null,
                summary = TimedStrumState.Summary(whole.onTimeAndRight, whole.beats, whole.isCorrect, level = null, perChord = perChord),
            )
        }
        scope.launch {
            val levels = attempts.map { (_, attempt) ->
                try {
                    recordAttempt(attempt)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    null // the summary still shows
                }
            }
            _state.update { s ->
                s.copy(
                    summary = s.summary?.let { summary ->
                        summary.copy(
                            level = levels.first(),
                            perChord = summary.perChord.mapIndexed { i, c -> c.copy(level = levels[i]) },
                        )
                    },
                )
            }
        }
    }

    private fun onMicError(passNumber: Int, error: MicrophoneError) = guard.guarded {
        if (pass != passNumber) return
        stopPlaying()
        _state.value = readyState().copy(micError = error)
    }

    private fun stopPlaying(cancelTicker: Boolean = true) {
        pass++ // whatever the old listener still delivers is ignored
        startedAt = null
        listener = null
        if (cancelTicker) ticker?.cancel()
        ticker = null
        if (micOn) {
            detector.stop()
            micOn = false
        }
    }

    private fun newScorer() = StrumScorer(strumBeatSeconds, beatSeconds)

    private fun newEchoCheck() = TrackEchoCheck(track.countInSeconds, track.soundCheckSeconds, strumBeatSeconds.first())

    private fun readyState() = TimedStrumState(
        chordSymbol = track.bars.first().symbol,
        beatChords = beatChords.map { it.symbol },
        phase = TimedStrumState.Phase.READY,
        beats = List(strumBeatSeconds.size) { BeatResult.PENDING },
    )

    companion object {
        /** How often the track checks for missed beats and the end. */
        const val TICK_MILLIS = 50L

        /** The app's steady clock, in seconds, which the phone's own clock changes do not move. */
        fun monotonicSeconds(): () -> Double {
            val mark = TimeSource.Monotonic.markNow()
            return { mark.elapsedNow().inWholeNanoseconds / 1e9 }
        }
    }
}
