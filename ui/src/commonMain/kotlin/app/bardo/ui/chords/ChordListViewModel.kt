package app.bardo.ui.chords

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.bardo.tutoring.GetChordMasteryUseCase
import app.bardo.tutoring.MasteryLevel
import app.bardo.tutoring.lesson.ChordFamily
import app.bardo.tutoring.lesson.ChordLesson
import app.bardo.tutoring.lesson.ChordLessonCatalog
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** One chord on the list: its lesson and the band of the student (null: not practiced, or nobody signed in). */
data class ChordListItem(val lesson: ChordLesson, val level: MasteryLevel? = null)

/** Holds the chord lessons of one Home card and their bands. Talks only to Tutoring (CLAUDE.md, section 2). */
class ChordListViewModel(
    family: ChordFamily,
    private val getChordMastery: GetChordMasteryUseCase,
) : ViewModel() {

    private val lessons = ChordLessonCatalog.of(family)
    private val _items = MutableStateFlow(lessons.map { ChordListItem(it) })
    val items: StateFlow<List<ChordListItem>> = _items.asStateFlow()

    /** Reads the bands again, e.g. when the student comes back from a lesson. */
    fun refresh() {
        viewModelScope.launch {
            _items.value = lessons.map { lesson ->
                val level = try {
                    getChordMastery(lesson.chord.id)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    null // the band is extra information: if it cannot be read, the list just hides it
                }
                ChordListItem(lesson, level)
            }
        }
    }

    companion object {
        fun factory(family: ChordFamily): ViewModelProvider.Factory = viewModelFactory {
            initializer { ChordListViewModel(family, GetChordMasteryUseCase.forSignedInUser()) }
        }
    }
}
