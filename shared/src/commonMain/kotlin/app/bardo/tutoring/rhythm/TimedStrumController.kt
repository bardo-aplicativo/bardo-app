package app.bardo.tutoring.rhythm

import app.bardo.concurrency.guarded
import app.bardo.concurrency.newGuard
import app.bardo.domain.Chord
import app.bardo.domain.audio.ChordStrumListener
import app.bardo.domain.audio.MicrophoneError
import app.bardo.domain.audio.PitchDetector
import app.bardo.domain.audio.PitchReading
import app.bardo.domain.audio.Strum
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
 */
class TimedStrumController(
    private val chord: Chord,
    private val detector: PitchDetector,
    private val scope: CoroutineScope,
    private val recordAttempt: suspend (ChordAttempt) -> MasteryLevel?,
    private val clock: () -> Double = monotonicSeconds(),
    private val timeMillis: () -> Long = ::currentTimeMillis,
) {
    private val guard = newGuard()

    val beatSeconds: Double = PlayAlong.BEAT_MILLIS / 1000.0
    private val countInBeats = PlayAlong.COUNT_IN_BARS * PlayAlong.BEATS_PER_BAR

    /** When each beat that asks for a strum comes, in seconds since the track started. */
    val strumBeatSeconds: List<Double> = (countInBeats until PlayAlong.TOTAL_BEATS).map { it * beatSeconds }

    /** When the track is over: the last beat, plus the time its check takes to arrive. */
    val endSeconds: Double = strumBeatSeconds.last() + StrumTiming.TOLERANCE_SECONDS + StrumTiming.RESULT_DELAY_SECONDS + 0.1

    private val _state = MutableStateFlow(readyState())
    val state: StateFlow<TimedStrumState> = _state.asStateFlow()

    private var scorer = newScorer()
    private var startedAt: Double? = null
    private var micOn = false
    private var ticker: Job? = null
    private var pass = 0

    /** Where the track is, in seconds since it started (negative never); null when not playing. */
    fun songSeconds(): Double? = guard.guarded { startedAt?.let { clock() - it } }

    /** "Começar": the bar to get ready starts now, and the microphone opens. The screen checks the permission first. */
    fun start() {
        guard.guarded {
            if (_state.value.phase == TimedStrumState.Phase.PLAYING) return
            pass++
            scorer = newScorer()
            startedAt = clock()
            _state.value = readyState().copy(phase = TimedStrumState.Phase.PLAYING)
            micOn = true // before start: an immediate error must not be lost
            detector.start(Listener(pass))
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
        private val strums = ChordStrumListener(chord) { onStrum(passNumber, it) }
        private var heard = 0L
        private var soundOffset = Double.POSITIVE_INFINITY

        override fun onReading(reading: PitchReading) {
            _state.update { if (it.phase == TimedStrumState.Phase.PLAYING && pass == passNumber) it.copy(levelDb = reading.levelDb) else it }
        }

        override fun onSamples(samples: FloatArray, count: Int, sampleRate: Int) {
            guard.guarded {
                heard += count
                soundOffset = minOf(soundOffset, clock() - heard.toDouble() / sampleRate)
            }
            strums.onSamples(samples, count, sampleRate)
        }

        /** When the sound [atSeconds] into the microphone stream was heard, on the app's clock. */
        fun heardAt(atSeconds: Double): Double = soundOffset + atSeconds - StrumTiming.INPUT_LATENCY_SECONDS

        override fun onError(error: MicrophoneError) = onMicError(passNumber, error)

        private fun onStrum(passNumber: Int, strum: Strum) {
            guard.guarded {
                val start = startedAt
                if (pass != passNumber || start == null || _state.value.phase != TimedStrumState.Phase.PLAYING) return
                val beat = scorer.strum(heardAt(strum.atSeconds) - start, strum.check) ?: return
                _state.update { it.copy(beats = scorer.beats, lastBeat = beat) }
            }
        }
    }

    /** Moves the track on. Returns false when the pass is over. */
    private fun tick(passNumber: Int): Boolean = guard.guarded {
        val start = startedAt
        if (pass != passNumber || start == null || _state.value.phase != TimedStrumState.Phase.PLAYING) return false
        val now = clock() - start
        scorer.passTime(now)
        _state.update { it.copy(beats = scorer.beats) }
        if (now < endSeconds) return true
        finish()
        false
    }

    private fun finish() {
        stopPlaying(cancelTicker = false)
        val strums = StrumAttempt(beats = strumBeatSeconds.size, onTimeAndRight = scorer.onTimeAndRight)
        val attempt = ChordAttempt(chordId = chord.id, strings = emptyList(), timestampMillis = timeMillis(), strums = strums)
        _state.update {
            it.copy(
                phase = TimedStrumState.Phase.FINISHED,
                beats = scorer.beats,
                levelDb = null,
                summary = TimedStrumState.Summary(strums.onTimeAndRight, strums.beats, strums.isCorrect, level = null),
            )
        }
        scope.launch {
            val level = try {
                recordAttempt(attempt)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                null // the summary still shows
            }
            _state.update { s -> s.copy(summary = s.summary?.copy(level = level)) }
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
        if (cancelTicker) ticker?.cancel()
        ticker = null
        if (micOn) {
            detector.stop()
            micOn = false
        }
    }

    private fun newScorer() = StrumScorer(strumBeatSeconds, beatSeconds)

    private fun readyState() = TimedStrumState(
        chordSymbol = chord.symbol,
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
