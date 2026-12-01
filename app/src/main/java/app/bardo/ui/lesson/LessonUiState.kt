package app.bardo.ui.lesson

import app.bardo.tutoring.lesson.LessonId
import app.bardo.tutoring.lesson.LessonStep

/** One lesson (1 or 2) on the screen: which step is showing, and whether it was completed. */
data class LessonUiState(
    val lesson: LessonId,
    val steps: List<LessonStep>,
    val index: Int = 0,
    val completing: Boolean = false,
    val completed: Boolean = false,
) {
    val step: LessonStep get() = steps[index]
    val isFirst: Boolean get() = index == 0
    val isLast: Boolean get() = index == steps.lastIndex

    fun next(): LessonUiState = if (isLast) this else copy(index = index + 1)
    fun back(): LessonUiState = if (isFirst) this else copy(index = index - 1)
}
