package app.bardo.ui.practice

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.bardo.tutoring.practice.ChordPracticeController
import app.bardo.tutoring.practice.ChordPracticeState
import app.bardo.tutoring.practice.ChordPractice
import app.bardo.domain.Chord
import app.bardo.domain.ChordCatalog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.StateFlow

/** Holds the string by string practice of a guided chord lesson for the screen. Every decision is in [ChordPracticeController] (Tutoring). */
class ChordPracticeViewModel(createPractice: (CoroutineScope) -> ChordPracticeController) : ViewModel() {

    private val practice = createPractice(viewModelScope)

    val state: StateFlow<ChordPracticeState> = practice.state

    fun start() = practice.start()
    fun pause() = practice.pause()
    fun next() = practice.next()
    fun repeat() = practice.repeat()
    fun skip() = practice.skip()
    fun restart() = practice.restart()
    fun dismissHelp() = practice.dismissHelp()

    override fun onCleared() = practice.pause()

    companion object {
        /** The practice of [chord], Mi menor by default (lesson 3). */
        fun factory(chord: Chord = ChordCatalog.E_MINOR) = viewModelFactory {
            initializer {
                ChordPracticeViewModel { scope -> ChordPractice.create(scope, chord) }
            }
        }

        val Factory = factory()
    }
}
