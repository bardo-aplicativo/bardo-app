package app.bardo.tutoring.practice

import app.bardo.concurrency.guarded
import app.bardo.concurrency.newGuard
import app.bardo.domain.GuitarString
import app.bardo.domain.NoteMapper
import app.bardo.domain.StringTarget
import app.bardo.domain.audio.MicrophoneError
import app.bardo.domain.audio.PitchDetector
import app.bardo.domain.audio.PitchReading
import app.bardo.domain.audio.StringCheckResult
import app.bardo.domain.audio.StringErrorType
import app.bardo.domain.audio.StringStrikeListener
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.concurrent.Volatile

/**
 * Lesson 3, step 2 (CLAUDE.md, section 11): before the chord, the student plays the six open strings,
 * from the 6th to the 1st, and the app says which ones are out of tune.
 *
 * - **In tune:** the same rule as a correct string (30 cents, provisional) with the 6th string octave
 *   rule, through [StringStrikeListener] and the `StringChecker`.
 * - **No clear note:** the student plays the same string again; it is not counted as out of tune.
 * - **Out of tune:** after the six strings, the screen lists them and asks to tune with a tuner from
 *   outside the app. "Conferir de novo" checks only the strings that were out of tune.
 * - **No skipping:** [TuningCheckState.Phase.PASSED] only when all six are in tune.
 * - **Not an attempt:** nothing goes to the BKT or the attempt history.
 */
class TuningCheckController(private val detector: PitchDetector) {
    private val guard = newGuard()

    private val targets = GuitarString.entries.map { StringTarget.Play(it, fret = 0, finger = null) }

    private val _state = MutableStateFlow(
        TuningCheckState(
            strings = targets.map {
                TuningCheckString(it.string.number, NoteMapper.fromFrequency(it.expectedFrequencyHz)?.solfege ?: it.string.openNote)
            },
            currentIndex = 0,
            phase = TuningCheckState.Phase.IDLE,
        ),
    )
    val state: StateFlow<TuningCheckState> = _state.asStateFlow()

    private var micOn = false

    @Volatile
    private var strike: StringStrikeListener? = null

    private val readings = object : PitchDetector.Listener {
        override fun onReading(reading: PitchReading) {
            _state.update { if (it.phase == TuningCheckState.Phase.LISTENING) it.copy(levelDb = reading.levelDb) else it }
            strike?.onReading(reading)
        }

        override fun onError(error: MicrophoneError) = onMicError(error)

        // The raw sound too: the string check also looks at the spectrum (StringStrikeListener).
        override fun onSamples(samples: FloatArray, count: Int, sampleRate: Int) {
            strike?.onSamples(samples, count, sampleRate)
        }
    }

    /** Opens the microphone and listens to the current string. The screen checks the permission first. */
    fun start() {
        guard.guarded {
            val phase = _state.value.phase
            if (phase == TuningCheckState.Phase.PASSED || phase == TuningCheckState.Phase.NEEDS_TUNING) return
            _state.update { it.copy(micError = null) }
            openMic()
            listenToCurrent()
        }
    }

    /** Closes the microphone. [start] goes on from the same string. */
    fun pause() {
        guard.guarded {
            closeMic()
            _state.update { if (it.phase == TuningCheckState.Phase.LISTENING) it.copy(phase = TuningCheckState.Phase.IDLE, levelDb = null) else it }
        }
    }

    /** "Conferir de novo": after tuning, check again the strings that were out of tune. */
    fun checkAgain() {
        guard.guarded {
            if (_state.value.phase != TuningCheckState.Phase.NEEDS_TUNING) return
            val strings = _state.value.strings.map {
                if (it.status == TuningStatus.OUT_OF_TUNE) it.copy(status = TuningStatus.NOT_CHECKED) else it
            }
            _state.update { it.copy(strings = strings, currentIndex = nextToCheck(strings, from = 0), phase = TuningCheckState.Phase.IDLE) }
            openMic()
            listenToCurrent()
        }
    }

    private fun onResult(index: Int, result: StringCheckResult) = guard.guarded {
        val s = _state.value
        if (s.currentIndex != index || s.phase != TuningCheckState.Phase.LISTENING) return@guarded
        if (result is StringCheckResult.Wrong && result.type == StringErrorType.MUTED) {
            _state.update { it.copy(noClearNote = true) }
            listenToCurrent(keepNoClearNote = true)
            return@guarded
        }
        val status = if (result is StringCheckResult.Correct) TuningStatus.IN_TUNE else TuningStatus.OUT_OF_TUNE
        val strings = s.strings.mapIndexed { i, str -> if (i == index) str.copy(status = status) else str }
        val next = nextToCheck(strings, from = index + 1)
        if (next != null) {
            _state.update { it.copy(strings = strings, currentIndex = next, noClearNote = false) }
            listenToCurrent()
        } else {
            strike = null
            closeMic()
            val allInTune = strings.all { it.status == TuningStatus.IN_TUNE }
            _state.update {
                it.copy(
                    strings = strings,
                    currentIndex = null,
                    noClearNote = false,
                    levelDb = null,
                    phase = if (allInTune) TuningCheckState.Phase.PASSED else TuningCheckState.Phase.NEEDS_TUNING,
                )
            }
        }
    }

    /** The microphone stopped: the screen shows the error and the student can try again. */
    private fun onMicError(error: MicrophoneError) = guard.guarded {
        if (!micOn) return@guarded
        micOn = false
        _state.update {
            it.copy(
                micError = error,
                levelDb = null,
                phase = if (it.phase == TuningCheckState.Phase.LISTENING) TuningCheckState.Phase.IDLE else it.phase,
            )
        }
    }

    private fun listenToCurrent(keepNoClearNote: Boolean = false) {
        val index = _state.value.currentIndex ?: return
        strike = StringStrikeListener(targets[index]) { onResult(index, it) }
        _state.update {
            it.copy(
                phase = if (micOn) TuningCheckState.Phase.LISTENING else TuningCheckState.Phase.IDLE,
                noClearNote = keepNoClearNote && it.noClearNote,
            )
        }
    }

    private fun nextToCheck(strings: List<TuningCheckString>, from: Int): Int? =
        (from until strings.size).firstOrNull { strings[it].status == TuningStatus.NOT_CHECKED }

    private fun openMic() {
        if (!micOn) {
            micOn = true // before start: an immediate error must not be lost
            detector.start(readings)
        }
    }

    private fun closeMic() {
        strike = null
        if (micOn) {
            detector.stop()
            micOn = false
        }
    }
}
