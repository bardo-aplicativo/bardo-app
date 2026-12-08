package app.bardo.tutoring.practice

import app.bardo.concurrency.guarded
import app.bardo.concurrency.newGuard
import app.bardo.domain.Chord
import app.bardo.domain.NoteMapper
import app.bardo.domain.audio.MicrophoneError
import app.bardo.domain.audio.PitchDetector
import app.bardo.domain.audio.PitchReading
import app.bardo.domain.audio.StringCheckResult
import app.bardo.domain.audio.StringStrikeListener
import app.bardo.learner.ChordAttempt
import app.bardo.learner.StringAttempt
import app.bardo.time.currentTimeMillis
import app.bardo.tutoring.MasteryLevel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.concurrent.Volatile

/**
 * Lesson 3, step 4 (CLAUDE.md, section 11): the student plays the chord string by string, from the
 * 6th to the 1st, and sees what came out right on each one. The screen calls the actions and shows
 * [state]; it never compares notes nor decides the result (docs/componentes.md, section 5).
 *
 * - The microphone stays open while the screen is in front ([start] / [pause]).
 * - Each string gets its own [StringStrikeListener]: one result per pluck.
 * - The first result of each string is what the BKT sees; "repeat" and "skip" are kept too.
 * - When every string was played, the attempt goes to [recordAttempt] (the learner model).
 *
 * - After [WRONG_IN_A_ROW_FOR_HELP] results in a row that are not right (repeats count), [ChordPracticeState.needsHelp]
 *   asks the screen to offer help (Figma "Lição-errado-final"); [dismissHelp] hides it.
 *
 * Not here yet (docs/componentes.md, section 3, pending): "Não consegui te ouvir" after a time
 * without plucks, and ending the activity after 60 s of silence.
 */
class ChordPracticeController(
    private val chord: Chord,
    private val detector: PitchDetector,
    private val scope: CoroutineScope,
    private val recordAttempt: suspend (ChordAttempt) -> MasteryLevel?,
    private val clock: () -> Long = ::currentTimeMillis,
) {
    private val guard = newGuard()

    private val targets = chord.playOrder
    private val firstResults = arrayOfNulls<StringCheckResult>(targets.size)

    private val _state = MutableStateFlow(initialState())
    val state: StateFlow<ChordPracticeState> = _state.asStateFlow()

    private var micOn = false
    private var wrongInARow = 0

    @Volatile
    private var strike: StringStrikeListener? = null

    /** Forwards every reading to the volume bar and to the current string, if any. */
    private val readings = object : PitchDetector.Listener {
        override fun onReading(reading: PitchReading) {
            _state.update { if (it.phase == ChordPracticeState.Phase.LISTENING) it.copy(levelDb = reading.levelDb) else it }
            strike?.onReading(reading)
        }

        override fun onError(error: MicrophoneError) = onMicError(error)
    }

    /** Opens the microphone and listens to the current string. The screen checks the permission first. */
    fun start() {
        guard.guarded {
            val s = _state.value
            if (s.phase == ChordPracticeState.Phase.FINISHED) return
            _state.update { it.copy(micError = null) }
            if (!micOn) {
                micOn = true // before start: an immediate error must not be lost
                detector.start(readings)
            }
            if (s.phase == ChordPracticeState.Phase.IDLE) listenToCurrent()
        }
    }

    /** Closes the microphone (screen left or went to the background). [start] goes on from the same string. */
    fun pause() {
        guard.guarded {
            closeMic()
            _state.update { if (it.phase == ChordPracticeState.Phase.LISTENING) it.copy(phase = ChordPracticeState.Phase.IDLE, levelDb = null) else it }
        }
    }

    /** "Próxima corda": after a result. */
    fun next() {
        guard.guarded {
            if (_state.value.phase != ChordPracticeState.Phase.SHOWING_RESULT) return
            advance()
        }
    }

    /** "Repetir esta corda": after a result. The first result stays as the one the BKT sees. */
    fun repeat() {
        guard.guarded {
            val index = _state.value.currentIndex ?: return
            if (_state.value.phase != ChordPracticeState.Phase.SHOWING_RESULT) return
            updateString(index) { it.copy(feedback = null, repeated = true) }
            listenToCurrent()
        }
    }

    /** "Pular": while waiting for the pluck. */
    fun skip() {
        guard.guarded {
            val index = _state.value.currentIndex ?: return
            if (_state.value.phase != ChordPracticeState.Phase.LISTENING) return
            updateString(index) { it.copy(skipped = true) }
            advance()
        }
    }

    /** "Tentar de novo": a new attempt from the 6th string. */
    fun restart() {
        guard.guarded {
            firstResults.fill(null)
            wrongInARow = 0
            _state.value = initialState()
            if (micOn) listenToCurrent()
        }
    }

    private fun onResult(index: Int, result: StringCheckResult) = guard.guarded {
        if (_state.value.currentIndex != index || _state.value.phase != ChordPracticeState.Phase.LISTENING) return@guarded
        strike = null
        if (firstResults[index] == null) firstResults[index] = result
        updateString(index) { it.copy(feedback = StringFeedback.from(result)) }
        wrongInARow = if (result is StringCheckResult.Correct) 0 else wrongInARow + 1
        _state.update {
            it.copy(phase = ChordPracticeState.Phase.SHOWING_RESULT, levelDb = null, needsHelp = wrongInARow >= WRONG_IN_A_ROW_FOR_HELP)
        }
    }

    /** "Quero continuar tentando" or "Preciso de ajuda!": hides the offer and counts again from zero. */
    fun dismissHelp() {
        guard.guarded {
            wrongInARow = 0
            _state.update { it.copy(needsHelp = false) }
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
                phase = if (it.phase == ChordPracticeState.Phase.LISTENING) ChordPracticeState.Phase.IDLE else it.phase,
            )
        }
    }

    private fun listenToCurrent() {
        val index = _state.value.currentIndex ?: return
        strike = StringStrikeListener(targets[index]) { onResult(index, it) }
        _state.update { it.copy(phase = if (micOn) ChordPracticeState.Phase.LISTENING else ChordPracticeState.Phase.IDLE) }
    }

    private fun advance() {
        val next = (_state.value.currentIndex ?: return) + 1
        if (next < targets.size) {
            _state.update { it.copy(currentIndex = next) }
            listenToCurrent()
        } else {
            finish()
        }
    }

    private fun finish() {
        closeMic()
        val strings = _state.value.strings
        val attempt = ChordAttempt(
            chordId = chord.id,
            strings = targets.mapIndexed { i, target ->
                StringAttempt(target.string, firstResults[i], strings[i].repeated, strings[i].skipped)
            },
            timestampMillis = clock(),
        )
        val correctStrings = firstResults.count { it is StringCheckResult.Correct }
        _state.update {
            it.copy(
                currentIndex = null,
                phase = ChordPracticeState.Phase.FINISHED,
                levelDb = null,
                summary = ChordPracticeState.Summary(correctStrings, targets.size, attempt.isCorrect, level = null),
            )
        }
        scope.launch {
            val level = try {
                recordAttempt(attempt)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                null // the attempt stays on the phone only if the learner model saved it; the summary still shows
            }
            _state.update { s -> s.copy(summary = s.summary?.copy(level = level)) }
        }
    }

    private fun closeMic() {
        strike = null
        if (micOn) {
            detector.stop()
            micOn = false
        }
    }

    private fun updateString(index: Int, change: (PracticeStringState) -> PracticeStringState) =
        _state.update { s -> s.copy(strings = s.strings.mapIndexed { i, str -> if (i == index) change(str) else str }) }

    private fun initialState() = ChordPracticeState(
        chordSymbol = chord.symbol,
        strings = targets.map {
            PracticeStringState(
                stringNumber = it.string.number,
                fret = it.fret,
                finger = it.finger,
                noteName = NoteMapper.fromFrequency(it.expectedFrequencyHz)?.solfege ?: it.string.openNote,
            )
        },
        currentIndex = 0,
        phase = ChordPracticeState.Phase.IDLE,
    )

    companion object {
        /**
         * Results in a row that are not right before the screen offers help ("Poxa, parece que você
         * errou muitas vezes."). **Provisional** (2026-12-07): to be reviewed with students.
         */
        const val WRONG_IN_A_ROW_FOR_HELP = 3
    }
}
