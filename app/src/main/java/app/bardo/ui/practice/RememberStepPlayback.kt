package app.bardo.ui.practice

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import app.bardo.tutoring.lesson.StepPlayback
import kotlinx.coroutines.delay

private val StepPlaybackSaver = listSaver<MutableState<StepPlayback>, Int>(
    save = { listOf(it.value.stepCount, it.value.index, if (it.value.playing) 1 else 0) },
    restore = { mutableStateOf(StepPlayback(it[0], it[1], it[2] == 1)) },
)

/**
 * A [StepPlayback] that moves one step every [stepMillis] while it is playing and survives turning
 * the phone. The screens only read it and call play, pause and restart on it.
 */
@Composable
fun rememberStepPlayback(stepCount: Int, stepMillis: Long): MutableState<StepPlayback> {
    val state = rememberSaveable(stepCount, saver = StepPlaybackSaver) { mutableStateOf(StepPlayback(stepCount)) }
    val now = state.value
    LaunchedEffect(now.playing, now.index) {
        if (!now.playing) return@LaunchedEffect
        delay(stepMillis)
        state.value = state.value.tick()
    }
    return state
}
