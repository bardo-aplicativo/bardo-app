package app.bardo.ui.practice

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import app.bardo.R
import app.bardo.tutoring.practice.ChordPracticeState
import app.bardo.tutoring.practice.ChordPracticeState.Phase
import app.bardo.tutoring.practice.PracticeStringState
import app.bardo.tutoring.practice.StringFeedback
import app.bardo.ui.components.BackArrowButton

/**
 * Lesson 3, the practice: Mi menor string by string on an animated neck (Figma "Lição-video",
 * node 824:548), then "Lição Concluída!" ([LessonCompleteScreen]). It asks for the microphone,
 * opens it while in front and closes it in the background (docs/componentes.md, section 2).
 *
 * @param onExit the back arrow and "Voltar à trilha".
 * @param onWatchVideo "Rever o vídeo": back to the Mi menor video, which closes the microphone.
 */
@Composable
fun ChordPracticeRoute(
    onExit: () -> Unit = {},
    onWatchVideo: () -> Unit = {},
    vm: ChordPracticeViewModel = viewModel(factory = ChordPracticeViewModel.Factory),
) {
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
    ChordPracticeScreen(
        state = state,
        hasMic = hasMic,
        micDenied = askedOnce && !hasMic,
        onAllowMic = { askMic.launch(Manifest.permission.RECORD_AUDIO) },
        onNext = vm::next,
        onRepeat = vm::repeat,
        onSkip = vm::skip,
        onTryAgain = { vm.restart(); if (hasMic) vm.start() },
        onRetryMic = vm::start,
        onExit = onExit,
        onWatchVideo = onWatchVideo,
    )
}

/** Shows [state]: the neck while playing, "Lição Concluída!" at the end. Decides nothing. */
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
    onExit: () -> Unit = {},
    onWatchVideo: () -> Unit = {},
) {
    val summary = state.summary
    AnimatedContent(
        targetState = summary,
        transitionSpec = { (fadeIn() + scaleIn(initialScale = 0.92f)) togetherWith fadeOut() },
        label = "practice or complete",
    ) { finished ->
        if (finished != null) {
            LessonCompleteScreen(summary = finished, chordSymbol = state.chordSymbol, onPlayAgain = onTryAgain, onBackToTrail = onExit)
        } else {
            PracticeNeck(state, hasMic, micDenied, onAllowMic, onNext, onRepeat, onSkip, onRetryMic, onExit, onWatchVideo)
        }
    }
}

@Composable
private fun PracticeNeck(
    state: ChordPracticeState,
    hasMic: Boolean,
    micDenied: Boolean,
    onAllowMic: () -> Unit,
    onNext: () -> Unit,
    onRepeat: () -> Unit,
    onSkip: () -> Unit,
    onRetryMic: () -> Unit,
    onExit: () -> Unit,
    onWatchVideo: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Surface(Modifier.fillMaxSize(), color = colors.tertiary, contentColor = colors.onTertiary) {
        Column(
            Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BackArrowButton(onClick = onExit)
                Column(Modifier.weight(1f).padding(start = 12.dp)) {
                    Text(stringResource(R.string.practice_title, state.chordSymbol), style = MaterialTheme.typography.headlineSmall, color = colors.inverseOnSurface)
                    Text(stringResource(R.string.practice_instructions), style = MaterialTheme.typography.bodyMedium)
                }
                TextButton(onClick = onWatchVideo) { Text(stringResource(R.string.practice_watch_video), color = colors.onTertiary) }
            }

            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text(
                    state.chordSymbol,
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.onPrimary,
                    modifier = Modifier.background(colors.primary, RoundedCornerShape(8.dp)).padding(horizontal = 12.dp, vertical = 2.dp),
                )
            }
            Fretboard(
                strings = state.strings,
                currentIndex = state.currentIndex.takeIf { hasMic },
                listening = state.phase == Phase.LISTENING,
                volume = volumeFraction(state.levelDb),
                description = neckDescription(state.strings),
                modifier = Modifier.fillMaxWidth().height(150.dp),
            )

            when {
                state.micError != null -> MicrophoneErrorMessage(state.micError, onAllowMic, onRetryMic)
                !hasMic -> {
                    Text(stringResource(if (micDenied) R.string.practice_mic_denied else R.string.practice_mic_needed), style = MaterialTheme.typography.bodyLarge)
                    Button(onClick = onAllowMic, colors = yellowButton()) { Text(stringResource(R.string.practice_mic_allow)) }
                }
                else -> state.current?.let { CurrentStringBar(state, it, onNext, onRepeat, onSkip) }
            }
        }
    }
}

/** Under the neck: which string to play, then how it came out, with the buttons. */
@Composable
private fun CurrentStringBar(
    state: ChordPracticeState,
    current: PracticeStringState,
    onNext: () -> Unit,
    onRepeat: () -> Unit,
    onSkip: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(Modifier.weight(1f)) {
            Text(
                stringResource(R.string.practice_play_now, current.stringNumber) + " · " + current.noteName,
                style = MaterialTheme.typography.titleMedium,
            )
            AnimatedContent(
                targetState = current.feedback.takeIf { state.phase == Phase.SHOWING_RESULT },
                transitionSpec = { (fadeIn() + slideInVertically { it / 2 }) togetherWith fadeOut() },
                label = "string result",
            ) { feedback ->
                if (feedback == null) {
                    Column {
                        Text(stringResource(R.string.practice_listening), style = MaterialTheme.typography.bodyMedium)
                        val volume = stringResource(R.string.practice_volume)
                        LinearProgressIndicator(
                            progress = { volumeFraction(state.levelDb) },
                            color = colors.secondary,
                            trackColor = colors.tertiaryContainer,
                            modifier = Modifier.widthIn(max = 260.dp).fillMaxWidth().padding(top = 4.dp).semantics { contentDescription = volume },
                        )
                    }
                } else {
                    Text(feedbackText(feedback), style = MaterialTheme.typography.bodyLarge, color = feedbackColor(feedback))
                }
            }
        }
        if (state.phase == Phase.SHOWING_RESULT) {
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Button(onClick = onNext, colors = yellowButton()) { Text(stringResource(R.string.practice_next)) }
                OutlinedButton(onClick = onRepeat) { Text(stringResource(R.string.practice_repeat), color = colors.onTertiary, textAlign = TextAlign.Center) }
            }
        } else {
            TextButton(onClick = onSkip) { Text(stringResource(R.string.practice_skip), color = colors.onTertiary) }
        }
    }
}

@Composable
private fun yellowButton() = ButtonDefaults.buttonColors(
    containerColor = MaterialTheme.colorScheme.secondary,
    contentColor = MaterialTheme.colorScheme.onSecondary,
)

/** What the screen reader says for the neck: each string, how to hold it and how it came out. */
@Composable
private fun neckDescription(strings: List<PracticeStringState>): String {
    val res = LocalResources.current
    return strings.joinToString("; ") { string ->
        val hold = if (string.isOpen) res.getString(R.string.practice_string_open)
        else res.getString(R.string.practice_string_fretted, string.fret, string.finger ?: 0)
        val result = string.feedback?.let { res.getString(shortFeedbackRes(it)) }
            ?: if (string.skipped) res.getString(R.string.practice_skipped) else null
        listOfNotNull(res.getString(R.string.practice_string_name, string.stringNumber, string.noteName), hold, result).joinToString(", ")
    }
}

private fun shortFeedbackRes(feedback: StringFeedback): Int = when (feedback) {
    StringFeedback.CORRECT -> R.string.practice_feedback_correct
    StringFeedback.MUTED -> R.string.practice_short_muted
    StringFeedback.OTHER_NOTE -> R.string.practice_short_other_note
    StringFeedback.ALMOST -> R.string.practice_short_almost
    StringFeedback.OPEN_STRING -> R.string.practice_short_open_string
}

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

/** On the dark teal background: yellow for right and "quase", light red for the other results. */
@Composable
private fun feedbackColor(feedback: StringFeedback): Color = when (feedback) {
    StringFeedback.CORRECT, StringFeedback.ALMOST -> MaterialTheme.colorScheme.secondary
    else -> MaterialTheme.colorScheme.errorContainer
}

/** Volume bar: from silence (−60 dB) to loud (0 dB). Presentation only. */
private fun volumeFraction(levelDb: Double?): Float =
    (((levelDb ?: -60.0) + 60.0) / 60.0).coerceIn(0.0, 1.0).toFloat()
