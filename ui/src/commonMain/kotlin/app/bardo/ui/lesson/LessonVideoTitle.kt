package app.bardo.ui.lesson

import org.jetbrains.compose.resources.StringResource

import app.bardo.ui.resources.*
import app.bardo.tutoring.lesson.LessonVideo

/** What the screen reader says in place of each video player (strings.xml). */
val LessonVideo.title: StringResource
    get() = when (this) {
        LessonVideo.GUITAR_PARTS -> Res.string.video_title_guitar_parts
        LessonVideo.HOLDING_THE_GUITAR -> Res.string.video_title_holding_the_guitar
        LessonVideo.STRINGS_AND_FRETS -> Res.string.video_title_strings_and_frets
        LessonVideo.LEFT_HAND_FINGERS -> Res.string.video_title_left_hand_fingers
        LessonVideo.E_MINOR_CHORD -> Res.string.video_title_e_minor_chord
    }
