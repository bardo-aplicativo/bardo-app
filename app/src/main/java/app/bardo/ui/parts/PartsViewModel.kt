package app.bardo.ui.parts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.bardo.account.AccountServices
import app.bardo.tutoring.lesson.ExerciseState
import app.bardo.tutoring.lesson.PartsExerciseAnswer
import app.bardo.tutoring.lesson.PartsProgress
import app.bardo.tutoring.lesson.PartsProgressUseCase
import app.bardo.tutoring.lesson.PartsTutorial
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** How long the tapped answer shows its colour before the card comes up. */
private const val ANSWER_COLOUR_MILLIS = 700L

/**
 * "Partes do violão": which screen is open ([PartsUiState]) and the student's stars, saved on the
 * phone by the Tutoring layer ([PartsProgressUseCase]). Nothing here touches the BKT.
 */
class PartsViewModel(
    private val load: suspend () -> PartsProgress,
    private val videoWatched: suspend (PartsTutorial) -> PartsProgress,
    private val exerciseDone: suspend (PartsTutorial) -> PartsProgress,
) : ViewModel() {

    /** No account on this phone (should not happen after the login): the stars last while the screen is open. */
    constructor() : this(MemoryProgress())

    private constructor(memory: MemoryProgress) : this({ memory.progress }, memory::watched, memory::exercise)

    private class MemoryProgress {
        var progress = PartsProgress()
        fun watched(tutorial: PartsTutorial) = progress.withWatched(tutorial).also { progress = it }
        fun exercise(tutorial: PartsTutorial) = progress.withExerciseDone(tutorial).also { progress = it }
    }

    private val _state = MutableStateFlow(PartsUiState())
    val state: StateFlow<PartsUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val progress = load()
            _state.update { it.copy(progress = progress) }
        }
    }

    fun watch(tutorial: PartsTutorial) = _state.update { it.watch(tutorial) }

    fun exercises(tutorial: PartsTutorial) = _state.update { it.exercises(tutorial) }

    fun videoEnded(tutorial: PartsTutorial) {
        _state.update { it.videoEnded(tutorial) }
        viewModelScope.launch {
            val progress = videoWatched(tutorial)
            _state.update { it.copy(progress = progress) }
        }
    }

    fun watchAgain(tutorial: PartsTutorial) = _state.update { it.watchAgain(tutorial) }

    fun ready(tutorial: PartsTutorial) = _state.update { it.ready(tutorial) }

    fun choose(answer: PartsExerciseAnswer) {
        val before = _state.value.page
        _state.update { it.choose(answer) }
        if (before is PartsPage.Exercise && before.state.phase == ExerciseState.Phase.ASKING) {
            viewModelScope.launch {
                delay(ANSWER_COLOUR_MILLIS)
                _state.update { it.showFeedback() }
            }
        }
    }

    fun retry() = _state.update { it.retry() }

    /** "Continuar" after the right answer: the star is saved before "Lição Concluída!" shows it. */
    fun continueAfterRight(tutorial: PartsTutorial) {
        viewModelScope.launch {
            val progress = exerciseDone(tutorial)
            _state.update { it.copy(progress = progress).exerciseDone(tutorial) }
        }
    }

    fun toModule() = _state.update { it.toModule() }

    fun nextLesson(tutorial: PartsTutorial) = _state.update { it.nextLesson(tutorial) }

    /** Returns false when Back should leave "Partes do violão". */
    fun back(): Boolean {
        val previous = _state.value.back() ?: return false
        _state.value = previous
        return true
    }

    fun onMessageHandled() = _state.update { it.copy(message = null) }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY])
                // The account signed in on this phone (saved by the login screen).
                val email = AccountServices.knownAccountStore(app).load()?.email
                val useCase = email?.let { PartsProgressUseCase.forAccount(app, it) }
                if (useCase == null) {
                    PartsViewModel()
                } else {
                    PartsViewModel(useCase::load, useCase::videoWatched, useCase::exerciseDone)
                }
            }
        }
    }
}
