package app.bardo.ui.practice

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import app.bardo.R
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
    val context = LocalContext.current
    var hasMic by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED)
    }
    var askedOnce by remember { mutableStateOf(false) }
    val askMic = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasMic = granted
        askedOnce = true
    }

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
        micDenied = askedOnce && !hasMic,
        onAllowMic = { askMic.launch(Manifest.permission.RECORD_AUDIO) },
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
    Surface(Modifier.fillMaxSize()) {
        AdaptivePanes(
            modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(20.dp),
            start = {
                Text(stringResource(R.string.tuning_check_title), style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.tertiary)
                Text(stringResource(R.string.tuning_check_instructions), style = MaterialTheme.typography.bodyLarge)

                if (!hasMic) {
                    Text(stringResource(if (micDenied) R.string.practice_mic_denied else R.string.practice_mic_needed), style = MaterialTheme.typography.bodyLarge)
                    Button(onClick = onAllowMic, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.practice_mic_allow)) }
                }

                state.strings.forEachIndexed { i, string -> TuningRow(string, isCurrent = i == state.currentIndex) }
            },
            end = {
                state.micError?.let { MicrophoneErrorMessage(it, onAllowMic, onRetryMic) }

                val current = state.current
                if (hasMic && state.micError == null && current != null && (state.phase == Phase.LISTENING || state.phase == Phase.IDLE)) {
                    Text(stringResource(R.string.tuning_check_play_now, current.stringNumber), style = MaterialTheme.typography.headlineSmall)
                    if (state.noClearNote) {
                        Text(stringResource(R.string.tuning_check_no_clear_note), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.error)
                    }
                    Text(stringResource(R.string.practice_listening), style = MaterialTheme.typography.bodyLarge)
                    val volume = stringResource(R.string.practice_volume)
                    LinearProgressIndicator(
                        progress = { (((state.levelDb ?: -60.0) + 60.0) / 60.0).coerceIn(0.0, 1.0).toFloat() },
                        modifier = Modifier.fillMaxWidth().semantics { contentDescription = volume },
                    )
                }

                when (state.phase) {
                    Phase.NEEDS_TUNING -> {
                        Text(stringResource(R.string.tuning_check_needs_tuning), style = MaterialTheme.typography.bodyLarge)
                        Button(onClick = onCheckAgain, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.tuning_check_again)) }
                    }
                    Phase.PASSED -> {
                        Text(stringResource(R.string.tuning_check_passed), style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
                        Button(onClick = onContinue, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.tuning_check_continue)) }
                    }
                    else -> Unit
                }
            },
        )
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
                stringResource(R.string.tuning_check_string, string.stringNumber, string.noteName),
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
        TuningStatus.NOT_CHECKED -> R.string.tuning_check_waiting
        TuningStatus.IN_TUNE -> R.string.tuning_check_in_tune
        TuningStatus.OUT_OF_TUNE -> R.string.tuning_check_out_of_tune
    },
)

@Composable
private fun statusColor(status: TuningStatus): Color = when (status) {
    TuningStatus.NOT_CHECKED -> MaterialTheme.colorScheme.onSurfaceVariant
    TuningStatus.IN_TUNE -> MaterialTheme.colorScheme.primary
    TuningStatus.OUT_OF_TUNE -> MaterialTheme.colorScheme.error
}
