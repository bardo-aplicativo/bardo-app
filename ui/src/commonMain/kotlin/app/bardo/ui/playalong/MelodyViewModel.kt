package app.bardo.ui.playalong

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.bardo.tutoring.rhythm.Melody
import app.bardo.tutoring.rhythm.MelodyController
import app.bardo.tutoring.rhythm.MelodyState
import app.bardo.tutoring.rhythm.MelodyTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.StateFlow

/** Holds a melody that plays along for the screen. Every decision is in [MelodyController] (Tutoring). */
class MelodyViewModel(val track: MelodyTrack, createController: (CoroutineScope) -> MelodyController) : ViewModel() {

    private val controller = createController(viewModelScope)

    val state: StateFlow<MelodyState> = controller.state
    val noteSeconds: List<Double> get() = controller.noteSeconds
    val countInSeconds: List<Double> get() = controller.countInSeconds
    val beatsPerMinute: Int get() = controller.beatsPerMinute

    fun songSeconds(): Double? = controller.songSeconds()
    fun start() = controller.start()
    fun pause() = controller.pause()
    fun reset() = controller.reset()

    override fun onCleared() = controller.pause()

    companion object {
        fun factory(track: MelodyTrack) = viewModelFactory {
            initializer { MelodyViewModel(track) { scope -> Melody.create(scope, track) } }
        }
    }
}
