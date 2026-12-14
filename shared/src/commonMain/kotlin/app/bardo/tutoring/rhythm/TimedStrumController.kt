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
 *   chord and the student listens; then they play together; then the student plays alone. In the
 *   rounds with sound the microphone stays closed (it would hear the app) and nothing is recorded.
 *   When a round with sound ends, the next one waits for "Começar".
 * - **The track and the speed** (revised in 2026-12-14): [TrackPlayer] plays [PlayAlong.track] on
 *   time, at the [PlayAlong.Speed] chosen before "Começar". With the microphone open, a strum heard
 *   right after one of the app's own sounds ([OWN_SOUND_AFTER_SECONDS]) is the microphone hearing
 *   the phone, and is left out.
 * - **The clock:** the round starts at [start]; [songSeconds] says where it is, for the screen to
 *   move the chords. The sound's own time is turned into the round's with the moment each piece of
 *   sound arrives (the earliest arrival, so a late delivery does not move the strums) minus
 *   [StrumTiming.INPUT_LATENCY_SECONDS].
 * - **The attempt:** the whole evaluated round is one attempt ([StrumAttempt]), right with 80% of the
 *   beats right and in time. It goes to [recordAttempt] (the learner model, the BKT) when it ends.
 * - **Pausing** (the screen left) ends the pass without an attempt: a pass in time cannot go on from the middle.
 */
class TimedStrumController(
    private val chord: Chord,
    private val detector: PitchDetector,
    private val scope: CoroutineScope,
    private val recordAttempt: suspend (ChordAttempt) -> MasteryLevel?,
    private val sound: TrackPlayer = TrackPlayer.NONE,
    firstRound: PlayAlong.Round = PlayAlong.Round.entries.first(),
    private val clock: () -> Double = monotonicSeconds(),
    private val timeMillis: () -> Long = ::currentTimeMillis,
) {
    private val guard = newGuard()

    private val _state = MutableStateFlow(readyState(firstRound, PlayAlong.Speed.NORMAL))
    val state: StateFlow<TimedStrumState> = _state.asStateFlow()

    private val round: PlayAlong.Round get() = _state.value.round
    private val speed: PlayAlong.Speed get() = _state.value.speed

    val beatSeconds: Double get() = speed.beatSeconds

    /** When each beat that asks for a strum comes in the current round, in seconds since the round started. */
    val strumBeatSeconds: List<Double> get() = PlayAlong.strumSeconds(round, speed)

    /**
     * When the current round is over: in a round with sound, the last strum rings for a beat; in the
     * evaluated one, the last beat plus the time its check takes to arrive.
     */
    val endSeconds: Double get() = endSeconds(round, speed)

    private var scorer = newScorer(firstRound, PlayAlong.Speed.NORMAL)
    private var track: List<PlayAlong.TrackEvent> = emptyList()
    private var nextEvent = 0
    private var bardoPlayed = 0
    private val ownSounds = mutableListOf<Double>()
    private var startedAt: Double? = null
    private var micOn = false
    private var ticker: Job? = null
    private var pass = 0

    /** Where the round is, in seconds since it started; null when not playing. */
    fun songSeconds(): Double? = guard.guarded { startedAt?.let { clock() - it } }

    /** The speed of the next round; only before "Começar". */
    fun setSpeed(newSpeed: PlayAlong.Speed) {
        guard.guarded {
            if (_state.value.phase != TimedStrumState.Phase.READY || newSpeed == speed) return
            _state.update { it.copy(speed = newSpeed) }
        }
    }

    /**
     * "Começar": the bar to get ready of the current round starts now, with its track. In the
     * evaluated round the microphone opens (the screen checks the permission first); in a round
     * with sound it stays closed.
     */
    fun start() {
        guard.guarded {
            if (_state.value.phase == TimedStrumState.Phase.PLAYING) return
            val round = round
            val speed = speed
            pass++
            scorer = newScorer(round, speed)
            track = PlayAlong.track(round, speed)
            nextEvent = 0
            bardoPlayed = 0
            ownSounds.clear()
            startedAt = clock()
            _state.value = readyState(round, speed).copy(phase = TimedStrumState.Phase.PLAYING)
            if (round.evaluated) {
                micOn = true // before start: an immediate error must not be lost
                detector.start(Listener(pass))
            }
            val thisPass = pass
            ticker = scope.launch {
                while (isActive) {
                    delay(TICK_MILLIS)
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
            _state.value = readyState(round, speed)
        }
    }

    /** "Tentar de novo" after the evaluated round: again, on your own, waiting for "Começar". */
    fun reset() = goTo(PlayAlong.Round.ON_YOUR_OWN)

    /** "Ouvir o Mi menor de novo": back to the first round, where the app plays the chord. */
    fun listenAgain() = goTo(PlayAlong.Round.entries.first())

    /** "Pular para a minha vez": straight to the evaluated round, without the rounds with sound. */
    fun skipToOwnTurn() = goTo(PlayAlong.Round.ON_YOUR_OWN)

    private fun goTo(round: PlayAlong.Round) {
        guard.guarded {
            stopPlaying()
            _state.value = readyState(round, speed)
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
                val at = heardAt(strum.atSeconds) - start
                if (isOwnSound(at)) return
                val beat = scorer.strum(at, strum.check) ?: return
                val beats = scorer.beats
                _state.update { it.copy(beats = beats, lastBeat = beat, streak = StrumStars.streak(beats)) }
            }
        }
    }

    /** The microphone hearing the phone play the track, not the student. */
    private fun isOwnSound(atSeconds: Double): Boolean =
        ownSounds.any { atSeconds - it in -OWN_SOUND_BEFORE_SECONDS..OWN_SOUND_AFTER_SECONDS }

    /** Moves the round on. Returns false when it is over. */
    private fun tick(passNumber: Int): Boolean = guard.guarded {
        val start = startedAt
        if (pass != passNumber || start == null || _state.value.phase != TimedStrumState.Phase.PLAYING) return false
        val now = clock() - start
        val round = round
        playDueSounds(round, now)
        if (round.evaluated) {
            scorer.passTime(now)
            val beats = scorer.beats
            _state.update { it.copy(beats = beats, streak = StrumStars.streak(beats)) }
        }
        if (now < endSeconds(round, speed)) return true
        if (round.evaluated) finish() else finishWithSound(round)
        false
    }

    /**
     * Plays every sound of the track that came. One that the ticker reached too late (the app was
     * busy) stays quiet rather than out of time; a chord still shows as played.
     */
    private fun playDueSounds(round: PlayAlong.Round, now: Double) {
        var chords = 0
        while (nextEvent < track.size && track[nextEvent].atSeconds <= now) {
            val event = track[nextEvent++]
            if (event.sound == PlayAlong.TrackSound.CHORD) chords++
            if (now - event.atSeconds > LATEST_SOUND_SECONDS) continue
            if (round.evaluated) ownSounds += event.atSeconds
            try {
                sound.play(event.sound)
            } catch (e: Exception) {
                // no sound this time; the round goes on
            }
        }
        if (chords > 0) {
            bardoPlayed += chords
            _state.update { s -> s.copy(beats = List(s.beats.size) { if (it < bardoPlayed) BeatResult.PLAYED_BY_BARDO else BeatResult.PENDING }) }
        }
    }

    /** A round with sound is over: the next round waits for "Começar". Nothing is recorded. */
    private fun finishWithSound(round: PlayAlong.Round) {
        stopPlaying(cancelTicker = false)
        _state.value = readyState(round.next ?: round, speed)
    }

    private fun finish() {
        stopPlaying(cancelTicker = false)
        val beats = scorer.beats
        val strums = StrumAttempt(beats = beats.size, onTimeAndRight = scorer.onTimeAndRight)
        val attempt = ChordAttempt(chordId = chord.id, strings = emptyList(), timestampMillis = timeMillis(), strums = strums)
        _state.update {
            it.copy(
                phase = TimedStrumState.Phase.FINISHED,
                beats = beats,
                levelDb = null,
                summary = TimedStrumState.Summary(
                    onTimeAndRight = strums.onTimeAndRight,
                    beats = strums.beats,
                    correct = strums.isCorrect,
                    level = null,
                    bestStreak = StrumStars.bestStreak(beats),
                ),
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
        _state.value = readyState(round, speed).copy(micError = error)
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

    private fun newScorer(round: PlayAlong.Round, speed: PlayAlong.Speed) =
        StrumScorer(PlayAlong.strumSeconds(round, speed), speed.beatSeconds)

    private fun endSeconds(round: PlayAlong.Round, speed: PlayAlong.Speed): Double {
        val last = PlayAlong.strumSeconds(round, speed).last()
        return if (round.evaluated) {
            last + StrumTiming.TOLERANCE_SECONDS + StrumTiming.RESULT_DELAY_SECONDS + 0.1
        } else {
            last + speed.beatSeconds
        }
    }

    private fun readyState(round: PlayAlong.Round, speed: PlayAlong.Speed) = TimedStrumState(
        chordSymbol = chord.symbol,
        round = round,
        speed = speed,
        phase = TimedStrumState.Phase.READY,
        beats = List(round.strumBeats) { BeatResult.PENDING },
    )

    companion object {
        /** How often the round plays its due sounds and checks for missed beats and the end: the sounds must come on time. */
        const val TICK_MILLIS = 5L

        /** A sound that would come this much after its time is not played. */
        const val LATEST_SOUND_SECONDS = 0.08

        /**
         * PROVISIONAL (2026-12-14). With the microphone open, a strum heard from this long before
         * one of the app's own sounds to [OWN_SOUND_AFTER_SECONDS] after it is the phone's speaker,
         * not the student. "After" covers the time the phone takes to play a sound (to be measured
         * on real phones); a Bluetooth speaker can take longer.
         */
        const val OWN_SOUND_BEFORE_SECONDS = 0.05
        const val OWN_SOUND_AFTER_SECONDS = 0.30

        /** The app's steady clock, in seconds, which the phone's own clock changes do not move. */
        fun monotonicSeconds(): () -> Double {
            val mark = TimeSource.Monotonic.markNow()
            return { mark.elapsedNow().inWholeNanoseconds / 1e9 }
        }
    }
}
