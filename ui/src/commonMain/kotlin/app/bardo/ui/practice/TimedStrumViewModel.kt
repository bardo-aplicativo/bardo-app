package app.bardo.ui.practice

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.bardo.tutoring.rhythm.TimedStrum
import app.bardo.tutoring.rhythm.ChordTrack
import app.bardo.domain.Chord
import app.bardo.domain.ChordCatalog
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

    /** When each beat to get ready comes, in seconds since the track started. */
    val countInSeconds: List<Double> get() = controller.countInSeconds
    val beatsPerMinute: Int get() = controller.beatsPerMinute

    fun songSeconds(): Double? = controller.songSeconds()
    fun start() = controller.start()
    fun pause() = controller.pause()
    fun reset() = controller.reset()

    override fun onCleared() = controller.pause()

    companion object {
        /** [chord] in time, Mi menor by default (lesson 3). */
        fun factory(chord: Chord = ChordCatalog.E_MINOR) = viewModelFactory {
            initializer { TimedStrumViewModel { scope -> TimedStrum.create(scope, chord) } }
        }

        val Factory = factory()

        /** A track that changes chords (play-along lessons, 2026-12-15). */
        fun factory(track: ChordTrack) = viewModelFactory {
            initializer { TimedStrumViewModel { scope -> TimedStrum.create(scope, track) } }
        }
    }
}
