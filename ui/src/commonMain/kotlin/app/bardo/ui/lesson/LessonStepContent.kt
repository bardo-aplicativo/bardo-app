package app.bardo.ui.lesson

import org.jetbrains.compose.resources.DrawableResource

import org.jetbrains.compose.resources.StringResource

import app.bardo.ui.resources.*
import app.bardo.tutoring.lesson.LessonStep

/**
 * Texts and picture of each lesson screen. The pictures are PROVISIONAL (drawings already in the
 * app) until the Interface team delivers the lesson illustrations.
 */
data class LessonStepContent(val title: StringResource, val body: StringResource, val picture: DrawableResource)

val LessonStep.content: LessonStepContent
    get() = when (this) {
        LessonStep.PARTS_INTRO -> LessonStepContent(Res.string.lesson_parts_intro_title, Res.string.lesson_parts_intro_body, Res.drawable.img_mascot_lute)
        LessonStep.PARTS_HEAD_AND_PEGS -> LessonStepContent(Res.string.lesson_parts_head_title, Res.string.lesson_parts_head_body, Res.drawable.img_tuner_headstock)
        LessonStep.PARTS_NECK_FRETS -> LessonStepContent(Res.string.lesson_parts_neck_title, Res.string.lesson_parts_neck_body, Res.drawable.img_mascot_lute)
        LessonStep.PARTS_BODY_AND_SOUNDHOLE -> LessonStepContent(Res.string.lesson_parts_body_title, Res.string.lesson_parts_body_body, Res.drawable.img_mascot_lute)
        LessonStep.PARTS_BRIDGE_AND_STRINGS -> LessonStepContent(Res.string.lesson_parts_bridge_title, Res.string.lesson_parts_bridge_body, Res.drawable.img_mascot_lute)
        LessonStep.POSTURE -> LessonStepContent(Res.string.lesson_posture_title, Res.string.lesson_posture_body, Res.drawable.img_mascot_lute)
        LessonStep.STRINGS_NUMBERS -> LessonStepContent(Res.string.lesson_strings_title, Res.string.lesson_strings_body, Res.drawable.img_tuner_headstock)
        LessonStep.READING_FRETS -> LessonStepContent(Res.string.lesson_frets_title, Res.string.lesson_frets_body, Res.drawable.img_tuner_headstock)
        LessonStep.READING_FINGERS -> LessonStepContent(Res.string.lesson_fingers_title, Res.string.lesson_fingers_body, Res.drawable.img_mascot_open_arms)
        LessonStep.READING_OPEN_AND_MUTED -> LessonStepContent(Res.string.lesson_open_muted_title, Res.string.lesson_open_muted_body, Res.drawable.img_mascot_open_arms)
        LessonStep.TUNING_WHY -> LessonStepContent(Res.string.lesson_tuning_why_title, Res.string.lesson_tuning_why_body, Res.drawable.img_tuner_headstock)
        LessonStep.TUNING_HOW -> LessonStepContent(Res.string.lesson_tuning_how_title, Res.string.lesson_tuning_how_body, Res.drawable.img_tuner_headstock)
    }
