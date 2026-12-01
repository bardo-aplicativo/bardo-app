package app.bardo.ui.lesson

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.bardo.account.AccountServices
import app.bardo.tutoring.lesson.CompleteLessonUseCase
import app.bardo.tutoring.lesson.LessonCatalog
import app.bardo.tutoring.lesson.LessonId
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Holds lesson 1 or 2 for the screen: the steps come from the Tutoring [LessonCatalog]. */
class LessonViewModel(
    lesson: LessonId,
    private val complete: suspend (LessonId) -> Unit,
) : ViewModel() {

    private val _state = MutableStateFlow(LessonUiState(lesson, LessonCatalog.steps(lesson)))
    val state: StateFlow<LessonUiState> = _state.asStateFlow()

    fun next() = _state.update { it.next() }

    /** @return false on the first step, so the phone's Back leaves the lesson. */
    fun back(): Boolean {
        if (_state.value.isFirst) return false
        _state.update { it.back() }
        return true
    }

    /** "Concluir aula", on the last step. */
    fun completeLesson() {
        val s = _state.value
        if (!s.isLast || s.completing || s.completed) return
        _state.update { it.copy(completing = true) }
        viewModelScope.launch {
            val saved = try {
                complete(s.lesson)
                true
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                false // not saved: the button works again
            }
            _state.update { it.copy(completing = false, completed = saved) }
        }
    }

    companion object {
        fun factory(lesson: LessonId): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY])
                // The account signed in on this phone (saved by the login screen).
                val email = AccountServices.knownAccountStore(app).load()?.email
                val complete = email?.let { CompleteLessonUseCase.forAccount(app, it) }
                LessonViewModel(lesson) { complete?.invoke(it) }
            }
        }
    }
}
