package app.bardo.ui.practice

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import app.bardo.ui.components.LockToLandscape

/** The parts of lesson 3, in order. */
private enum class Lesson3Part { VIDEO, ASKING_TO_PRACTICE, TUNING_CHECK, PRACTICE }

/**
 * Lesson 3 (CLAUDE.md, section 11), animated like a lesson (decided on 2026-12-05, from the Figma
 * "Lição" screens): the Mi menor video, "Agora vamos para a prática?", the tuning check, the
 * practice on the neck and "Lição Concluída!". The tuning check happens once per entry into the
 * lesson, not before every attempt. Shown in landscape.
 *
 * @param onExit the back arrows and "Voltar à trilha": back to the home screen.
 */
@Composable
fun Lesson3Route(onExit: () -> Unit = {}) {
    LockToLandscape() // the lesson screens open lying down (decided on 2026-12-03)
    var part by rememberSaveable { mutableStateOf(Lesson3Part.VIDEO) }
    var tuned by rememberSaveable { mutableStateOf(false) }
    BackHandler(enabled = part == Lesson3Part.ASKING_TO_PRACTICE) { part = Lesson3Part.VIDEO }

    AnimatedContent(
        targetState = part,
        transitionSpec = { (fadeIn() + slideInHorizontally { it / 3 }) togetherWith fadeOut() },
        contentKey = { if (it == Lesson3Part.ASKING_TO_PRACTICE) Lesson3Part.VIDEO else it },
        label = "lesson 3",
    ) { current ->
        when (current) {
            Lesson3Part.VIDEO, Lesson3Part.ASKING_TO_PRACTICE -> Lesson3IntroScreen(
                askingToPractice = part == Lesson3Part.ASKING_TO_PRACTICE,
                onGoToPractice = { part = Lesson3Part.ASKING_TO_PRACTICE },
                onStay = { part = Lesson3Part.VIDEO },
                onContinue = { part = if (tuned) Lesson3Part.PRACTICE else Lesson3Part.TUNING_CHECK },
                onExit = onExit,
            )
            Lesson3Part.TUNING_CHECK -> TuningCheckRoute(onPassed = { tuned = true; part = Lesson3Part.PRACTICE })
            Lesson3Part.PRACTICE -> ChordPracticeRoute(onExit = onExit, onWatchVideo = { part = Lesson3Part.VIDEO })
        }
    }
}
