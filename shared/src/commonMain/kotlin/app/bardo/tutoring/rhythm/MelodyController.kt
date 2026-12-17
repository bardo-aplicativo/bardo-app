package app.bardo.tutoring.rhythm

import app.bardo.concurrency.guarded
import app.bardo.concurrency.newGuard
import app.bardo.domain.audio.MicrophoneError
import app.bardo.domain.audio.NoteOnset
import app.bardo.domain.audio.NoteOnsetListener
import app.bardo.domain.audio.PitchDetector
import app.bardo.domain.audio.PitchReading
import app.bardo.domain.audio.StringCheckResult
import app.bardo.domain.audio.StringChecker
import app.bardo.domain.audio.StrumEcho
import app.bardo.learner.StrumAttempt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.pow

/**
 * A melody that plays along in time, scrolling sideways (decided on 2026-12-15). The notes come along
 * the strings to the yellow line; the microphone hears each pluck ([NoteOnsetListener]) and
 * [StrumScorer] matches it to its note, with the same tolerance of time as the chords
 * ([StrumTiming]). A note is right when [StringChecker] says it is (the same tolerance as a string
 * of a chord). **Not in the BKT** (decided by the team on 2026-12-15): nothing is recorded.
 *
 * The clock works as in [TimedStrumController]: the sound's own time is turned into the track's.
 */
class MelodyController(
    private val track: MelodyTrack,
    private val detector: PitchDetector,
    private val scope: CoroutineScope,
    private val clock: () -> Double = TimedStrumController.monotonicSeconds(),
) {
    private val guard = newGuard()

    /** When each note comes, in seconds since the track started. */
    val noteSeconds: List<Double> = track.noteSeconds
    val countInSeconds: List<Double> = track.countInSeconds
    val beatSeconds: Double = track.beatSeconds
    val beatsPerMinute: Int = track.beatsPerMinute

    /** When the track is over: the last note, plus the time its check takes to arrive. */
    val endSeconds: Double = noteSeconds.last() + StrumTiming.TOLERANCE_SECONDS + RESULT_DELAY_SECONDS + 0.1

    private val _state = MutableStateFlow(readyState())
    val state: StateFlow<MelodyState> = _state.asStateFlow()

    private var scorer = newScorer()
    private var startedAt: Double? = null
    private var micOn = false
    private var ticker: Job? = null
    private var pass = 0
    private var echoCheck = newEchoCheck()
    private var listener: Listener? = null
    private val drifts = mutableListOf<Double>()

    fun songSeconds(): Double? = guard.guarded { startedAt?.let { clock() - it } }

    /** "Começar": the bar to get ready starts now, and the microphone opens. */
    fun start() {
        guard.guarded {
            if (_state.value.phase == TimedStrumState.Phase.PLAYING) return
            pass++
            scorer = newScorer()
            startedAt = clock()
            echoCheck = newEchoCheck()
            drifts.clear()
            _state.value = readyState().copy(phase = TimedStrumState.Phase.PLAYING)
            listen()
        }
    }

    /**
     * "Pausar" (since 2026-12-17; WCAG 2.2.2 and ISO 9241-110, the student controls the pace): the
     * microphone closes and the melody waits where it is. The notes already judged keep their result.
     */
    fun hold() {
        guard.guarded {
            val start = startedAt
            if (_state.value.phase != TimedStrumState.Phase.PLAYING || start == null) return
            val at = clock() - start
            stopPlaying()
            _state.update { it.copy(phase = TimedStrumState.Phase.READY, levelDb = null, pausedAtSeconds = at, resumeAtSeconds = null) }
        }
    }

    /**
     * "Continuar": the melody goes back [RESUME_LEAD_BARS] bar from where it stopped, so the student
     * gets ready again, and goes on. Notes already judged keep their result; one still waiting gets
     * its chance again.
     */
    fun resume() {
        guard.guarded {
            val at = _state.value.pausedAtSeconds ?: return
            if (_state.value.phase != TimedStrumState.Phase.READY) return
            val from = (at - RESUME_LEAD_BARS * track.beatsPerBar * beatSeconds).coerceAtLeast(0.0)
            pass++
            startedAt = clock() - from
            _state.update {
                it.copy(phase = TimedStrumState.Phase.PLAYING, pausedAtSeconds = null, resumeAtSeconds = at, micError = null)
            }
            listen()
        }
    }

    private fun listen() {
        micOn = true
        // After "Continuar" the track goes on from the middle: the echo measured at the start still holds.
        val newListener = Listener(pass).also { if (echoCheck.decided) it.useEcho(echoCheck.echo) }
        listener = newListener
        detector.start(newListener)
        val thisPass = pass
        ticker = scope.launch {
            while (isActive) {
                delay(TimedStrumController.TICK_MILLIS)
                if (!tick(thisPass)) break
            }
        }
    }

    /** The screen left: the pass ends with no result (a held pass too). */
    fun pause() {
        guard.guarded {
            val held = _state.value.pausedAtSeconds != null
            if (_state.value.phase != TimedStrumState.Phase.PLAYING && !held) return
            stopPlaying()
            _state.value = readyState()
        }
    }

    /** "Tentar de novo". */
    fun reset() {
        guard.guarded {
            stopPlaying()
            _state.value = readyState()
        }
    }

    private inner class Listener(private val passNumber: Int) : PitchDetector.Listener {
        private val onsets = NoteOnsetListener { onNote(it) }
        private var heard = 0L
        private var soundOffset = Double.POSITIVE_INFINITY

        override fun onReading(reading: PitchReading) {
            _state.update { if (it.phase == TimedStrumState.Phase.PLAYING && pass == passNumber) it.copy(levelDb = reading.levelDb) else it }
        }

        override fun onSamples(samples: FloatArray, count: Int, sampleRate: Int) {
            guard.guarded {
                heard += count
                soundOffset = minOf(soundOffset, clock() - heard.toDouble() / sampleRate)
                // Where the sound is in the song: the echo is decided here too, so it is never late for the first note.
                val start = startedAt
                val songNow = soundOffset + heard.toDouble() / sampleRate - StrumTiming.INPUT_LATENCY_SECONDS - (start ?: 0.0)
                if (pass == passNumber && start != null && echoCheck.decideAt(songNow)) useEcho(echoCheck.echo)
            }
            onsets.onSamples(samples, count, sampleRate)
        }

        /** The reference track heard alone: notes not louder than it are not the student's ([TrackEchoCheck]). */
        fun useEcho(echo: StrumEcho?) {
            onsets.echo = echo
        }

        override fun onError(error: MicrophoneError) = guard.guarded {
            if (pass != passNumber) return@guarded
            stopPlaying()
            _state.value = readyState().copy(micError = error)
        }

        private fun onNote(note: NoteOnset) {
            guard.guarded {
                val start = startedAt
                if (pass != passNumber || start == null || _state.value.phase != TimedStrumState.Phase.PLAYING) return
                val at = soundOffset + note.atSeconds - StrumTiming.INPUT_LATENCY_SECONDS - start
                if (echoCheck.heard(at, StrumEcho(note.levelDb))) return
                val nearest = noteSeconds.indices.minByOrNull { kotlin.math.abs(noteSeconds[it] - at) } ?: return
                if (note.underTrack) {
                    // Maybe only the track: not scored. Near a note, the screen asks to play louder or lower the volume.
                    if (kotlin.math.abs(noteSeconds[nearest] - at) <= track.shortestNoteSeconds / 2) _state.update { it.copy(trackTooLoud = true) }
                    return
                }
                val target = track.notes[nearest].target
                val right = StringChecker.check(target, PitchReading(inTune(note.frequencyHz, target.expectedFrequencyHz), 0.0)) is StringCheckResult.Correct
                scorer.play(at, right) ?: return
                _state.update { it.copy(notes = scorer.beats, trackTooLoud = false) }
            }
        }
    }

    /**
     * Since 2026-12-17: the melody has no tuning check before it, so a guitar tuned to itself but a
     * little low or high would make every note wrong. The notes heard near their target (within
     * [DRIFT_WINDOW_CENTS]) say how far the whole guitar is off; the next notes are compared after
     * taking that away, up to [MAX_DRIFT_CENTS]. A note a fret away is still wrong.
     */
    private fun inTune(heardHz: Double?, expectedHz: Double): Double? {
        heardHz ?: return null
        var cents = StringChecker.cents(heardHz, expectedHz)
        // The 6th string is often heard an octave up (CLAUDE.md, section 4).
        if (kotlin.math.abs(cents - 1200) < kotlin.math.abs(cents)) cents -= 1200
        val drift = drifts.sorted().let { it.getOrNull(it.size / 2) } ?: 0.0
        if (kotlin.math.abs(cents) <= DRIFT_WINDOW_CENTS) {
            drifts += cents
            if (drifts.size > DRIFT_NOTES) drifts.removeAt(0)
        }
        return heardHz * 2.0.pow(-drift.coerceIn(-MAX_DRIFT_CENTS, MAX_DRIFT_CENTS) / 1200)
    }

    private fun tick(passNumber: Int): Boolean = guard.guarded {
        val start = startedAt
        if (pass != passNumber || start == null || _state.value.phase != TimedStrumState.Phase.PLAYING) return false
        val now = clock() - start
        if (echoCheck.decideAt(now)) listener?.useEcho(echoCheck.echo)
        scorer.passTime(now)
        _state.update { it.copy(notes = scorer.beats) }
        if (now < endSeconds) return true
        stopPlaying(cancelTicker = false)
        val result = StrumAttempt(beats = noteSeconds.size, onTimeAndRight = scorer.onTimeAndRight)
        _state.update {
            it.copy(
                phase = TimedStrumState.Phase.FINISHED,
                notes = scorer.beats,
                levelDb = null,
                summary = MelodyState.Summary(result.onTimeAndRight, result.beats, result.isCorrect),
            )
        }
        false
    }

    private fun stopPlaying(cancelTicker: Boolean = true) {
        pass++
        startedAt = null
        listener = null
        if (cancelTicker) ticker?.cancel()
        ticker = null
        if (micOn) {
            detector.stop()
            micOn = false
        }
    }

    private fun newEchoCheck() = TrackEchoCheck(track.countInSeconds, track.soundCheckSeconds, noteSeconds.first())

    private fun newScorer() = StrumScorer(
        noteSeconds,
        track.shortestNoteSeconds,
        missedAfter = StrumTiming.TOLERANCE_SECONDS + RESULT_DELAY_SECONDS,
    )

    private fun readyState() = MelodyState(
        phase = TimedStrumState.Phase.READY,
        notes = List(noteSeconds.size) { BeatResult.PENDING },
    )

    companion object {
        /** The note of a pluck arrives about 0.15 s after it ([NoteOnsetListener]); a little margin on top. */
        const val RESULT_DELAY_SECONDS = 0.35

        /** PROVISIONAL. Notes this close to their target say how far the whole guitar is off. */
        const val DRIFT_WINDOW_CENTS = 50.0

        /** PROVISIONAL. The most the whole guitar may be off and still be checked (as in the strummed chord). */
        const val MAX_DRIFT_CENTS = 45.0

        /** How many recent notes say how far the guitar is off. */
        const val DRIFT_NOTES = 6

        /** How far "Continuar" goes back, in bars (provisional). */
        const val RESUME_LEAD_BARS = 1
    }
}
