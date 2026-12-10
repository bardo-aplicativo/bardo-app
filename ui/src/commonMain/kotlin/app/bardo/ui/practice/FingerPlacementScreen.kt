package app.bardo.ui.practice

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.unit.dp
import app.bardo.ui.resources.*
import app.bardo.tutoring.lesson.ChordDemo
import app.bardo.tutoring.lesson.StepPlayback
import app.bardo.tutoring.practice.PracticeStringState
import app.bardo.ui.components.AdaptivePanes
import app.bardo.ui.components.BardoPrimaryButton
import app.bardo.ui.sound.ChordSounds

/**
 * Stage 3 of the guided lesson: the app shows, slowly, where each finger goes and then each string
 * that sounds, from the 6th to the 1st ([ChordDemo]). "Iniciar", "Pausar" and "Repetir" control it.
 * The microphone stays off: this is only to look at, and to listen to (revised in 2026-12-10): each
 * string sounds as it vibrates, and the whole chord at the end ([ChordSounds]).
 *
 * @param strings the chord, as the practice shows it.
 * @param onDone "Já montei o acorde": on to the guided practice.
 */
@Composable
fun FingerPlacementScreen(strings: List<PracticeStringState>, onDone: () -> Unit, onExit: () -> Unit) {
    val steps = remember(strings) { ChordDemo.steps(strings) }
    val playback = rememberStepPlayback(steps.size, ChordDemo.STEP_MILLIS)
    val sounds = remember(strings) { ChordSounds.of(strings) }
    DisposableEffect(sounds) { onDispose { sounds.release() } }
    val now = playback.value
    val step = steps.getOrNull(now.index)
    LaunchedEffect(now.index, now.playing) {
        if (now.playing && step is ChordDemo.Step.PlayString) sounds.pluck(step.stringNumber)
    }
    LaunchedEffect(now.finished) {
        if (now.finished) sounds.strum()
    }
    FingerPlacementContent(
        strings = strings,
        playback = now,
        onPlay = {
            sounds.prepare()
            playback.value = playback.value.play()
        },
        onPause = { playback.value = playback.value.pause() },
        onRestart = {
            sounds.prepare()
            playback.value = playback.value.restart()
        },
        onDone = onDone,
        onExit = onExit,
    )
}

/** [FingerPlacementScreen] showing the step [playback] is on, without the clock (also for the tests). */
@Composable
fun FingerPlacementContent(
    strings: List<PracticeStringState>,
    playback: StepPlayback,
    onPlay: () -> Unit,
    onPause: () -> Unit,
    onRestart: () -> Unit,
    onDone: () -> Unit,
    onExit: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val steps = remember(strings) { ChordDemo.steps(strings) }
    val index = playback.index
    val step = steps.getOrNull(index)
    val finished = playback.finished

    Surface(Modifier.fillMaxSize(), color = colors.tertiary, contentColor = colors.onTertiary) {
        AdaptivePanes(
            modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(16.dp),
            start = {
                LessonTitleRow(onExit)
                Text(fingerInstruction(strings), style = MaterialTheme.typography.bodyLarge)
                Fretboard(
                    strings = strings,
                    currentIndex = (step as? ChordDemo.Step.PlayString)?.index,
                    listening = false,
                    volume = 0f,
                    description = stringResource(Res.string.guided_fingers_neck_description, fingerInstruction(strings)),
                    modifier = Modifier.fillMaxWidth().height(150.dp),
                    fingersShown = if (index < 0) emptySet() else ChordDemo.fingersDown(steps, index),
                    pluckKey = if (step is ChordDemo.Step.PlayString) index + 1 else 0,
                    plucked = (step as? ChordDemo.Step.PlayString)?.let { setOf(it.index) } ?: emptySet(),
                )
            },
            end = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TomHead(if (finished) TomMood.HAPPY else TomMood.CALM, Modifier.size(72.dp))
                    if (index >= 0) {
                        Text(
                            stringResource(Res.string.guided_fingers_step, index + 1, steps.size),
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.inverseOnSurface,
                            modifier = Modifier.padding(start = 12.dp),
                        )
                    }
                }
                AnimatedContent(
                    targetState = if (finished) null else step,
                    transitionSpec = { (fadeIn() + slideInVertically { it / 3 }) togetherWith fadeOut() },
                    label = "demo step",
                ) { shown ->
                    Text(
                        when {
                            finished -> stringResource(Res.string.guided_fingers_done)
                            shown is ChordDemo.Step.PlaceFinger -> stringResource(Res.string.guided_fingers_place, shown.finger, shown.fret, shown.stringNumber)
                            shown is ChordDemo.Step.PlayString -> stringResource(Res.string.guided_fingers_play, shown.stringNumber, shown.noteName)
                            else -> stringResource(Res.string.guided_fingers_intro)
                        },
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
                DemoControls(
                    playing = playback.playing,
                    started = playback.started,
                    onPlay = onPlay,
                    onPause = onPause,
                    onRestart = onRestart,
                )
                BardoPrimaryButton(text = stringResource(Res.string.guided_fingers_ready), onClick = onDone)
            },
        )
    }
}
