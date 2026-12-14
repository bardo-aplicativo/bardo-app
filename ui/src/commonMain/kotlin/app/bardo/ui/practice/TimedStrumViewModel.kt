package app.bardo.ui.practice

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.bardo.tutoring.lesson.PlayAlong
import app.bardo.tutoring.rhythm.EMinorTimedStrum
import app.bardo.tutoring.rhythm.TimedStrumController
import app.bardo.tutoring.rhythm.TimedStrumState
import app.bardo.tutoring.rhythm.TrackPlayer
import app.bardo.ui.sound.ChordSounds
import app.bardo.ui.sound.SoundLibrary
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.StateFlow

/**
 * Holds the lesson that scrolls sideways for the screen, and the sounds of the chord and the track.
 * Every decision (which round, which speed, when each sound plays) is in [TimedStrumController]
 * (Tutoring).
 */
class TimedStrumViewModel(
    private val sounds: ChordSounds?,
    createController: (CoroutineScope, TrackPlayer) -> TimedStrumController,
) : ViewModel() {

    private val controller = createController(viewModelScope, sounds ?: TrackPlayer.NONE)

    init {
        // read the sounds now, so the first count is already heard
        if (sounds != null) SoundLibrary.load()
    }

    val state: StateFlow<TimedStrumState> = controller.state

    /** When each beat that asks for a strum comes, in seconds since the round started. */
    fun strumBeatSeconds(round: PlayAlong.Round, speed: PlayAlong.Speed): List<Double> = PlayAlong.strumSeconds(round, speed)

    /** When the round ends, in seconds since it started (for the progress bar). */
    val endSeconds: Double get() = controller.endSeconds

    fun songSeconds(): Double? = controller.songSeconds()

    fun setSpeed(speed: PlayAlong.Speed) = controller.setSpeed(speed)

    /** "Começar", inside the tap: the sound is made ready (the browser only lets it play after a tap). */
    fun start() {
        sounds?.prepare()
        controller.start()
    }

    fun pause() = controller.pause()
    fun reset() = controller.reset()
    fun listenAgain() = controller.listenAgain()
    fun skipToOwnTurn() = controller.skipToOwnTurn()

    override fun onCleared() {
        controller.pause()
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                TimedStrumViewModel(ChordSounds.of(EMinorTimedStrum.chord)) { scope, sound -> EMinorTimedStrum.create(scope, sound) }
            }
        }
    }
}
