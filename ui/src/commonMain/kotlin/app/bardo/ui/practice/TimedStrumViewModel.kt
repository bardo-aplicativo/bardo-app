package app.bardo.ui.practice

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.bardo.tutoring.lesson.PlayAlong
import app.bardo.tutoring.rhythm.EMinorTimedStrum
import app.bardo.tutoring.rhythm.ReferenceSound
import app.bardo.tutoring.rhythm.TimedStrumController
import app.bardo.tutoring.rhythm.TimedStrumState
import app.bardo.ui.sound.ChordSounds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.StateFlow

/**
 * Holds the lesson that scrolls sideways for the screen, and the sound of the reference chord. Every
 * decision (which round, when the sound plays) is in [TimedStrumController] (Tutoring).
 */
class TimedStrumViewModel(
    private val sounds: ChordSounds?,
    createController: (CoroutineScope, ReferenceSound) -> TimedStrumController,
) : ViewModel() {

    private val controller = createController(viewModelScope, sounds ?: ReferenceSound.NONE)

    val state: StateFlow<TimedStrumState> = controller.state

    /** When each beat that asks for a strum comes in [round], in seconds since the round started. */
    fun strumBeatSeconds(round: PlayAlong.Round): List<Double> = PlayAlong.strumSeconds(round)
    val beatSeconds: Double get() = controller.beatSeconds

    fun songSeconds(): Double? = controller.songSeconds()

    /** "Começar", inside the tap: the sound is made ready (the browser only lets it play after a tap). */
    fun start() {
        if (state.value.round.withSound) sounds?.prepare()
        controller.start()
    }

    fun pause() = controller.pause()
    fun reset() = controller.reset()
    fun listenAgain() = controller.listenAgain()
    fun skipToOwnTurn() = controller.skipToOwnTurn()

    override fun onCleared() {
        controller.pause()
        sounds?.release()
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                TimedStrumViewModel(ChordSounds.of(EMinorTimedStrum.chord)) { scope, sound -> EMinorTimedStrum.create(scope, sound) }
            }
        }
    }
}
