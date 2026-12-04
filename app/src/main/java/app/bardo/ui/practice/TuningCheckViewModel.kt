package app.bardo.ui.practice

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.bardo.domain.audio.PitchDetectors
import app.bardo.tutoring.practice.TuningCheckController
import app.bardo.tutoring.practice.TuningCheckState
import kotlinx.coroutines.flow.StateFlow

/** Holds the tuning check of lesson 3 for the screen. Every decision is in [TuningCheckController]. */
class TuningCheckViewModel(private val check: TuningCheckController) : ViewModel() {

    val state: StateFlow<TuningCheckState> = check.state

    fun start() = check.start()
    fun pause() = check.pause()
    fun checkAgain() = check.checkAgain()

    override fun onCleared() = check.pause()

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY])
                TuningCheckViewModel(TuningCheckController(PitchDetectors.microphone(app)))
            }
        }
    }
}
