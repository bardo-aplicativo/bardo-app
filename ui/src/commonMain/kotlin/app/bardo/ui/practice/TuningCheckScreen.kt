package app.bardo.ui.practice

import app.bardo.ui.platform.micDeniedMessage
import app.bardo.ui.components.rememberButtonFocus

import app.bardo.ui.platform.rememberMicrophoneAccess

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.RectangleShape
import app.bardo.ui.components.isWideWindow
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import app.bardo.ui.resources.*
import androidx.compose.foundation.layout.BoxWithConstraints
import app.bardo.ui.components.AdaptivePanes
import app.bardo.tutoring.practice.TuningCheckState
import app.bardo.tutoring.practice.TuningCheckState.Phase
import app.bardo.tutoring.practice.TuningCheckString
import app.bardo.tutoring.practice.TuningStatus

/**
 * Lesson 3, step 2: the tuning check before the chord (CLAUDE.md, section 11). PROVISIONAL screen
 * with theme tokens only. It asks for the microphone, opens it while in front and closes it in the
 * background. There is no way to skip it: Back returns to the Home.
 */
@Composable
fun TuningCheckRoute(onPassed: () -> Unit, vm: TuningCheckViewModel = viewModel(factory = TuningCheckViewModel.Factory)) {
    val mic = rememberMicrophoneAccess(askAtOnce = false)
    val hasMic = mic.granted

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, hasMic) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> if (hasMic) vm.start()
                Lifecycle.Event.ON_PAUSE -> vm.pause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        if (hasMic && lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) vm.start()
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            vm.pause()
        }
    }

    val state by vm.state.collectAsState()
    TuningCheckScreen(
        state = state,
        hasMic = hasMic,
        micDenied = mic.denied,
        onAllowMic = { mic.ask() },
        onCheckAgain = vm::checkAgain,
        onContinue = onPassed,
        onRetryMic = vm::start,
    )
}

/** Shows [state]. Decides nothing: the buttons only report the tap. */
@Composable
fun TuningCheckScreen(
    state: TuningCheckState,
    hasMic: Boolean,
    micDenied: Boolean,
    onAllowMic: () -> Unit,
    onCheckAgain: () -> Unit,
    onContinue: () -> Unit,
    onRetryMic: () -> Unit = {},
) {
    // On a computer or tablet the light card keeps a margin and round corners, lined up with the stage bar (2026-12-18).
    val cardWide = isWideWindow()
    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        // Lying down (two panes), the microphone ask goes to the right, which is empty until the microphone opens (2026-12-18).
        val wide = maxWidth > maxHeight && maxWidth >= 480.dp // same rule as AdaptivePanes
        val micAsk: @Composable () -> Unit = {
            if (!hasMic) {
                Text(stringResource(if (micDenied) micDeniedMessage else Res.string.practice_mic_needed), style = MaterialTheme.typography.bodyLarge)
                val ringFocus1 = rememberButtonFocus(MaterialTheme.colorScheme.secondary)
                Button(onClick = onAllowMic, interactionSource = ringFocus1.source, modifier = ringFocus1.modifier.then(Modifier.widthIn(max = MAX_BUTTON_WIDTH).fillMaxWidth())) { Text(stringResource(Res.string.practice_mic_allow)) }
            }
        }
        val status: @Composable ColumnScope.() -> Unit = {
            state.micError?.let { MicrophoneErrorMessage(it, onAllowMic, onRetryMic) }

            val current = state.current
            if (hasMic && state.micError == null && current != null && (state.phase == Phase.LISTENING || state.phase == Phase.IDLE)) {
                Text(stringResource(Res.string.tuning_check_play_now, current.stringNumber), style = MaterialTheme.typography.headlineSmall)
                if (state.noClearNote) {
                    Text(stringResource(Res.string.tuning_check_no_clear_note), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.error)
                }
                Text(stringResource(Res.string.practice_listening), style = MaterialTheme.typography.bodyLarge)
                val volume = stringResource(Res.string.practice_volume)
                LinearProgressIndicator(
                    progress = { (((state.levelDb ?: -60.0) + 60.0) / 60.0).coerceIn(0.0, 1.0).toFloat() },
                    modifier = Modifier.fillMaxWidth().semantics { contentDescription = volume },
                )
            }

            when (state.phase) {
                Phase.NEEDS_TUNING -> {
                    Text(stringResource(Res.string.tuning_check_needs_tuning), style = MaterialTheme.typography.bodyLarge)
                    val ringFocus2 = rememberButtonFocus(MaterialTheme.colorScheme.secondary)
                    Button(onClick = onCheckAgain, interactionSource = ringFocus2.source, modifier = ringFocus2.modifier.then(Modifier.widthIn(max = MAX_BUTTON_WIDTH).fillMaxWidth())) { Text(stringResource(Res.string.tuning_check_again)) }
                }
                Phase.PASSED -> {
                    Text(stringResource(Res.string.tuning_check_passed), style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
                    val ringFocus3 = rememberButtonFocus(MaterialTheme.colorScheme.secondary)
                    Button(onClick = onContinue, interactionSource = ringFocus3.source, modifier = ringFocus3.modifier.then(Modifier.widthIn(max = MAX_BUTTON_WIDTH).fillMaxWidth())) { Text(stringResource(Res.string.tuning_check_continue)) }
                }
                else -> Unit
            }
        }
        val start: @Composable ColumnScope.() -> Unit = {
            Text(stringResource(Res.string.tuning_check_title), style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.tertiary)
            Text(stringResource(Res.string.tuning_check_instructions), style = MaterialTheme.typography.bodyLarge)

            if (!wide) {
                micAsk()
                // In one column (a phone standing up, 2026-12-22), the string to play, the volume and the result come
                // before the list of six strings, so "Mostrar o acorde" shows without scrolling on a 320 × 568 screen.
                status()
            }

            state.strings.forEachIndexed { i, string -> TuningRow(string, isCurrent = i == state.currentIndex) }
        }
        val end: @Composable ColumnScope.() -> Unit = {
            if (wide) {
                micAsk()
                status()
            }
        }
        if (cardWide) {
            // A computer or tablet (2026-12-22): the card ends with its content, instead of a half-empty card down to the bottom.
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
                // As wide as the lesson bar above it (1100 dp less the 16 dp margins): at 960 dp it ended short of the bar on a big screen (2026-12-22).
                Surface(Modifier.widthIn(max = MAX_CONTENT_WIDTH).fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp), shape = RoundedCornerShape(24.dp)) {
                    val inner = Modifier.safeDrawingPadding().padding(20.dp)
                    val spaced = Arrangement.spacedBy(16.dp)
                    if (wide) {
                        Row(inner, horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                            Column(Modifier.weight(1f), verticalArrangement = spaced, content = start)
                            Column(Modifier.weight(1f), verticalArrangement = spaced, content = end)
                        }
                    } else {
                        Column(inner, verticalArrangement = spaced) {
                            start()
                            end()
                        }
                    }
                }
            }
        } else {
            Surface(
                if (cardWide) Modifier.fillMaxSize().padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp) else Modifier.fillMaxSize(),
                shape = if (cardWide) RoundedCornerShape(24.dp) else RectangleShape,
            ) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                    AdaptivePanes(
                        // A computer or tablet (2026-12-18): no wider than the string-by-string practice, so the rows don't stretch.
                        modifier = Modifier.widthIn(max = MAX_TUNING_WIDTH).fillMaxSize().safeDrawingPadding().padding(20.dp),
                        start = start,
                        end = end,
                    )
                }
            }
        }
    }
}

@Composable
private fun TuningRow(string: TuningCheckString, isCurrent: Boolean) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (isCurrent) colors.surfaceVariant else colors.surface,
        border = BorderStroke(if (isCurrent) 2.dp else 1.dp, if (isCurrent) colors.primary else colors.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                stringResource(Res.string.tuning_check_string, string.stringNumber, string.noteName),
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.weight(1f),
            )
            Text(statusText(string.status), style = MaterialTheme.typography.bodyMedium, color = statusColor(string.status))
        }
    }
}

@Composable
private fun statusText(status: TuningStatus): String = stringResource(
    when (status) {
        TuningStatus.NOT_CHECKED -> Res.string.tuning_check_waiting
        TuningStatus.IN_TUNE -> Res.string.tuning_check_in_tune
        TuningStatus.OUT_OF_TUNE -> Res.string.tuning_check_out_of_tune
    },
)

@Composable
private fun statusColor(status: TuningStatus): Color = when (status) {
    TuningStatus.NOT_CHECKED -> MaterialTheme.colorScheme.onSurfaceVariant
    TuningStatus.IN_TUNE -> MaterialTheme.colorScheme.primary
    TuningStatus.OUT_OF_TUNE -> MaterialTheme.colorScheme.error
}

/** The widest the tuning check gets, the same as the string-by-string practice. */
private val MAX_TUNING_WIDTH = 960.dp

/** On a computer or tablet the main buttons stop growing here, instead of stretching across the column (2026-12-18). */
private val MAX_BUTTON_WIDTH = 420.dp
