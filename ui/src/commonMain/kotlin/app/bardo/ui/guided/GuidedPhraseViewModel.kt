package app.bardo.ui.guided

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.bardo.platform.BardoDevice
import app.bardo.tutoring.guided.GuidedPhrase
import app.bardo.tutoring.guided.GuidedPhraseController
import app.bardo.tutoring.guided.GuidedPhraseState
import app.bardo.tutoring.guided.GuidedPhraseState.Mode
import app.bardo.tutoring.guided.GuidedPhrases
import app.bardo.tutoring.guided.PhraseMedia
import app.bardo.tutoring.guided.PhraseSpeed
import app.bardo.tutoring.guided.frequencies
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/**
 * Holds the free study of a phrase for the screen: opens its recording and the app's one microphone
 * ([BardoDevice.microphone], the same detector as the other lessons). Every decision is in
 * [GuidedPhraseController] (Tutoring).
 */
class GuidedPhraseViewModel(
    val phrase: GuidedPhrase,
    openMedia: suspend (GuidedPhrase) -> PhraseMedia?,
    openMicrophone: () -> Flow<Double?>,
) : ViewModel() {

    private val controller = GuidedPhraseController(phrase, viewModelScope, openMicrophone)

    val state: StateFlow<GuidedPhraseState> = controller.state

    init {
        viewModelScope.launch { controller.attach(openMedia(phrase)) }
    }

    fun setMode(mode: Mode) = controller.setMode(mode)
    fun togglePlay() = controller.togglePlay()
    fun restart() = controller.restart()
    fun previous() = controller.previous()
    fun next() = controller.next()
    fun toggleRepeat() = controller.toggleRepeat()
    fun setSpeed(speed: PhraseSpeed) = controller.setSpeed(speed)
    fun startPractice() = controller.startPractice()
    fun stopPractice() = controller.stopPractice()
    fun onHidden() = controller.onHidden()

    override fun onCleared() = controller.release()

    companion object {
        val Factory = viewModelFactory {
            initializer {
                GuidedPhraseViewModel(
                    phrase = GuidedPhrases.A_MAJOR,
                    openMedia = { openPhraseMedia("files/sounds/${it.audioFile}.wav") },
                    openMicrophone = { BardoDevice.microphone().frequencies() },
                )
            }
        }
    }
}
