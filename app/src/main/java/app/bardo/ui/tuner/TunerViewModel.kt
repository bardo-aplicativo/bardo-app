package app.bardo.ui.tuner

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.bardo.domain.GuitarString
import app.bardo.domain.audio.PitchDetectors
import app.bardo.domain.tuning.Tuner
import app.bardo.domain.tuning.TunerState
import kotlinx.coroutines.flow.StateFlow

/** Holds the [Tuner] for the screen. Every decision (cents, "Isso mesmo!", the 1 s delay) is in the Tuner. */
class TunerViewModel(private val tuner: Tuner) : ViewModel() {

    val state: StateFlow<TunerState> = tuner.state

    fun start() = tuner.start()
    fun pause() = tuner.pause()
    fun select(string: GuitarString) = tuner.select(string)

    override fun onCleared() = tuner.pause()

    companion object {
        val Factory = viewModelFactory {
            initializer { TunerViewModel(Tuner(PitchDetectors.microphone())) }
        }
    }
}
