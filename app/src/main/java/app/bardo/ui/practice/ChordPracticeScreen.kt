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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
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
import app.bardo.tutoring.lesson.LessonVideo
import app.bardo.ui.components.AdaptivePanes
import app.bardo.ui.components.YouTubeVideoPlayer
import app.bardo.tutoring.practice.ChordPracticeState
import app.bardo.tutoring.practice.ChordPracticeState.Phase
import app.bardo.tutoring.practice.PracticeStringState
import app.bardo.tutoring.practice.StringFeedback
import app.bardo.ui.components.MasteryBandLabel

/**
 * Lesson 3, step 4: Mi menor string by string. PROVISIONAL screen with theme tokens only, until the
 * design arrives from Figma. It asks for the microphone, opens it while in front and closes it in
 * the background (docs/componentes.md, section 2).
 */
@Composable
fun ChordPracticeRoute(vm: ChordPracticeViewModel = viewModel(factory = ChordPracticeViewModel.Factory)) {
    val context = LocalContext.current
    var hasMic by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED)
    }
    var askedOnce by remember { mutableStateOf(false) }
    // While the Mi menor video is open the microphone stays closed: it would hear the video.
    var videoVisible by rememberSaveable { mutableStateOf(false) }
    val askMic = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasMic = granted
        askedOnce = true
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, hasMic, videoVisible) {
        val listen = hasMic && !videoVisible
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> if (listen) vm.start()
                Lifecycle.Event.ON_PAUSE -> vm.pause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        if (listen && lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) vm.start()
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            vm.pause()
        }
    }

    val state by vm.state.collectAsState()
    ChordPracticeScreen(
        state = state,
        hasMic = hasMic,
        micDenied = askedOnce && !hasMic,
        onAllowMic = { askMic.launch(Manifest.permission.RECORD_AUDIO) },
        onNext = vm::next,
        onRepeat = vm::repeat,
        onSkip = vm::skip,
        onTryAgain = { vm.restart(); if (hasMic && !videoVisible) vm.start() },
        onRetryMic = vm::start,
        videoVisible = videoVisible,
        onToggleVideo = { videoVisible = !videoVisible },
    )
}

/** Shows [state]. Decides nothing: every button only reports the tap. */
@Composable
fun ChordPracticeScreen(
    state: ChordPracticeState,
    hasMic: Boolean,
    micDenied: Boolean,
    onAllowMic: () -> Unit,
    onNext: () -> Unit,
    onRepeat: () -> Unit,
    onSkip: () -> Unit,
    onTryAgain: () -> Unit,
    onRetryMic: () -> Unit = {},
    videoVisible: Boolean = false,
    onToggleVideo: () -> Unit = {},
) {
    Surface(Modifier.fillMaxSize()) {
        AdaptivePanes(
            modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(20.dp),
            start = {
                Text(stringResource(R.string.practice_title, state.chordSymbol), style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.tertiary)
                Text(stringResource(R.string.practice_instructions), style = MaterialTheme.typography.bodyLarge)

                OutlinedButton(onClick = onToggleVideo, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(if (videoVisible) R.string.practice_video_hide else R.string.practice_video_show))
                }
                if (videoVisible) {
                    Text(stringResource(R.string.practice_video_mic_paused), style = MaterialTheme.typography.bodyMedium)
                    YouTubeVideoPlayer(
                        videoId = LessonVideo.E_MINOR_CHORD.youtubeId,
                        title = stringResource(R.string.video_title_e_minor_chord),
                    )
                }

                if (!hasMic) {
                    Text(stringResource(if (micDenied) R.string.practice_mic_denied else R.string.practice_mic_needed), style = MaterialTheme.typography.bodyLarge)
                    Button(onClick = onAllowMic, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.practice_mic_allow)) }
                }

                state.strings.forEachIndexed { i, string ->
                    StringRow(string, isCurrent = i == state.currentIndex)
                }
            },
            end = {
                state.micError?.let { MicrophoneErrorMessage(it, onAllowMic, onRetryMic) }

                val current = state.current
                if (hasMic && !videoVisible && state.micError == null && current != null) CurrentString(state, current, onNext, onRepeat, onSkip)

                state.summary?.let { Summary(it, onTryAgain) }
            },
        )
    }
}

@Composable
private fun StringRow(string: PracticeStringState, isCurrent: Boolean) {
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
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.practice_string_name, string.stringNumber, string.noteName), style = MaterialTheme.typography.labelMedium)
                Text(
                    if (string.isOpen) stringResource(R.string.practice_string_open)
                    else stringResource(R.string.practice_string_fretted, string.fret, string.finger ?: 0),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            Text(statusText(string), style = MaterialTheme.typography.bodyMedium, color = statusColor(string.feedback))
        }
    }
}

@Composable
private fun CurrentString(
    state: ChordPracticeState,
    current: PracticeStringState,
    onNext: () -> Unit,
    onRepeat: () -> Unit,
    onSkip: () -> Unit,
) {
    Text(stringResource(R.string.practice_play_now, current.stringNumber), style = MaterialTheme.typography.headlineSmall)
    when (state.phase) {
        Phase.LISTENING, Phase.IDLE -> {
            Text(stringResource(R.string.practice_listening), style = MaterialTheme.typography.bodyLarge)
            val volume = stringResource(R.string.practice_volume)
            LinearProgressIndicator(
                progress = { volumeFraction(state.levelDb) },
                modifier = Modifier.fillMaxWidth().semantics { contentDescription = volume },
            )
            TextButton(onClick = onSkip) { Text(stringResource(R.string.practice_skip)) }
        }
        Phase.SHOWING_RESULT -> {
            current.feedback?.let {
                Text(feedbackText(it), style = MaterialTheme.typography.labelLarge, color = statusColor(it))
            }
            Button(onClick = onNext, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.practice_next)) }
            OutlinedButton(onClick = onRepeat, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.practice_repeat)) }
        }
        Phase.FINISHED -> Unit
    }
}

@Composable
private fun Summary(summary: ChordPracticeState.Summary, onTryAgain: () -> Unit) {
    Text(stringResource(R.string.practice_summary, summary.correctStrings, summary.totalStrings), style = MaterialTheme.typography.headlineSmall)
    Text(stringResource(if (summary.correctAttempt) R.string.practice_summary_correct else R.string.practice_summary_wrong), style = MaterialTheme.typography.bodyLarge)
    summary.level?.let { MasteryBandLabel(it) }
    Button(onClick = onTryAgain, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.practice_try_again)) }
}

@Composable
private fun statusText(string: PracticeStringState): String = when {
    string.feedback == StringFeedback.CORRECT -> stringResource(R.string.practice_feedback_correct)
    string.feedback != null -> shortFeedback(string.feedback)
    string.skipped -> stringResource(R.string.practice_skipped)
    else -> stringResource(R.string.practice_waiting)
}

@Composable
private fun shortFeedback(feedback: StringFeedback): String = stringResource(
    when (feedback) {
        StringFeedback.CORRECT -> R.string.practice_feedback_correct
        StringFeedback.MUTED -> R.string.practice_short_muted
        StringFeedback.OTHER_NOTE -> R.string.practice_short_other_note
        StringFeedback.ALMOST -> R.string.practice_short_almost
        StringFeedback.OPEN_STRING -> R.string.practice_short_open_string
    },
)

@Composable
private fun feedbackText(feedback: StringFeedback): String = stringResource(
    when (feedback) {
        StringFeedback.CORRECT -> R.string.practice_feedback_correct
        StringFeedback.MUTED -> R.string.practice_feedback_muted
        StringFeedback.OTHER_NOTE -> R.string.practice_feedback_other_note
        StringFeedback.ALMOST -> R.string.practice_feedback_almost
        StringFeedback.OPEN_STRING -> R.string.practice_feedback_open_string
    },
)

@Composable
private fun statusColor(feedback: StringFeedback?): Color = when (feedback) {
    null -> MaterialTheme.colorScheme.onSurfaceVariant
    StringFeedback.CORRECT -> MaterialTheme.colorScheme.primary
    else -> MaterialTheme.colorScheme.error
}

/** Volume bar: from silence (−60 dB) to loud (0 dB). Presentation only. */
private fun volumeFraction(levelDb: Double?): Float =
    (((levelDb ?: -60.0) + 60.0) / 60.0).coerceIn(0.0, 1.0).toFloat()
