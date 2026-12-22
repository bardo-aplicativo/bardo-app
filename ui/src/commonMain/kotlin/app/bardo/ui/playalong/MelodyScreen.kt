package app.bardo.ui.playalong

import app.bardo.tutoring.rhythm.MelodySpeed
import app.bardo.ui.components.rememberButtonFocus
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.selectable
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.animation.core.withInfiniteAnimationFrameNanos
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import app.bardo.ui.components.VerticallyCentred
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.LocalIndication
import app.bardo.ui.components.focusRing
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.material3.Icon
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import app.bardo.domain.StringTarget
import app.bardo.learner.StrumAttempt
import app.bardo.tutoring.gamification.Reward
import app.bardo.tutoring.rhythm.BeatResult
import app.bardo.ui.practice.RewardCard
import app.bardo.ui.practice.PassStatTiles
import app.bardo.tutoring.rhythm.MelodyState
import app.bardo.tutoring.rhythm.MelodyTrack
import app.bardo.tutoring.rhythm.TimedStrumState
import app.bardo.tutoring.gamification.PracticeEvent
import androidx.compose.runtime.CompositionLocalProvider
import app.bardo.ui.components.BackArrowButton
import app.bardo.ui.components.retryKey
import app.bardo.ui.components.spaceBarAction
import app.bardo.ui.practice.countInNumber
import app.bardo.ui.practice.NextSong
import app.bardo.ui.practice.PassEndButtons
import app.bardo.ui.platform.hasKeyboard
import app.bardo.ui.components.LockToLandscape
import app.bardo.ui.platform.micDeniedMessage
import app.bardo.ui.platform.rememberMicrophoneAccess
import app.bardo.ui.practice.LaneItem
import app.bardo.ui.practice.MicrophoneErrorMessage
import app.bardo.ui.practice.PlayAlongFeedback
import app.bardo.ui.practice.PlayAlongLegend
import app.bardo.ui.practice.PlayAlongProgress
import app.bardo.ui.practice.PlayAlongTopBar
import app.bardo.ui.practice.LocalSongRecord
import app.bardo.ui.practice.ResultBreakdown
import app.bardo.ui.practice.RhythmLane
import app.bardo.ui.practice.TomHead
import app.bardo.ui.practice.MAX_CONTENT_WIDTH
import app.bardo.ui.practice.TomBeside
import app.bardo.ui.practice.TomMood
import app.bardo.ui.practice.SpeedUp
import app.bardo.ui.practice.defaultBests
import app.bardo.ui.practice.spokenNoteName
import app.bardo.ui.resources.*
import app.bardo.ui.audio.ListenButton
import app.bardo.ui.audio.PassSoundtrack
import app.bardo.ui.audio.ReferenceTrack
import app.bardo.ui.theme.FretboardColors
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import kotlin.math.ceil
import kotlin.math.floor

/**
 * A melody that plays along, scrolling sideways (decided on 2026-12-15), lying down like the lessons.
 * The notes come along their strings to the yellow line, each with its fret; the student plucks the
 * note when it gets there. Evaluated (the note and the time) but **outside the BKT**: nothing is
 * recorded. The microphone closes when the screen leaves or goes to the background.
 */
@Composable
fun MelodyRoute(track: MelodyTrack, onExit: () -> Unit, next: NextSong? = null) {
    // The chosen speed makes a new pass with the melody at that tempo. It opens on the speed the
    // Tutoring suggests from the records (2026-12-18).
    val suggested = remember(track.id) { MelodySpeed.suggested(defaultBests(), track.id) }
    var speed by rememberSaveable(track.id) { mutableStateOf(suggested) }
    val timed = remember(track, speed) { speed.apply(track) }
    val vm: MelodyViewModel = viewModel(key = "melody-${track.id}-${speed.name}", factory = MelodyViewModel.factory(timed))
    MelodyRoute(timed, onExit, vm, speed, onSpeed = { speed = it }, next = next)
}

@Composable
private fun MelodyRoute(
    track: MelodyTrack,
    onExit: () -> Unit,
    vm: MelodyViewModel,
    speed: MelodySpeed,
    onSpeed: (MelodySpeed) -> Unit,
    next: NextSong?,
) {
    LockToLandscape()
    val mic = rememberMicrophoneAccess(askAtOnce = false)
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_PAUSE) vm.hold() }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            vm.pause()
        }
    }
    val state by vm.state.collectAsState()
    val reward by vm.reward.collectAsState()
    // The record of this melody at this speed, to beat during the pass (2026-12-18); read again
    // when a new pass gets ready, so a retry shows the record just made.
    val record = remember(track.id, track.beatsPerMinute, state.phase == TimedStrumState.Phase.READY) {
        defaultBests()[PracticeEvent.melodySongId(track.id, track.beatsPerMinute)]
    }
    // The Tom's speed tip follows the records too: after a pass that earned the first star, it stops
    // saying "comece no Devagar" (2026-12-18). The speed chosen stays the student's.
    val tip = remember(track.id, state.phase == TimedStrumState.Phase.READY) { MelodySpeed.suggested(defaultBests(), track.id) }
    CompositionLocalProvider(LocalSongRecord provides record) { MelodyScreen(
        reward = reward,
        title = melodyTitle(track),
        track = track,
        state = state,
        noteSeconds = vm.noteSeconds,
        countInSeconds = vm.countInSeconds,
        songSeconds = vm::songSeconds,
        hasMic = mic.granted,
        micDenied = mic.denied,
        onAllowMic = { mic.ask() },
        onStart = vm::start,
        onStop = vm::hold,
        onResume = vm::resume,
        next = next,
        speed = speed,
        onSpeed = onSpeed,
        suggested = tip,
        onTryAgain = vm::reset,
        onExit = onExit,
    ) }
}

/** Shows [state]. [songSeconds] says where the melody is, read on every frame to move the notes. */
@Composable
fun MelodyScreen(
    title: String,
    track: MelodyTrack,
    state: MelodyState,
    reward: Reward? = null,
    noteSeconds: List<Double>,
    countInSeconds: List<Double>,
    songSeconds: () -> Double?,
    hasMic: Boolean,
    micDenied: Boolean,
    onAllowMic: () -> Unit,
    onStart: () -> Unit,
    onStop: () -> Unit,
    onTryAgain: () -> Unit,
    onExit: () -> Unit,
    onResume: () -> Unit = {},
    next: NextSong? = null,
    speed: MelodySpeed? = null,
    onSpeed: (MelodySpeed) -> Unit = {},
    suggested: MelodySpeed? = null,
) {
    val colors = MaterialTheme.colorScheme
    var now by remember { mutableStateOf<Double?>(null) }
    PassSoundtrack(state.phase == TimedStrumState.Phase.PLAYING, remember(track) { { ReferenceTrack.of(track) } }, songSeconds)
    LaunchedEffect(state.phase) {
        now = state.pausedAtSeconds
        if (state.phase == TimedStrumState.Phase.PLAYING) {
            while (true) withInfiniteAnimationFrameNanos { now = songSeconds() }
        }
    }
    val names = track.noteNames

    val spaceAction: (() -> Unit)? = when {
        state.phase == TimedStrumState.Phase.PLAYING -> onStop
        state.pausedAtSeconds != null -> onResume
        state.phase == TimedStrumState.Phase.READY && hasMic && state.micError == null -> onStart
        else -> null
    }
    Surface(
        Modifier.fillMaxSize().retryKey(onTryAgain.takeIf { state.phase == TimedStrumState.Phase.FINISHED }).spaceBarAction(listOf(state.phase, state.pausedAtSeconds, hasMic), spaceAction),
        color = colors.tertiary,
        contentColor = colors.onTertiary,
    ) {
        // On a computer or tablet the lesson keeps a readable width, centred.
        BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            // A phone standing up: a smaller Tom, so the instructions next to it keep their width.
            val narrow = maxWidth < NARROW_SCREEN
            // A phone lying down: a low lane and the details under the buttons, so "Começar" shows without scrolling (2026-12-18).
            // Not on a narrow phone standing up: inside the guided lesson, a 320 × 568 phone has less than 480 dp left
            // under the stage bar, and was taken for a phone lying down (2026-12-22).
            val short = maxHeight < 480.dp && !narrow
            // On a tall computer screen the end of the pass is centred in the window (2026-12-22).
            val endMinHeight = if (!short && maxWidth >= WIDE_LANE_WIDTH) maxHeight - END_TOP_SPACE else 0.dp
            // A small phone standing up (narrow and under 700 dp high, 2026-12-22): the explanation after the
            // buttons too, so "Começar" shows without scrolling on a 320 × 568 screen.
            // With big system text (WCAG 1.4.4, 2026-12-22) on any phone standing up, as the text takes the screen.
            val introLate = short || (narrow && maxHeight < 700.dp * LocalDensity.current.fontScale.coerceAtLeast(1f))
            // Wide enough for the two-column summary at the end of the pass (the column has 16 dp of padding on each side).
            // Room for the start buttons in a column beside the explanation (a computer or tablet lying down).
            val sideActions = maxWidth - 32.dp >= SIDE_ACTIONS_WIDTH
            val tomSize = if (narrow) 52.dp else 80.dp
            // Before the pass the lane stays low, so "Começar" shows without scrolling (2026-12-18).
            val textScale = LocalDensity.current.fontScale.coerceAtLeast(1f)
            val laneHeight = when {
                state.phase == TimedStrumState.Phase.FINISHED -> 110.dp
                // Inside the guided lesson on a small phone lying down (568 × 320, 2026-12-22), less than 290 dp are left
                // under the stage bar: the lane gets lower still, so "Começar" (or "Permitir o microfone") shows.
                short && state.phase == TimedStrumState.Phase.READY -> (maxHeight - SHORT_READY_ROOM).coerceIn(72.dp, 110.dp)
                // A small window on a computer at 400% zoom (WCAG 1.4.10, 2026-12-22): low lane, so "Começar" shows.
                narrow && maxHeight < 400.dp && state.phase == TimedStrumState.Phase.READY -> 110.dp
                narrow && state.phase == TimedStrumState.Phase.READY -> 170.dp
                // A computer or tablet lying down (2026-12-22): the start buttons sit in a column beside the explanation,
                // so the lane grows into the empty strip under it (1024 × 768, 1280 × 720).
                sideActions && state.phase == TimedStrumState.Phase.READY ->
                    maxOf(maxHeight * 0.3f, maxHeight - READY_SIDE_ROOM).coerceIn(170.dp, 400.dp)
                // A tablet or open foldable standing up (2026-12-22): the lane grows into the empty strip under the
                // start buttons, so the strings and fret numbers are easier to read (768 × 1024, 600 × 960).
                !narrow && maxHeight >= 700.dp && state.phase == TimedStrumState.Phase.READY ->
                    maxOf(maxHeight * 0.3f, maxHeight - READY_TALL_ROOM).coerceIn(170.dp, 400.dp)
                state.phase == TimedStrumState.Phase.READY -> (maxHeight * 0.3f).coerceIn(170.dp, 280.dp)
                // A small phone standing up (2026-12-22): a lower lane during the pass, so the Tom's feedback and
                // "Pausar" (or "Parar sem contar") show without scrolling on a 320 × 568 screen.
                narrow && maxHeight < 400.dp -> 110.dp
                // A folded phone (under 300 dp wide, 2026-12-22): the Tom's sentence wraps into more lines, so the lane
                // leaves 60 dp more below it and "Parar sem contar" (or "Pausar") still shows on a 280 × 653 screen.
                narrow && maxHeight < 700.dp && maxWidth < 300.dp -> (maxHeight - 420.dp * textScale).coerceIn(170.dp, 280.dp)
                narrow && maxHeight < 700.dp -> (maxHeight - 360.dp * textScale).coerceIn(170.dp, 280.dp)
                // A tall phone or foldable standing up (2026-12-22): the lane grows into the empty half of the screen,
                // so the strings are further apart and easier to read from the guitar (412 × 915, 600 × 960). It leaves the same
                // 360 dp as on a small phone, which fits the Tom's feedback and the buttons (no empty fifth under them).
                // With big system text (WCAG 1.4.4, 2026-12-22) the room under the lane grows with the text, so the
                // Tom's feedback and "Parar sem contar" still show at 160% (the lane down to 170 dp).
                !short && maxWidth < WIDE_LANE_WIDTH -> (maxHeight - 360.dp * textScale).coerceIn(minOf(300.dp, maxOf(170.dp, 300.dp / textScale)), 520.dp)
                // A large phone lying down (2026-12-22): the lane leaves room for the Tom's feedback below it, even when the window is wide.
                // Under the stage bar of the guided lesson on a small phone lying down (568 × 320, 2026-12-22), down to 80 dp,
                // so "Parar sem contar" (or "Pausar") still shows.
                short -> (maxHeight - 200.dp).coerceIn(80.dp, 220.dp)
                // On a computer or tablet the lane grows during the pass, so the notes are easier to read from the guitar (2026-12-18).
                // On a tall computer screen (1600 × 900, Full HD) the lane takes all but 300 dp, so no quarter of the screen stays empty (2026-12-22).
                maxWidth >= WIDE_LANE_WIDTH -> maxOf(maxHeight * 0.6f, maxHeight - 300.dp).coerceIn(300.dp, 720.dp)
                else -> (maxHeight * 0.5f).coerceIn(170.dp, 300.dp)
            }
            Column(
                Modifier.widthIn(max = MAX_CONTENT_WIDTH).fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                PlayAlongTopBar(title, state.notes, onExit)
                // At the end of the pass the empty lane hides, so the buttons and the rows of each chord show without
                // scrolling: first lying down and on wide windows (2026-12-18), then on every screen (2026-12-22).
                if (state.phase != TimedStrumState.Phase.FINISHED) RhythmLane(
                    items = noteSeconds.mapIndexed { i, t ->
                        val note = track.notes[i]
                        LaneItem(t, note.beats * track.beatSeconds, note.target.string.number, names[i], note.target.fret, state.notes.getOrNull(i) ?: BeatResult.PENDING)
                    },
                    countIn = countInSeconds,
                    beatSeconds = track.beatSeconds,
                    beatsPerBar = track.beatsPerBar,
                    now = now ?: 0.0,
                    volume = (((state.levelDb ?: -60.0) + 60.0) / 60.0).coerceIn(0.0, 1.0).toFloat(),
                    showItems = state.phase != TimedStrumState.Phase.FINISHED,
                    description = stringResource(Res.string.melody_lane_description, title),
                    modifier = Modifier.fillMaxWidth().height(laneHeight),
                    bigCount = if (state.phase != TimedStrumState.Phase.PLAYING) null
                    else state.resumeAtSeconds?.let { at ->
                        now?.takeIf { it < at }?.let { ceil((at - it) / track.beatSeconds).toInt().coerceAtLeast(1).toString() }
                    } ?: countInNumber(now, countInSeconds.size, track.beatSeconds),
                )
                val summary = state.summary
                when {
                    // On a tall computer screen the end of the pass sits in the middle of the window, not at the top (2026-12-22).
                    state.phase == TimedStrumState.Phase.FINISHED && summary != null -> VerticallyCentred(endMinHeight) { TomBeside(if (summary.correct) TomMood.HAPPY else TomMood.CONFUSED, 96.dp) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            val faster = speed?.let { current -> reward?.stars?.let { MelodySpeed.stepUp(current, it) } }
                            val fasterLabel = faster?.let {
                                stringResource(if (it == MelodySpeed.FAST) Res.string.melody_speed_up_fast else Res.string.melody_speed_up_normal)
                            }
                            val buttons: @Composable () -> Unit = {
                                PassEndButtons(onTryAgain, onExit, next, faster?.let { SpeedUp(fasterLabel.orEmpty()) { onSpeed(it) } })
                            }
                            val result: @Composable () -> Unit = {
                                Text(
                                    stringResource(if (summary.correct) Res.string.lesson_complete_title else Res.string.lesson_complete_title_retry),
                                    style = MaterialTheme.typography.headlineMedium,
                                )
                                Text(stringResource(Res.string.melody_summary, summary.onTimeAndRight, summary.notes), style = MaterialTheme.typography.titleMedium)
                                Text(
                                    if (summary.correct) stringResource(Res.string.melody_summary_correct)
                                    else stringResource(Res.string.melody_summary_wrong, StrumAttempt.MIN_PERCENT),
                                    style = MaterialTheme.typography.bodyLarge,
                                )
                            }
                            val tiles: @Composable () -> Unit = {
                                PassStatTiles(state.notes, reward?.xp)
                                ResultBreakdown(state.notes)
                            }
                            // The string that came out worst, to practise (2026-12-18; MelodyTrack.stringToPractise).
                            val practise: @Composable () -> Unit = {
                                track.stringToPractise(state.notes)?.let { string ->
                                    Text(
                                        stringResource(Res.string.melody_practise_string, string.number),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = colors.onSecondary,
                                        modifier = Modifier.background(colors.secondary, RoundedCornerShape(12.dp)).padding(horizontal = 12.dp, vertical = 6.dp),
                                    )
                                }
                            }
                            BoxWithConstraints(Modifier.fillMaxWidth()) {
                                if (maxWidth >= TWO_COLUMN_SUMMARY) {
                                    // A computer or a tablet lying down (2026-12-18): result, next step and tiles on the left, the prize on the right.
                                    Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) { result(); buttons(); tiles() }
                                        // The string to practise under the prize, in the right column (2026-12-22): at the bottom
                                        // of the left one it was below the fold on a 1024 × 600 screen.
                                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) { reward?.let { RewardCard(it) }; practise() }
                                    }
                                } else {
                                    // A tablet standing up (2026-12-22): tiles and prize share the prize card's width.
                                    Column(Modifier.widthIn(max = 560.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        result()
                                        // The next step right under the result: first on a phone lying down (2026-12-18), then in
                                        // every single column (2026-12-22), so "Próxima música" shows without scrolling.
                                        buttons()
                                        tiles()
                                        practise()
                                        reward?.let { RewardCard(it) }
                                    }
                                }
                            }
                        }
                    } }
                    state.phase == TimedStrumState.Phase.PLAYING -> {
                        PlayAlongProgress(
                            ((now ?: 0.0) / (noteSeconds.last() + track.notes.last().beats * track.beatSeconds)).toFloat(),
                            stringResource(Res.string.melody_progress, state.notes.count { it == BeatResult.RIGHT }, state.notes.size),
                        )
                        PlayAlongFeedback(state.notes, headline(state, now, countInSeconds.size, track.beatSeconds), nextNote(track, names, noteSeconds, now)) {
                            val ringFocus1 = rememberButtonFocus(MaterialTheme.colorScheme.secondary)
                            OutlinedButton(interactionSource = ringFocus1.source, modifier = ringFocus1.modifier, onClick = onStop) {
                                Icon(painterResource(Res.drawable.ic_pause), contentDescription = null, Modifier.size(18.dp), tint = colors.onTertiary)
                                Spacer(Modifier.width(8.dp))
                                Text(stringResource(Res.string.guided_pause), color = colors.onTertiary)
                            }
                        }
                    }
                    state.pausedAtSeconds != null -> Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        TomHead(TomMood.CALM, Modifier.size(tomSize))
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                stringResource(Res.string.melody_paused_title),
                                style = MaterialTheme.typography.headlineSmall,
                                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                            )
                            Text(stringResource(Res.string.melody_progress, state.notes.count { it == BeatResult.RIGHT }, state.notes.size), style = MaterialTheme.typography.titleMedium)
                            Text(stringResource(Res.string.melody_paused_body), style = MaterialTheme.typography.bodyLarge)
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                val ringFocus2 = rememberButtonFocus(MaterialTheme.colorScheme.onSecondary)
                                Button(interactionSource = ringFocus2.source, modifier = ringFocus2.modifier, onClick = onResume, colors = yellow(), contentPadding = PaddingValues(horizontal = 28.dp, vertical = 14.dp)) {
                                    Icon(painterResource(Res.drawable.ic_play), contentDescription = null, Modifier.size(20.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(stringResource(Res.string.guided_resume), style = MaterialTheme.typography.titleMedium)
                                }
                                val ringFocus3 = rememberButtonFocus(MaterialTheme.colorScheme.secondary)
                                OutlinedButton(interactionSource = ringFocus3.source, modifier = ringFocus3.modifier, onClick = onTryAgain) { Text(stringResource(Res.string.melody_restart), color = colors.onTertiary) }
                            }
                        }
                    }
                    else -> {
                        val listen: @Composable () -> Unit = { ListenButton(remember(track) { { ReferenceTrack.of(track) } }) }
                        val micError = state.micError
                        val main: @Composable () -> Unit = {
                            when {
                                micError != null -> {}
                                !hasMic -> {
                                    val ringFocus4 = rememberButtonFocus(MaterialTheme.colorScheme.onSecondary)
                                    Button(interactionSource = ringFocus4.source, modifier = ringFocus4.modifier, onClick = onAllowMic, colors = yellow()) { Text(stringResource(Res.string.practice_mic_allow)) }
                                }
                                else -> Button(onClick = onStart, colors = yellow(), contentPadding = PaddingValues(horizontal = 36.dp, vertical = 14.dp)) {
                                    Text(stringResource(Res.string.timed_strum_start), style = MaterialTheme.typography.titleMedium)
                                }
                            }
                        }
                        val micText: @Composable () -> Unit = {
                            if (micError == null && !hasMic) {
                                Text(stringResource(if (micDenied) micDeniedMessage else Res.string.melody_mic_needed), style = MaterialTheme.typography.bodyLarge)
                            }
                        }
                        // A computer screen (2026-12-19): "Ouvir a música" and "Começar" in a column on the right,
                        // in the empty space beside the explanation, so they show without scrolling.
                        val side = sideActions && !short && micError == null
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            TomHead(TomMood.CALM, Modifier.size(tomSize))
                            // A wide window (2026-12-18, WCAG 1.4.8): lines of about 80 characters at most, easier to read.
                            Column(Modifier.weight(1f, fill = false).widthIn(max = READABLE_WIDTH), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                val intro: @Composable () -> Unit = {
                                    Text(stringResource(Res.string.melody_body, track.beatsPerMinute), style = MaterialTheme.typography.bodyLarge)
                                }
                                if (!introLate) intro()
                                // A phone lying down: the "Dica do Tom" after the buttons, so "Começar" shows without scrolling (2026-12-22).
                                speed?.let { SpeedChooser(it, onSpeed, suggested.takeUnless { short }) }
                                // On a phone standing up the buttons come before the legend and the notes, so
                                // "Começar" shows without scrolling (2026-12-18, responsiveness).
                                val details: @Composable () -> Unit = {
                                    PlayAlongLegend()
                                    if (hasKeyboard()) {
                                        Text(stringResource(Res.string.play_along_space_hint), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.inverseOnSurface)
                                    }
                                    Text(stringResource(Res.string.melody_not_in_bkt), style = MaterialTheme.typography.bodyMedium, color = colors.inverseOnSurface)
                                }
                                if (!(narrow || short)) details()
                                if (side) {
                                    // Shown in the column on the right.
                                } else if (micError != null) {
                                    listen()
                                    MicrophoneErrorMessage(micError, onAllowMic, onStart)
                                } else if (short) {
                                    // A phone lying down: "Ouvir a música" and the main button side by side,
                                    // the explanations after them (2026-12-18).
                                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) { listen(); main() }
                                    if (speed != null) suggested?.let { SpeedHint(it) }
                                    micText()
                                } else if (introLate) {
                                    listen()
                                    main()
                                    micText()
                                } else {
                                    listen()
                                    micText()
                                    main()
                                }
                                if (introLate) intro()
                                if (narrow || short) details()
                            }
                            if (side) {
                                Column(Modifier.padding(start = 12.dp).width(SIDE_ACTIONS_COLUMN), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    micText()
                                    main()
                                    listen()
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** The count to get ready, then how the last note came out. */
@Composable
private fun headline(state: MelodyState, now: Double?, countInBeats: Int, beatSeconds: Double): String {
    val beat = now?.let { floor(it / beatSeconds).toInt() } ?: 0
    val resumeAt = state.resumeAtSeconds
    if (resumeAt != null && now != null && now < resumeAt) {
        return stringResource(Res.string.melody_resume_in, ceil((resumeAt - now) / beatSeconds).toInt().coerceAtLeast(1))
    }
    if (beat < countInBeats) return stringResource(Res.string.timed_strum_count_in, beat.coerceAtLeast(0) + 1)
    if (state.trackTooLoud) return stringResource(Res.string.play_along_track_too_loud)
    val last = state.notes.indexOfLast { it != BeatResult.PENDING }
    return stringResource(
        when (state.notes.getOrNull(last)) {
            BeatResult.RIGHT -> Res.string.timed_strum_right
            BeatResult.EARLY -> Res.string.melody_early
            BeatResult.LATE -> Res.string.melody_late
            BeatResult.WRONG_CHORD -> Res.string.melody_wrong_note
            BeatResult.MISSED -> Res.string.melody_missed
            BeatResult.PENDING, null -> Res.string.melody_waiting
        },
    )
}

/** "Próxima: Mi, 4ª corda, casa 2" for the next note that has not reached the line; null at the end. */
@Composable
private fun nextNote(track: MelodyTrack, names: List<String>, noteSeconds: List<Double>, now: Double?): String? {
    val i = noteSeconds.indexOfFirst { it > (now ?: 0.0) - 0.1 }.takeIf { it >= 0 } ?: return null
    val target = track.notes[i].target
    val name = spokenNoteName(names[i])
    return if (target.fret == 0) stringResource(Res.string.melody_next_open, name, target.string.number)
    else stringResource(Res.string.melody_next_fret, name, target.string.number, target.fret)
}

@Composable
private fun yellow() = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary, contentColor = MaterialTheme.colorScheme.onSecondary)

/** "Velocidade": devagar, normal or rápido, as three toggle chips (each at least 48 dp tall). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SpeedChooser(speed: MelodySpeed, onSpeed: (MelodySpeed) -> Unit, suggested: MelodySpeed? = null) {
    val colors = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(stringResource(Res.string.melody_speed), style = MaterialTheme.typography.titleSmall)
        // Three equal segments on one line, even on a 320 dp phone, so "Começar" stays near the top (2026-12-18).
        BoxWithConstraints(Modifier.widthIn(max = 420.dp).fillMaxWidth()) {
        // Beside the Tom on a folded phone (280 dp screen, about 190 dp here, 2026-12-22) "Devagar" was cut: smaller text and gaps.
        // With big system text (WCAG 1.4.4, 2026-12-22) the labels grow too: at 160% on a 412 dp phone, "Devagar" was cut.
        val room = maxWidth / LocalDensity.current.fontScale.coerceAtLeast(1f)
        val tiny = room < 220.dp
        val labelStyle = when {
            tiny -> MaterialTheme.typography.labelSmall
            room < 300.dp -> MaterialTheme.typography.labelMedium
            else -> MaterialTheme.typography.labelLarge
        }
        Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(if (tiny) 4.dp else 6.dp)) {
            MelodySpeed.entries.forEach { option ->
                val chosen = option == speed
                val focus = remember { MutableInteractionSource() }
                val label = stringResource(
                    when (option) {
                        MelodySpeed.SLOW -> Res.string.melody_speed_slow
                        MelodySpeed.NORMAL -> Res.string.melody_speed_normal
                        MelodySpeed.FAST -> Res.string.melody_speed_fast
                    },
                )
                Text(
                    label,
                    style = labelStyle,
                    color = if (chosen) colors.onSecondary else colors.onTertiary,
                    maxLines = 1,
                    softWrap = false,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .background(if (chosen) colors.secondary else colors.tertiaryContainer, RoundedCornerShape(50))
                        // Visible keyboard focus (WCAG 2.4.7): dark on the yellow chosen chip, yellow on the others.
                        .focusRing(focus, RoundedCornerShape(50), if (chosen) colors.onSecondary else colors.secondary)
                        .selectable(selected = chosen, interactionSource = focus, indication = LocalIndication.current, role = Role.RadioButton, onClick = { onSpeed(option) })
                        .wrapContentHeight(Alignment.CenterVertically)
                        .padding(horizontal = if (tiny) 2.dp else 4.dp),
                )
            }
        }
        }
        // Why the screen opened on this speed (2026-12-18): the Tutoring's suggestion, said in words.
        suggested?.let { SpeedHint(it) }
    }
}

/** "Dica do Tom: …": why the screen opened on this speed. */
@Composable
private fun SpeedHint(suggested: MelodySpeed) {
    Text(
        stringResource(
            when (suggested) {
                MelodySpeed.SLOW -> Res.string.melody_speed_hint_slow
                MelodySpeed.NORMAL -> Res.string.melody_speed_hint_normal
                MelodySpeed.FAST -> Res.string.melody_speed_hint_fast
            },
        ),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.inverseOnSurface,
    )
}

private val NARROW_SCREEN = 420.dp

/** From this width the end of a melody pass splits in two columns. */
/** The top bar, the padding and the spacing above the end of a pass, left out when it is centred. */
private val END_TOP_SPACE = 120.dp
private val TWO_COLUMN_SUMMARY = 760.dp
// Down to a foldable or small tablet lying down (960 × 600, 2026-12-22): the explanation shrinks to fit.
private val SIDE_ACTIONS_WIDTH = 880.dp
private val SIDE_ACTIONS_COLUMN = 300.dp

/** The widest the explanation before a pass gets, for lines of about 80 characters. */
private val READABLE_WIDTH = 640.dp

/** From this width on (a computer or a tablet lying down), the lane is taller during the pass (2026-12-18). */
private val WIDE_LANE_WIDTH = 760.dp

/** Before the pass, with the start buttons beside the explanation: the room left under the lane. */
private val READY_SIDE_ROOM = 420.dp

/** Room under the lane before the pass on a tablet standing up: the explanation, the speeds, the legend and the buttons. */
private val READY_TALL_ROOM = 560.dp

/** Room under the lane before the pass on a phone lying down: the title row, the speeds and the start buttons
 * (2026-12-22: 250 dp, because on a 568 × 320 phone "Começar" was below the fold). */
private val SHORT_READY_ROOM = 250.dp
