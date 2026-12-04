package app.bardo.ui.lesson

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import app.bardo.R
import app.bardo.tutoring.lesson.LessonStep

/**
 * Texts and picture of each lesson screen. The pictures are PROVISIONAL (drawings already in the
 * app) until the Interface team delivers the lesson illustrations.
 */
data class LessonStepContent(@StringRes val title: Int, @StringRes val body: Int, @DrawableRes val picture: Int)

val LessonStep.content: LessonStepContent
    get() = when (this) {
        LessonStep.PARTS_INTRO -> LessonStepContent(R.string.lesson_parts_intro_title, R.string.lesson_parts_intro_body, R.drawable.img_mascot_lute)
        LessonStep.PARTS_HEAD_AND_PEGS -> LessonStepContent(R.string.lesson_parts_head_title, R.string.lesson_parts_head_body, R.drawable.img_tuner_headstock)
        LessonStep.PARTS_NECK_FRETS -> LessonStepContent(R.string.lesson_parts_neck_title, R.string.lesson_parts_neck_body, R.drawable.img_mascot_lute)
        LessonStep.PARTS_BODY_AND_SOUNDHOLE -> LessonStepContent(R.string.lesson_parts_body_title, R.string.lesson_parts_body_body, R.drawable.img_mascot_lute)
        LessonStep.PARTS_BRIDGE_AND_STRINGS -> LessonStepContent(R.string.lesson_parts_bridge_title, R.string.lesson_parts_bridge_body, R.drawable.img_mascot_lute)
        LessonStep.POSTURE -> LessonStepContent(R.string.lesson_posture_title, R.string.lesson_posture_body, R.drawable.img_mascot_lute)
        LessonStep.STRINGS_NUMBERS -> LessonStepContent(R.string.lesson_strings_title, R.string.lesson_strings_body, R.drawable.img_tuner_headstock)
        LessonStep.READING_FRETS -> LessonStepContent(R.string.lesson_frets_title, R.string.lesson_frets_body, R.drawable.img_tuner_headstock)
        LessonStep.READING_FINGERS -> LessonStepContent(R.string.lesson_fingers_title, R.string.lesson_fingers_body, R.drawable.img_mascot_open_arms)
        LessonStep.READING_OPEN_AND_MUTED -> LessonStepContent(R.string.lesson_open_muted_title, R.string.lesson_open_muted_body, R.drawable.img_mascot_open_arms)
        LessonStep.TUNING_WHY -> LessonStepContent(R.string.lesson_tuning_why_title, R.string.lesson_tuning_why_body, R.drawable.img_tuner_headstock)
        LessonStep.TUNING_HOW -> LessonStepContent(R.string.lesson_tuning_how_title, R.string.lesson_tuning_how_body, R.drawable.img_tuner_headstock)
    }
