package app.bardo.ui.practice

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.bardo.tutoring.rhythm.EMinorTimedStrum
import app.bardo.tutoring.rhythm.TimedStrumController
import app.bardo.tutoring.rhythm.TimedStrumState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.StateFlow

/** Holds the lesson that scrolls sideways for the screen. Every decision is in [TimedStrumController] (Tutoring). */
class TimedStrumViewModel(createController: (CoroutineScope) -> TimedStrumController) : ViewModel() {

    private val controller = createController(viewModelScope)

    val state: StateFlow<TimedStrumState> = controller.state

    /** When each beat that asks for a strum comes, in seconds since the track started. */
    val strumBeatSeconds: List<Double> get() = controller.strumBeatSeconds
    val beatSeconds: Double get() = controller.beatSeconds

    fun songSeconds(): Double? = controller.songSeconds()
    fun start() = controller.start()
    fun pause() = controller.pause()
    fun reset() = controller.reset()

    override fun onCleared() = controller.pause()

    companion object {
        val Factory = viewModelFactory {
            initializer { TimedStrumViewModel { scope -> EMinorTimedStrum.create(scope) } }
        }
    }
}
