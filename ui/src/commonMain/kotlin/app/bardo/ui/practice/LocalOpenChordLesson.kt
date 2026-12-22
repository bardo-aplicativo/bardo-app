package app.bardo.ui.practice

import androidx.compose.runtime.staticCompositionLocalOf

/**
 * Opens the guided lesson of a chord, by its id (since 2026-12-18): the end of a play-along pass offers it
 * for the chord that came out worst. Null where no lesson can be opened from the pass.
 */
val LocalOpenChordLesson = staticCompositionLocalOf<((String) -> Unit)?> { null }
