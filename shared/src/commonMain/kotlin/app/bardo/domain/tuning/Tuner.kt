package app.bardo.domain.tuning

import app.bardo.concurrency.guarded
import app.bardo.concurrency.newGuard
import app.bardo.domain.GuitarString
import app.bardo.domain.audio.PitchDetector
import app.bardo.domain.audio.PitchReading
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.time.TimeSource

/**
 * The tuner: listens through a [PitchDetector] and says how far the chosen string is from standard
 * tuning. It is not a lesson and records nothing: no BKT, no attempt (CLAUDE.md, sections 5 and 11).
 *
 * @param clock milliseconds, for [TunerFilter] (only the time between readings matters); tests pass
 *   their own.
 */
class Tuner(
    private val detector: PitchDetector,
    private val clock: () -> Long = monotonicMillis(),
    private val filter: TunerFilter = TunerFilter(),
) {
    private val guard = newGuard()

    private val _state = MutableStateFlow(TunerState())
    val state: StateFlow<TunerState> = _state.asStateFlow()

    private var micOn = false

    private val readings = PitchDetector.Listener { reading -> onReading(reading) }

    /** Opens the microphone. The screen checks the permission first. */
    fun start() {
        guard.guarded {
            if (micOn) return
            detector.start(readings)
            micOn = true
        }
    }

    /** Closes the microphone (screen left or went to the background). */
    fun pause() {
        guard.guarded {
            if (micOn) detector.stop()
            micOn = false
            filter.reset()
            _state.value = _state.value.copy(cents = null)
        }
    }

    /** A peg was tapped: tune [string] from now on. */
    fun select(string: GuitarString) {
        guard.guarded {
            if (string == _state.value.string) return
            filter.reset()
            _state.value = TunerState(string = string)
        }
    }

    private fun onReading(reading: PitchReading) {
        guard.guarded {
            if (!micOn) return
            val current = _state.value
            val cents = reading.frequencyHz?.let { StringTuning.centsOff(it, current.string) }
            _state.value = current.copy(cents = filter.add(clock(), cents))
        }
    }
}

/** Milliseconds since the tuner was created, from a clock that never goes back (Android and iPhone). */
private fun monotonicMillis(): () -> Long {
    val start = TimeSource.Monotonic.markNow()
    return { start.elapsedNow().inWholeMilliseconds }
}
