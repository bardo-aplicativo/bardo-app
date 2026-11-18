package app.bardo.ui.mastery

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.bardo.tutoring.GetChordMasteryUseCase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Holds the mastery band of one chord for a screen. Talks only to Tutoring (CLAUDE.md, section 2). */
class ChordMasteryViewModel(
    private val chordId: String,
    private val getChordMastery: GetChordMasteryUseCase,
) : ViewModel() {

    private val _state = MutableStateFlow(ChordMasteryUiState())
    val state: StateFlow<ChordMasteryUiState> = _state.asStateFlow()

    init {
        refresh()
    }

    /** Reads the band again, e.g. after the student finishes an attempt. */
    fun refresh() {
        viewModelScope.launch {
            val level = try {
                getChordMastery(chordId)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                null // the band is extra information: if it cannot be read, the screen just hides it
            }
            _state.value = ChordMasteryUiState(isLoading = false, level = level)
        }
    }

    companion object {
        fun factory(chordId: String): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY])
                ChordMasteryViewModel(chordId, GetChordMasteryUseCase.forSignedInUser(app))
            }
        }
    }
}
