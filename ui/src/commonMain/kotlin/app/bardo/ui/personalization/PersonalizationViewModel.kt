package app.bardo.ui.personalization

import app.bardo.tutoring.personalization.PracticeReminder
import kotlin.time.Clock
import kotlin.time.ExperimentalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.bardo.account.AccountServices
import app.bardo.tutoring.personalization.DailyPracticeTime
import app.bardo.tutoring.personalization.GuitarExperience
import app.bardo.tutoring.personalization.LearningGoal
import app.bardo.tutoring.personalization.PersonalizationAnswers
import app.bardo.tutoring.personalization.SavePersonalizationUseCase
import app.bardo.tutoring.personalization.SelfReportedLevel
import app.bardo.tutoring.personalization.WeeklyPracticeDays
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Runs "Personalizando o Bardo" and saves the answers at the end, through Tutoring. */
class PersonalizationViewModel(
    private val save: suspend (PersonalizationAnswers) -> Unit,
) : ViewModel() {

    private val _state = MutableStateFlow(PersonalizationUiState())
    val state: StateFlow<PersonalizationUiState> = _state.asStateFlow()

    fun start() = _state.update { it.start() }
    fun chooseExperience(answer: GuitarExperience) = _state.update { it.withExperience(answer) }
    fun chooseLevel(answer: SelfReportedLevel) = _state.update { it.withLevel(answer) }
    fun chooseGoal(answer: LearningGoal) = _state.update { it.withGoal(answer) }
    fun chooseDailyTime(answer: DailyPracticeTime) = _state.update { it.withDailyTime(answer) }
    fun chooseWeeklyDays(answer: WeeklyPracticeDays) = _state.update { it.withWeeklyDays(answer) }

    /** The last screen: saves everything and then lets the app go to the home screen. */
    fun chooseReminder(wantsReminder: Boolean) {
        val answers = _state.value.answersWith(wantsReminder) ?: return
        _state.update { it.copy(saving = true) }
        viewModelScope.launch {
            try {
                save(answers)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // A file that cannot be written must not trap the student here: the answers are a
                // preference, not progress. They go on to the home screen without them.
            }
            val reminder = if (wantsReminder) PracticeReminder.plan(answers, now()) else null
            _state.update { it.copy(saving = false, finished = true, reminder = reminder) }
        }
    }

    /** Goes back one screen. Returns false on the first screen, where Back works as usual. */
    fun back(): Boolean {
        val previous = _state.value.previous() ?: return false
        _state.value = previous
        return true
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                // The account that has just signed up (the sign-up screen saved it on this phone).
                val email = AccountServices.knownAccountStore().load()?.email
                val save = email?.let { SavePersonalizationUseCase.forAccount(it) }
                PersonalizationViewModel { answers -> save?.invoke(answers) }
            }
        }
    }
}

/** The student's clock now, where the practice reminder starts from. */
@OptIn(ExperimentalTime::class)
private fun now() = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault())
