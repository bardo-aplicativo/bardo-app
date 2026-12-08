package app.bardo.ui.practice

import androidx.annotation.StringRes
import app.bardo.R
import app.bardo.tutoring.lesson.GuidedLessonStage

/** The name of each stage of the guided lesson, as the progress bar shows it. */
@get:StringRes
val GuidedLessonStage.title: Int
    get() = when (this) {
        GuidedLessonStage.OBJECTIVE -> R.string.guided_stage_objective
        GuidedLessonStage.DEMONSTRATION -> R.string.guided_stage_demonstration
        GuidedLessonStage.FINGER_PLACEMENT -> R.string.guided_stage_fingers
        GuidedLessonStage.GUIDED_PRACTICE -> R.string.guided_stage_practice
        GuidedLessonStage.RESULT -> R.string.guided_stage_result
        GuidedLessonStage.PLAY_ALONG -> R.string.guided_stage_play_along
        GuidedLessonStage.SUMMARY -> R.string.guided_stage_summary
    }
