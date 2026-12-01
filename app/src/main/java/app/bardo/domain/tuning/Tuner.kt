package app.bardo.domain.tuning

import app.bardo.domain.GuitarString
import app.bardo.domain.audio.PitchDetector
import app.bardo.domain.audio.PitchReading
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * The tuner: listens through a [PitchDetector] and says how far the chosen string is from standard
 * tuning. It is not a lesson and records nothing: no BKT, no attempt (CLAUDE.md, sections 5 and 11).
 *
 * @param clock milliseconds, for [TunerFilter]; tests pass their own.
 */
class Tuner(
    private val detector: PitchDetector,
    private val clock: () -> Long = System::currentTimeMillis,
    private val filter: TunerFilter = TunerFilter(),
) {
    private val _state = MutableStateFlow(TunerState())
    val state: StateFlow<TunerState> = _state.asStateFlow()

    private var micOn = false

    private val readings = PitchDetector.Listener { reading -> onReading(reading) }

    /** Opens the microphone. The screen checks the permission first. */
    @Synchronized
    fun start() {
        if (micOn) return
        detector.start(readings)
        micOn = true
    }

    /** Closes the microphone (screen left or went to the background). */
    @Synchronized
    fun pause() {
        if (micOn) detector.stop()
        micOn = false
        filter.reset()
        _state.value = _state.value.copy(cents = null)
    }

    /** A peg was tapped: tune [string] from now on. */
    @Synchronized
    fun select(string: GuitarString) {
        if (string == _state.value.string) return
        filter.reset()
        _state.value = TunerState(string = string)
    }

    @Synchronized
    private fun onReading(reading: PitchReading) {
        if (!micOn) return
        val current = _state.value
        val cents = reading.frequencyHz?.let { StringTuning.centsOff(it, current.string) }
        _state.value = current.copy(cents = filter.add(clock(), cents))
    }
}
