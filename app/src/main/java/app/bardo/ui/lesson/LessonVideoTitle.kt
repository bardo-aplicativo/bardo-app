package app.bardo.ui.lesson

import androidx.annotation.StringRes
import app.bardo.R
import app.bardo.tutoring.lesson.LessonVideo

/** What the screen reader says in place of each video player (strings.xml). */
@get:StringRes
val LessonVideo.title: Int
    get() = when (this) {
        LessonVideo.GUITAR_PARTS -> R.string.video_title_guitar_parts
        LessonVideo.HOLDING_THE_GUITAR -> R.string.video_title_holding_the_guitar
        LessonVideo.STRINGS_AND_FRETS -> R.string.video_title_strings_and_frets
        LessonVideo.LEFT_HAND_FINGERS -> R.string.video_title_left_hand_fingers
        LessonVideo.E_MINOR_CHORD -> R.string.video_title_e_minor_chord
    }
