package app.bardo.ui.practice

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.bardo.tutoring.practice.ChordPracticeController
import app.bardo.tutoring.practice.ChordPracticeState
import app.bardo.tutoring.practice.EMinorPractice
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.StateFlow

/** Holds the lesson 3 practice for the screen. Every decision is in [ChordPracticeController] (Tutoring). */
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
        val Factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY])
                ChordPracticeViewModel { scope -> EMinorPractice.create(app, scope) }
            }
        }
    }
}
