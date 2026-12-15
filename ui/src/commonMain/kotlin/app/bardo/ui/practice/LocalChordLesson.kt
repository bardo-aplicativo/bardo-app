package app.bardo.ui.practice

import androidx.compose.runtime.staticCompositionLocalOf
import app.bardo.tutoring.lesson.ChordLessonCatalog

/**
 * The chord of the guided lesson on screen, for the stages that name it ("Monte o Lá menor…").
 * [GuidedChordLessonRoute] provides it; Mi menor when nothing does (lesson 3, and the screen tests).
 */
val LocalChordLesson = staticCompositionLocalOf { ChordLessonCatalog.E_MINOR }
