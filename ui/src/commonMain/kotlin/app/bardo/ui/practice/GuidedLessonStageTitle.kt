package app.bardo.ui.practice

import org.jetbrains.compose.resources.StringResource

import app.bardo.ui.resources.*
import app.bardo.tutoring.lesson.GuidedLessonStage

/** The name of each stage of the guided lesson, as the progress bar shows it. */
val GuidedLessonStage.title: StringResource
    get() = when (this) {
        GuidedLessonStage.OBJECTIVE -> Res.string.guided_stage_objective
        GuidedLessonStage.DEMONSTRATION -> Res.string.guided_stage_demonstration
        GuidedLessonStage.FINGER_PLACEMENT -> Res.string.guided_stage_fingers
        GuidedLessonStage.GUIDED_PRACTICE -> Res.string.guided_stage_practice
        GuidedLessonStage.RESULT -> Res.string.guided_stage_result
        GuidedLessonStage.PLAY_ALONG -> Res.string.guided_stage_play_along
        GuidedLessonStage.SUMMARY -> Res.string.guided_stage_summary
    }
