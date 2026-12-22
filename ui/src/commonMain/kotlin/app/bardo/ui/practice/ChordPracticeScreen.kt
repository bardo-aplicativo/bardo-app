package app.bardo.ui.practice

import app.bardo.tutoring.rhythm.BeatResult
import app.bardo.ui.components.rememberButtonFocus
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.Canvas
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import app.bardo.ui.platform.micDeniedMessage

import app.bardo.ui.platform.rememberMicrophoneAccess

import org.jetbrains.compose.resources.StringResource

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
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
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import app.bardo.ui.resources.*
import app.bardo.tutoring.practice.ChordPracticeState
import app.bardo.tutoring.practice.ChordPracticeState.Phase
import app.bardo.tutoring.practice.PracticeStringState
import app.bardo.tutoring.practice.StringFeedback
import app.bardo.ui.components.AdaptivePanes
import app.bardo.ui.components.isBigTextPhone
import app.bardo.ui.components.isNarrowWindow
import app.bardo.ui.components.windowHeight
import app.bardo.ui.components.BackArrowButton
import app.bardo.ui.components.BardoPrimaryButton

/** From this width on, the header of the practice fits in one line (title, "Rever o vídeo" and Tom). */
private val WIDE_HEADER: Dp = 480.dp

/** The widest the practice gets on a computer or tablet. */
private val MAX_PRACTICE_WIDTH: Dp = 960.dp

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
    onNeedHelp: () -> Unit = {},
    showSummary: Boolean = true,
    vm: ChordPracticeViewModel = viewModel(factory = ChordPracticeViewModel.Factory),
) {
    val mic = rememberMicrophoneAccess(askAtOnce = false)
    val hasMic = mic.granted
    // "Pausar": the microphone stays closed until "Continuar", even when the app comes back.
    var paused by rememberSaveable { mutableStateOf(false) }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, hasMic, paused) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> if (hasMic && !paused) vm.start()
                Lifecycle.Event.ON_PAUSE -> vm.pause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        if (hasMic && !paused && lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) vm.start()
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            vm.pause()
        }
    }

    val state by vm.state.collectAsState()
    ChordPracticeScreen(
        state = state,
        hasMic = hasMic,
        micDenied = mic.denied,
        onAllowMic = { mic.ask() },
        onNext = vm::next,
        onRepeat = vm::repeat,
        onSkip = vm::skip,
        onTryAgain = { paused = false; vm.restart(); if (hasMic) vm.start() },
        onRetryMic = vm::start,
        onExit = onExit,
        onWatchVideo = onWatchVideo,
        paused = paused,
        onPause = { paused = true },
        onResume = { paused = false },
        onNeedHelp = { vm.dismissHelp(); onNeedHelp() },
        onKeepTrying = vm::dismissHelp,
        showSummary = showSummary,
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
    paused: Boolean = false,
    onPause: (() -> Unit)? = null,
    onResume: () -> Unit = {},
    onNeedHelp: () -> Unit = {},
    onKeepTrying: () -> Unit = {},
    showSummary: Boolean = true,
) {
    val summary = state.summary.takeIf { showSummary }
    AnimatedContent(
        targetState = summary,
        transitionSpec = { (fadeIn() + scaleIn(initialScale = 0.92f)) togetherWith fadeOut() },
        label = "practice or complete",
    ) { finished ->
        if (finished != null) {
            LessonCompleteScreen(summary = finished, chordSymbol = state.chordSymbol, onPlayAgain = onTryAgain, onBackToTrail = onExit)
        } else {
            Box(Modifier.fillMaxSize()) {
                PracticeNeck(state, hasMic, micDenied, onAllowMic, onNext, onRepeat, onSkip, onRetryMic, onExit, onWatchVideo, paused, onPause, onResume)
                AnimatedVisibility(visible = state.needsHelp, enter = fadeIn() + scaleIn(initialScale = 0.9f), exit = fadeOut()) {
                    NeedHelpOverlay(onNeedHelp = onNeedHelp, onKeepTrying = onKeepTrying, onExit = onExit)
                }
            }
        }
    }
}

/**
 * After several results in a row that were not right (Figma "Lição-errado-final"): "Preciso de
 * ajuda!" goes back to the finger placement, "Quero continuar tentando" stays, and the link goes home.
 */
@Composable
private fun NeedHelpOverlay(onNeedHelp: () -> Unit, onKeepTrying: () -> Unit, onExit: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(Modifier.fillMaxSize(), color = colors.tertiary.copy(alpha = 0.95f), contentColor = colors.onTertiary) {
      BoxWithConstraints(Modifier.fillMaxSize()) {
        // A phone standing up with little height left: a smaller Tom, so the three choices show without scrolling.
        val tomSize = if (maxWidth < WIDE_HEADER && maxHeight < 640.dp) 140.dp else 260.dp
        AdaptivePanes(
            modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(24.dp),
            start = {
                Box(
                    Modifier.widthIn(max = tomSize).fillMaxWidth().aspectRatio(1f).align(Alignment.CenterHorizontally)
                        .background(colors.tertiaryContainer, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    TomHead(TomMood.CONFUSED, Modifier.fillMaxSize().padding(16.dp))
                }
            },
            end = {
                Text(
                    stringResource(Res.string.practice_help_title),
                    style = MaterialTheme.typography.headlineSmall,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
                BardoPrimaryButton(text = stringResource(Res.string.practice_help_need_help), onClick = onNeedHelp)
                // Dark ring on the light help card (WCAG 2.4.7).
                val ringFocus1 = rememberButtonFocus(MaterialTheme.colorScheme.onSurface)
                Button(
                    onClick = onKeepTrying,
                    interactionSource = ringFocus1.source, modifier = ringFocus1.modifier.then(Modifier.fillMaxWidth().heightIn(min = 56.dp)),
                    shape = RoundedCornerShape(32.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.surfaceVariant, contentColor = colors.onSurfaceVariant),
                ) { Text(stringResource(Res.string.practice_help_keep_trying), textAlign = TextAlign.Center) }
                TextButton(onClick = onExit, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                    Text(stringResource(Res.string.practice_help_go_home), color = colors.secondary, textAlign = TextAlign.Center)
                }
            },
        )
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
    paused: Boolean,
    onPause: (() -> Unit)?,
    onResume: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val mood = when {
        state.phase != Phase.SHOWING_RESULT -> TomMood.CALM
        state.current?.feedback == StringFeedback.CORRECT -> TomMood.HAPPY
        else -> TomMood.CONFUSED
    }
    // A small phone standing up (under 400 dp wide and 700 dp high): a lower neck and the chord
    // symbol beside Tom, so the string's result and its buttons fit a 320 × 568 screen.
    // Also with big system text on any phone standing up (WCAG 1.4.4, 2026-12-22).
    val small = (isNarrowWindow() && windowHeight() < SMALL_PHONE_HEIGHT) || isBigTextPhone()
    Surface(Modifier.fillMaxSize(), color = colors.tertiary, contentColor = colors.onTertiary) {
        // On a computer the practice keeps a readable width, centred, instead of a neck stretched end to end.
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            Column(
                Modifier.widthIn(max = MAX_PRACTICE_WIDTH).fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                // Narrow (phone standing up): "Rever o vídeo" and Tom go to a line of their own, so the
                // title is not squeezed into a thin column.
                BoxWithConstraints(Modifier.fillMaxWidth()) {
                    val wide = maxWidth >= WIDE_HEADER
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            BackArrowButton(onClick = onExit)
                            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                                Text(stringResource(Res.string.practice_title, chordName(LocalChordLesson.current.chord), state.chordSymbol), style = MaterialTheme.typography.headlineSmall, color = colors.inverseOnSurface)
                                val instructionStyle = if (small) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.bodyLarge
                                Text(fingerInstruction(state.strings), style = instructionStyle)
                                mutedStringsInstruction(state.strings)?.let { Text(it, style = instructionStyle) }
                                Text(stringResource(Res.string.practice_instructions), style = MaterialTheme.typography.bodyMedium)
                            }
                            if (wide) {
                                TextButton(onClick = onWatchVideo) { Text(stringResource(Res.string.practice_watch_video), color = colors.onTertiary) }
                                TomHead(mood, Modifier.size(72.dp))
                            }
                        }
                        if (!wide) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                TextButton(onClick = onWatchVideo) { Text(stringResource(Res.string.practice_watch_video), color = colors.onTertiary) }
                                // A small phone: the chord symbol sits in this line, so the result and
                                // "Próxima corda" show without scrolling.
                                if (small) ChordSymbolPill(state.chordSymbol)
                                TomHead(mood, Modifier.size(if (small) 48.dp else 56.dp))
                            }
                        }
                    }
                }

                if (!small) {
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { ChordSymbolPill(state.chordSymbol) }
                }
                // A taller neck when there is room, so the strings and fingers are easier to see.
                BoxWithConstraints(Modifier.fillMaxWidth()) {
                    Fretboard(
                        strings = state.strings,
                        currentIndex = state.currentIndex.takeIf { hasMic },
                        listening = state.phase == Phase.LISTENING,
                        volume = volumeFraction(state.levelDb),
                        description = neckDescription(state.strings),
                        modifier = Modifier.fillMaxWidth().height(neckHeight(small, maxWidth, windowHeight())),
                    )
                }

                val micError = state.micError // a local copy: the state comes from the shared module
                when {
                    micError != null -> MicrophoneErrorMessage(micError, onAllowMic, onRetryMic)
                    !hasMic -> {
                        Text(stringResource(if (micDenied) micDeniedMessage else Res.string.practice_mic_needed), style = MaterialTheme.typography.bodyLarge)
                        val ringFocus2 = rememberButtonFocus(MaterialTheme.colorScheme.onSecondary)
                        Button(interactionSource = ringFocus2.source, modifier = ringFocus2.modifier, onClick = onAllowMic, colors = yellowButton()) { Text(stringResource(Res.string.practice_mic_allow)) }
                    }
                    else -> {
                        state.current?.let { CurrentStringBar(state, it, onNext, onRepeat, onSkip, paused, small) }
                        if (onPause != null && state.current != null && state.phase != Phase.SHOWING_RESULT) {
                            val ringFocus3 = rememberButtonFocus(MaterialTheme.colorScheme.secondary)
                            OutlinedButton(onClick = if (paused) onResume else onPause, interactionSource = ringFocus3.source, modifier = ringFocus3.modifier.then(Modifier.align(Alignment.CenterHorizontally))) {
                                Icon(
                                    painterResource(if (paused) Res.drawable.ic_play else Res.drawable.ic_pause),
                                    contentDescription = null,
                                    tint = colors.onTertiary,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    stringResource(if (paused) Res.string.guided_resume else Res.string.guided_pause),
                                    color = colors.onTertiary,
                                    modifier = Modifier.padding(start = 8.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChordSymbolPill(symbol: String) {
    val colors = MaterialTheme.colorScheme
    Text(
        symbol,
        style = MaterialTheme.typography.headlineSmall,
        color = colors.onPrimary,
        modifier = Modifier.background(colors.primary, RoundedCornerShape(8.dp)).padding(horizontal = 12.dp, vertical = 2.dp),
    )
}

private val SMALL_PHONE_HEIGHT = 700.dp

/** Under the neck: which string to play, then how it came out, with the buttons. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CurrentStringBar(
    state: ChordPracticeState,
    current: PracticeStringState,
    onNext: () -> Unit,
    onRepeat: () -> Unit,
    onSkip: () -> Unit,
    paused: Boolean = false,
    small: Boolean = false,
) {
    val colors = MaterialTheme.colorScheme
    // Narrow (phone standing up): the buttons go under the result, in one line, so the text keeps
    // the whole width instead of breaking letter by letter beside them.
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val narrow = maxWidth < WIDE_HEADER
        val buttons: @Composable () -> Unit = {
            if (state.phase == Phase.SHOWING_RESULT) {
                val ringFocus4 = rememberButtonFocus(MaterialTheme.colorScheme.onSecondary)
                Button(interactionSource = ringFocus4.source, modifier = ringFocus4.modifier, onClick = onNext, colors = yellowButton()) { Text(stringResource(Res.string.practice_next), textAlign = TextAlign.Center) }
                val ringFocus5 = rememberButtonFocus(MaterialTheme.colorScheme.secondary)
                OutlinedButton(interactionSource = ringFocus5.source, modifier = ringFocus5.modifier, onClick = onRepeat) { Text(stringResource(Res.string.practice_repeat), color = colors.onTertiary, textAlign = TextAlign.Center) }
            } else {
                TextButton(onClick = onSkip) { Text(stringResource(Res.string.practice_skip), color = colors.onTertiary) }
            }
        }
        if (narrow) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                StringResult(state, current, paused, Modifier.fillMaxWidth(), small)
                FlowRow(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) { buttons() }
            }
        } else {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StringResult(state, current, paused, Modifier.weight(1f))
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) { buttons() }
            }
        }
    }
}

/** Which string to play, then how it came out. */
@Composable
private fun StringResult(state: ChordPracticeState, current: PracticeStringState, paused: Boolean, modifier: Modifier, small: Boolean = false) {
    val colors = MaterialTheme.colorScheme
    Column(modifier) {
        Text(
            stringResource(Res.string.practice_play_now, current.stringNumber) + " · " + current.noteName,
            style = MaterialTheme.typography.titleMedium,
        )
        AnimatedContent(
            targetState = current.feedback.takeIf { state.phase == Phase.SHOWING_RESULT },
            transitionSpec = { (fadeIn() + slideInVertically { it / 2 }) togetherWith fadeOut() },
            label = "string result",
        ) { feedback ->
            if (feedback == null && paused) {
                Text(stringResource(Res.string.practice_paused), style = MaterialTheme.typography.bodyLarge)
            } else if (feedback == null) {
                Column {
                    if (state.phase == Phase.LISTENING) {
                        // Large bold text: yellow on dark teal (4.3:1) passes as large text (WCAG 1.4.3).
                        Text(stringResource(Res.string.practice_headline_listening), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = colors.secondary)
                    }
                    Text(stringResource(Res.string.practice_listening), style = MaterialTheme.typography.bodyMedium)
                    val volume = stringResource(Res.string.practice_volume)
                    LinearProgressIndicator(
                        progress = { volumeFraction(state.levelDb) },
                        color = colors.secondary,
                        trackColor = colors.tertiaryContainer,
                        modifier = Modifier.widthIn(max = 260.dp).fillMaxWidth().padding(top = 4.dp).semantics { contentDescription = volume },
                    )
                }
            } else {
                // A short buzz for a right string, a stronger one otherwise; TalkBack reads the result (WCAG 4.1.3).
                val haptics = LocalHapticFeedback.current
                LaunchedEffect(feedback) {
                    haptics.performHapticFeedback(
                        if (feedback == StringFeedback.CORRECT) HapticFeedbackType.TextHandleMove else HapticFeedbackType.LongPress,
                    )
                }
                // A coloured strip, as in game-like learning apps: the same colours, ink and marks as the
                // play-along, so the colour is never the only clue (WCAG 1.4.1, 1.4.3).
                val result = stripResult(feedback)
                val ink = inkOn(result)
                Row(
                    Modifier.fillMaxWidth().padding(top = 4.dp).clip(RoundedCornerShape(16.dp)).background(resultColor(result)).padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (feedback != StringFeedback.ALMOST) {
                        Canvas(Modifier.size(26.dp)) { resultMark(center, size.minDimension / 2, result) }
                    }
                    Column(Modifier.weight(1f)) {
                        Text(
                            stringResource(headlineRes(feedback, current.stringNumber)),
                            style = if (small) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = ink,
                            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                        )
                        Text(feedbackText(feedback), style = if (small) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.bodyLarge, color = ink)
                    }
                }
            }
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
    return strings.map { string ->
        val hold = if (string.isOpen) stringResource(Res.string.practice_string_open)
        else stringResource(Res.string.practice_string_fretted, string.fret, string.finger ?: 0)
        val result = string.feedback?.let { stringResource(shortFeedbackRes(it)) }
            ?: if (string.skipped) stringResource(Res.string.practice_skipped) else null
        listOfNotNull(stringResource(Res.string.practice_string_name, string.stringNumber, spokenNoteName(string.noteName)), hold, result).joinToString(", ")
    }.joinToString("; ")
}

/** The big line of Figma "Lição-certo", "Lição-abafado" and "Lição-errado". */
private fun headlineRes(feedback: StringFeedback, stringNumber: Int): StringResource = when (feedback) {
    // Tom varies his praise from string to string, so six right strings never read the same.
    StringFeedback.CORRECT -> CORRECT_HEADLINES[stringNumber % CORRECT_HEADLINES.size]
    StringFeedback.MUTED -> Res.string.practice_headline_not_heard
    else -> Res.string.practice_headline_try_again
}

private fun shortFeedbackRes(feedback: StringFeedback): StringResource = when (feedback) {
    StringFeedback.CORRECT -> Res.string.practice_feedback_correct
    StringFeedback.MUTED -> Res.string.practice_short_muted
    StringFeedback.OTHER_NOTE -> Res.string.practice_short_other_note
    StringFeedback.ALMOST -> Res.string.practice_short_almost
    StringFeedback.OPEN_STRING -> Res.string.practice_short_open_string
}

@Composable
private fun feedbackText(feedback: StringFeedback): String = stringResource(
    when (feedback) {
        StringFeedback.CORRECT -> Res.string.practice_feedback_correct
        StringFeedback.MUTED -> Res.string.practice_feedback_muted
        StringFeedback.OTHER_NOTE -> Res.string.practice_feedback_other_note
        StringFeedback.ALMOST -> Res.string.practice_feedback_almost
        StringFeedback.OPEN_STRING -> Res.string.practice_feedback_open_string
    },
)

private val CORRECT_HEADLINES = listOf(
    Res.string.practice_headline_correct,
    Res.string.practice_headline_correct_2,
    Res.string.practice_headline_correct_3,
)

/** The play-along colour of a string result: teal right, yellow "quase", red the rest. */
private fun stripResult(feedback: StringFeedback): BeatResult = when (feedback) {
    StringFeedback.CORRECT -> BeatResult.RIGHT
    StringFeedback.ALMOST -> BeatResult.EARLY
    else -> BeatResult.WRONG_CHORD
}

/** Volume bar: from silence (−60 dB) to loud (0 dB). Presentation only. */
private fun volumeFraction(levelDb: Double?): Float =
    (((levelDb ?: -60.0) + 60.0) / 60.0).coerceIn(0.0, 1.0).toFloat()

/**
 * The neck's height: low on a small phone, a quarter of the width elsewhere, and on a tall wide screen
 * (a computer at 1600 × 900 or Full HD, a tablet) it grows with the window, so the lower half does not stay empty (2026-12-22).
 */
private fun neckHeight(small: Boolean, width: Dp, windowHeight: Dp): Dp {
    if (small) return 88.dp
    val byWidth = (width / 4.5f).coerceIn(150.dp, 210.dp)
    if (width < TALL_NECK_MIN_WIDTH) return byWidth
    return (windowHeight - TALL_NECK_ROOM).coerceIn(byWidth, TALL_NECK_MAX)
}

/** From this width the neck may grow with the window's height. */
private val TALL_NECK_MIN_WIDTH = 700.dp
/** The lesson bar, the header, the chord symbol, the result and its buttons, left out of the window's height. */
private val TALL_NECK_ROOM = 440.dp
/** The neck never gets taller than this. */
private val TALL_NECK_MAX = 400.dp
