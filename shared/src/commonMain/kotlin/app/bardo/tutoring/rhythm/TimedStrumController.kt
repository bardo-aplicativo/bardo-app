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
 * along the guitar neck on the beat of [PlayAlong] (one bar to get ready, then one strum down per
 * beat) and the student strums it in time. The microphone hears each strum ([ChordStrumListener])
 * and [StrumScorer] matches it to its beat.
 *
 * - **The rounds** (revised in 2026-12-10, [PlayAlong.Round]): first the app plays the reference
 *   chord ([ReferenceSound]) on every beat and the student listens; then they play together; then
 *   the student plays alone. In the rounds with sound the microphone stays closed (it would hear
 *   the app) and nothing is recorded. When a round with sound ends, the next one waits for "Começar".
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
    private val sound: ReferenceSound = ReferenceSound.NONE,
    firstRound: PlayAlong.Round = PlayAlong.Round.entries.first(),
    private val clock: () -> Double = monotonicSeconds(),
    private val timeMillis: () -> Long = ::currentTimeMillis,
) {
    private val guard = newGuard()

    val beatSeconds: Double = PlayAlong.BEAT_MILLIS / 1000.0

    private val _state = MutableStateFlow(readyState(firstRound))
    val state: StateFlow<TimedStrumState> = _state.asStateFlow()

    private val round: PlayAlong.Round get() = _state.value.round

    /** When each beat that asks for a strum comes in the current round, in seconds since the round started. */
    val strumBeatSeconds: List<Double> get() = PlayAlong.strumSeconds(round)

    /**
     * When the current round is over: in a round with sound, the last strum rings for a beat; in the
     * evaluated one, the last beat plus the time its check takes to arrive.
     */
    val endSeconds: Double get() = endSeconds(round)

    private var scorer = newScorer(firstRound)
    private var bardoPlayed = 0
    private var startedAt: Double? = null
    private var micOn = false
    private var ticker: Job? = null
    private var pass = 0

    /** Where the track is, in seconds since it started (negative never); null when not playing. */
    fun songSeconds(): Double? = guard.guarded { startedAt?.let { clock() - it } }

    /**
     * "Começar": the bar to get ready of the current round starts now. In the evaluated round the
     * microphone opens (the screen checks the permission first); in a round with sound it stays closed.
     */
    fun start() {
        guard.guarded {
            if (_state.value.phase == TimedStrumState.Phase.PLAYING) return
            val round = round
            pass++
            scorer = newScorer(round)
            bardoPlayed = 0
            startedAt = clock()
            _state.value = readyState(round).copy(phase = TimedStrumState.Phase.PLAYING)
            if (round.evaluated) {
                micOn = true // before start: an immediate error must not be lost
                detector.start(Listener(pass))
            }
            val thisPass = pass
            val every = if (round.withSound) SOUND_TICK_MILLIS else TICK_MILLIS
            ticker = scope.launch {
                while (isActive) {
                    delay(every)
                    if (!tick(thisPass)) break
                }
            }
        }
    }

    /** The screen left or went to the background: the round stops (with no attempt) and waits to start again. */
    fun pause() {
        guard.guarded {
            if (_state.value.phase != TimedStrumState.Phase.PLAYING) return
            stopPlaying()
            _state.value = readyState(round)
        }
    }

    /** "Tentar de novo" after the evaluated round: again, on your own, waiting for "Começar". */
    fun reset() = goTo(PlayAlong.Round.ON_YOUR_OWN)

    /** "Ouvir de novo": back to the first round, where the app plays the chord. */
    fun listenAgain() = goTo(PlayAlong.Round.entries.first())

    /** "Pular para a minha vez": straight to the evaluated round, without the rounds with sound. */
    fun skipToOwnTurn() = goTo(PlayAlong.Round.ON_YOUR_OWN)

    private fun goTo(round: PlayAlong.Round) {
        guard.guarded {
            stopPlaying()
            _state.value = readyState(round)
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
        val round = round
        if (round.withSound) {
            playDueStrums(round, now)
        } else {
            scorer.passTime(now)
            _state.update { it.copy(beats = scorer.beats) }
        }
        if (now < endSeconds(round)) return true
        if (round.evaluated) finish() else finishWithSound(round)
        false
    }

    /**
     * Strums the reference chord on every beat that came. A beat that the ticker reached too late
     * (the app was busy) goes quiet rather than out of time, but still shows as played.
     */
    private fun playDueStrums(round: PlayAlong.Round, now: Double) {
        val beats = PlayAlong.strumSeconds(round)
        var changed = false
        while (bardoPlayed < beats.size && beats[bardoPlayed] <= now) {
            if (now - beats[bardoPlayed] <= LATEST_SOUND_SECONDS) {
                try {
                    sound.strum()
                } catch (e: Exception) {
                    // no sound this beat; the round goes on
                }
            }
            bardoPlayed++
            changed = true
        }
        if (changed) _state.update { s -> s.copy(beats = List(s.beats.size) { if (it < bardoPlayed) BeatResult.PLAYED_BY_BARDO else BeatResult.PENDING }) }
    }

    /** A round with sound is over: the next round waits for "Começar". Nothing is recorded. */
    private fun finishWithSound(round: PlayAlong.Round) {
        stopPlaying(cancelTicker = false)
        _state.value = readyState(round.next ?: round)
    }

    private fun finish() {
        stopPlaying(cancelTicker = false)
        val strums = StrumAttempt(beats = PlayAlong.strumSeconds(PlayAlong.Round.ON_YOUR_OWN).size, onTimeAndRight = scorer.onTimeAndRight)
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
        _state.value = readyState(round).copy(micError = error)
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

    private fun newScorer(round: PlayAlong.Round) = StrumScorer(PlayAlong.strumSeconds(round), beatSeconds)

    private fun endSeconds(round: PlayAlong.Round): Double {
        val last = PlayAlong.strumSeconds(round).last()
        return if (round.evaluated) last + StrumTiming.TOLERANCE_SECONDS + StrumTiming.RESULT_DELAY_SECONDS + 0.1 else last + beatSeconds
    }

    private fun readyState(round: PlayAlong.Round) = TimedStrumState(
        chordSymbol = chord.symbol,
        round = round,
        phase = TimedStrumState.Phase.READY,
        beats = List(round.strumBeats) { BeatResult.PENDING },
    )

    companion object {
        /** How often the track checks for missed beats and the end. */
        const val TICK_MILLIS = 50L

        /** How often a round with sound checks for the next beat: the strum must come on the beat. */
        const val SOUND_TICK_MILLIS = 5L

        /** A reference strum that would come this much after its beat is not played. */
        const val LATEST_SOUND_SECONDS = 0.08

        /** The app's steady clock, in seconds, which the phone's own clock changes do not move. */
        fun monotonicSeconds(): () -> Double {
            val mark = TimeSource.Monotonic.markNow()
            return { mark.elapsedNow().inWholeNanoseconds / 1e9 }
        }
    }
}
