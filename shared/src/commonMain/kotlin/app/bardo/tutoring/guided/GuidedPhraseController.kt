package app.bardo.tutoring.guided

import app.bardo.concurrency.guarded
import app.bardo.concurrency.newGuard
import app.bardo.tutoring.guided.GuidedPhraseState.Mode
import app.bardo.tutoring.guided.GuidedPhraseState.Status
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.time.TimeSource

/**
 * The free study of a phrase (CLAUDE.md, section 18), in two modes:
 *
 * - **Ouvir**: the recording plays and the lesson follows where it is ([PhraseMedia.positionMillis]),
 *   read again after every pause, seek or repeat, never counted by frames. Speeds of 0.5×, 0.75× and 1×.
 * - **Praticar**: the recording stops and the microphone opens only on [startPractice]; each note waits
 *   for its pitch ([PhrasePractice]), with no hurry. Nothing is recorded or sent, and nothing goes to the
 *   student model: this exercise never counts as an attempt nor changes the mastery of a chord.
 *
 * The microphone closes when practice pauses, the mode changes, the screen is hidden or the lesson ends.
 */
class GuidedPhraseController(
    val phrase: GuidedPhrase,
    private val scope: CoroutineScope,
    private val openMicrophone: () -> Flow<Double?>,
    private val clockMillis: () -> Long = monotonicMillis(),
) {
    private val melody = phrase.melody
    private val guard = newGuard()
    private val practice = PhrasePractice(melody)
    private var media: PhraseMedia? = null
    private var ticker: Job? = null
    private var listening: Job? = null
    private var pass = 0

    private val _state = MutableStateFlow(GuidedPhraseState(status = Status.LOADING))
    val state: StateFlow<GuidedPhraseState> = _state.asStateFlow()

    /** The recording is ready ([media]) or could not be opened (null): "Praticar" works either way. */
    fun attach(media: PhraseMedia?) {
        guard.guarded {
            this.media = media
            media?.setSpeed(_state.value.speed.factor)
            _state.update {
                it.copy(
                    mediaReady = media != null,
                    status = when {
                        it.status != Status.LOADING -> it.status
                        media == null -> Status.MEDIA_UNAVAILABLE
                        else -> Status.LISTEN_READY
                    },
                )
            }
        }
    }

    fun setMode(mode: Mode) {
        guard.guarded {
            if (_state.value.mode == mode) return
            stopListening()
            stopPlaying()
            practice.goTo(_state.value.index)
            _state.update {
                it.copy(
                    mode = mode,
                    heard = null,
                    micError = null,
                    status = when {
                        mode == Mode.PRACTICE -> Status.PRACTICE_READY
                        it.mediaReady -> Status.LISTEN_READY
                        else -> Status.MEDIA_UNAVAILABLE
                    },
                )
            }
        }
    }

    /** "Ouvir" / "Pausar". */
    fun togglePlay() { guard.guarded { if (_state.value.playing) pause() else play() } }

    fun play() {
        guard.guarded {
            val media = media ?: return
            if (_state.value.mode != Mode.LISTEN || _state.value.playing) return
            val from = _state.value.beat.takeIf { it < melody.endBeat } ?: 0.0
            media.setSpeed(_state.value.speed.factor)
            media.seekTo(phrase.positionAt(from))
            media.play()
            _state.update { it.copy(playing = true, beat = from, index = melody.indexAt(from), status = Status.PLAYING) }
            startTicker()
        }
    }

    fun pause() {
        guard.guarded {
            if (!_state.value.playing) return
            stopPlaying()
            _state.update { it.copy(status = Status.PAUSED) }
        }
    }

    fun setSpeed(speed: PhraseSpeed) {
        guard.guarded {
            media?.setSpeed(speed.factor)
            _state.update { it.copy(speed = speed) }
        }
    }

    fun toggleRepeat() { guard.guarded { _state.update { it.copy(repeat = !it.repeat) } } }

    fun previous() = goTo(_state.value.index - 1)
    fun next() = goTo(_state.value.index + 1)
    fun restart() = goTo(0)

    /** Shows the note [index] (Anterior, Próxima, Início). In "Praticar" the microphone stays as it is and waits for that note. */
    fun goTo(index: Int) {
        guard.guarded {
            val i = index.coerceIn(melody.notes.indices)
            stopPlaying()
            practice.goTo(i)
            val beat = melody.notes[i].beat
            media?.seekTo(phrase.positionAt(beat))
            _state.update {
                it.copy(
                    beat = beat,
                    index = i,
                    heard = null,
                    status = when {
                        it.practicing -> Status.PRACTICE_WAITING
                        else -> Status.NOTE_SELECTED
                    },
                )
            }
        }
    }

    /** "Começar a praticar": the recording stops and the microphone opens (the permission is the screen's). */
    fun startPractice() {
        guard.guarded {
            if (_state.value.mode != Mode.PRACTICE || _state.value.practicing) return
            stopPlaying()
            if (practice.finished) practice.goTo(0) else practice.goTo(_state.value.index)
            val thisPass = ++pass
            _state.update {
                it.copy(
                    practicing = true,
                    micError = null,
                    heard = null,
                    index = practice.index,
                    beat = melody.notes[practice.index].beat,
                    status = Status.PRACTICE_WAITING,
                )
            }
            listening = scope.launch {
                try {
                    openMicrophone().collect { hz -> onReading(thisPass, hz) }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: MicrophoneStoppedException) {
                    onMicrophoneStopped(thisPass, e)
                } catch (e: Exception) {
                    onMicrophoneStopped(thisPass, null)
                }
            }
        }
    }

    /** "Pausar a prática": the microphone closes. */
    fun stopPractice() {
        guard.guarded {
            if (!_state.value.practicing) return
            stopListening()
            _state.update { it.copy(status = Status.PRACTICE_PAUSED, heard = null) }
        }
    }

    /** The screen left or went to the background: the recording pauses and the microphone closes. */
    fun onHidden() {
        guard.guarded {
            if (_state.value.playing) pause()
            if (_state.value.practicing) stopPractice()
        }
    }

    fun release() {
        guard.guarded {
            stopListening()
            stopPlaying()
            media?.release()
            media = null
        }
    }

    private fun onReading(thisPass: Int, frequencyHz: Double?) {
        guard.guarded {
            if (thisPass != pass || !_state.value.practicing) return
            val target = practice.index
            val completed = practice.onReading(frequencyHz, clockMillis())
            _state.update {
                it.copy(
                    index = practice.index,
                    beat = melody.notes[practice.index].beat,
                    // Silence keeps the last sound heard on screen (no flicker); a new note clears it.
                    heard = when {
                        completed || target != practice.index -> null
                        frequencyHz == null -> it.heard
                        else -> GuidedPhraseState.Heard(frequencyHz, practice.lastCents)
                    },
                    status = when {
                        practice.finished -> Status.PRACTICE_FINISHED
                        completed -> Status.PRACTICE_NOTE_RIGHT
                        target != practice.index -> Status.PRACTICE_NOTE_RIGHT
                        else -> it.status
                    },
                )
            }
            if (practice.finished) {
                stopListening()
                _state.update { it.copy(beat = melody.endBeat) }
            }
        }
    }

    private fun onMicrophoneStopped(thisPass: Int, e: MicrophoneStoppedException?) {
        guard.guarded {
            if (thisPass != pass) return
            listening = null
            _state.update { it.copy(practicing = false, heard = null, micError = e?.error, status = Status.MIC_STOPPED) }
        }
    }

    private fun startTicker() {
        ticker?.cancel()
        ticker = scope.launch {
            while (isActive) {
                delay(TICK_MILLIS)
                if (!tick()) break
            }
        }
    }

    /** Reads where the recording is; false when it stopped. */
    private fun tick(): Boolean {
        return guard.guarded {
            val media = media ?: return false
            if (!_state.value.playing) return false
            val reachedEnd = media.hasEnded || !media.isPlaying
            if (!reachedEnd) {
                val beat = phrase.beatAt(media.positionMillis)
                _state.update { it.copy(beat = beat, index = melody.indexAt(beat)) }
                return true
            }
            val duration = media.durationMillis
            val endedEarly = duration != null && phrase.endsEarly(duration) ||
                phrase.beatAt(media.positionMillis) < melody.endBeat - END_BEATS_SLACK
            when {
                endedEarly -> {
                    stopPlaying()
                    _state.update { it.copy(status = Status.MEDIA_ENDED_EARLY) }
                    false
                }
                _state.value.repeat -> {
                    media.seekTo(phrase.positionAt(0.0))
                    media.play()
                    _state.update { it.copy(beat = 0.0, index = 0) }
                    true
                }
                else -> {
                    stopPlaying()
                    _state.update { it.copy(beat = melody.endBeat, index = melody.notes.lastIndex, status = Status.LISTEN_FINISHED) }
                    false
                }
            }
        }
    }

    private fun stopPlaying() {
        ticker?.cancel()
        ticker = null
        if (!_state.value.playing) return
        val media = media
        media?.pause()
        // the lesson stays where the recording stopped, read from the player itself
        val beat = media?.let { phrase.beatAt(it.positionMillis) } ?: _state.value.beat
        _state.update { it.copy(playing = false, beat = beat, index = melody.indexAt(beat)) }
    }

    private fun stopListening() {
        pass++
        listening?.cancel()
        listening = null
        _state.update { it.copy(practicing = false, heard = null) }
    }

    companion object {
        /** How often "Ouvir" reads where the recording is. */
        const val TICK_MILLIS = 16L

        /** A recording that stops this close to the end of the last note still counts as complete. */
        const val END_BEATS_SLACK = 0.1

        fun monotonicMillis(): () -> Long {
            val start = TimeSource.Monotonic.markNow()
            return { start.elapsedNow().inWholeMilliseconds }
        }
    }
}
