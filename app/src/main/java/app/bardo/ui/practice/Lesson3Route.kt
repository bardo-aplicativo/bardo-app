package app.bardo.ui.practice

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf

/**
 * Lesson 3 (CLAUDE.md, section 11): first the tuning check, then Mi menor string by string.
 * The check happens once per entry into the lesson, not before every attempt.
 */
@Composable
fun Lesson3Route() {
    var tuned by rememberSaveable { mutableStateOf(false) }
    if (!tuned) TuningCheckRoute(onPassed = { tuned = true }) else ChordPracticeRoute()
}
