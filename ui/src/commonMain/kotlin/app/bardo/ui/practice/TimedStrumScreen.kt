package app.bardo.ui.practice

import app.bardo.ui.components.isWideWindow
import app.bardo.ui.components.retryKey
import app.bardo.ui.components.rememberButtonFocus
import app.bardo.ui.components.spaceBarAction
import app.bardo.ui.platform.hasKeyboard
import app.bardo.ui.components.BackArrowButton

import app.bardo.ui.components.MasteryBandLabel

import androidx.compose.foundation.Canvas
import app.bardo.tutoring.lesson.ChordLessonCatalog
import app.bardo.ui.chords.ChordBox
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import app.bardo.ui.components.VerticallyCentred
import app.bardo.ui.components.windowHeight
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
import androidx.compose.runtime.setValue
import androidx.compose.animation.core.withInfiniteAnimationFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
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
import app.bardo.domain.Chord
import app.bardo.domain.ChordCatalog
import app.bardo.learner.StrumAttempt
import app.bardo.tutoring.gamification.Reward
import app.bardo.tutoring.lesson.PlayAlong
import app.bardo.tutoring.rhythm.BeatResult
import app.bardo.tutoring.rhythm.TimedStrumState
import app.bardo.ui.platform.micDeniedMessage
import app.bardo.ui.platform.rememberMicrophoneAccess
import app.bardo.ui.resources.*
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import app.bardo.ui.playalong.ListenChordChip
import app.bardo.ui.audio.ListenButton
import app.bardo.ui.audio.PassSoundtrack
import app.bardo.ui.audio.ReferenceTrack
import app.bardo.tutoring.rhythm.ChordTrack
import app.bardo.ui.theme.FretboardColors
import org.jetbrains.compose.resources.stringResource
import kotlin.math.floor

/**
 * Stage 6 of the guided lesson, "Tocar junto", in time (decided in 2026-12-09, CLAUDE.md, section 3):
 * the guitar neck scrolls sideways and the Mi menor comes along it, beat by beat, to the yellow line,
 * as in rhythm games, lying down. The student strums when the chord reaches the line; the chord
 * turns teal (right and in time), yellow (early or late) or red (wrong chord or not played).
 *
 * The microphone opens on "Começar" and closes when the screen leaves or goes to the background,
 * which ends the pass without an attempt. A whole pass is one attempt for the BKT. Decides nothing:
 * everything comes from [TimedStrumViewModel].
 */
@Composable
fun TimedStrumRoute(
    onDone: () -> Unit,
    onExit: () -> Unit,
    trackTitle: String? = null,
    vm: TimedStrumViewModel = viewModel(factory = TimedStrumViewModel.Factory),
    next: NextSong? = null,
    track: ChordTrack? = null,
    hint: String? = null,
) {
    val mic = rememberMicrophoneAccess(askAtOnce = false)
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_PAUSE) vm.pause() }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            vm.pause()
        }
    }
    val state by vm.state.collectAsState()
    val reward by vm.reward.collectAsState()
    TimedStrumScreen(
        state = state,
        reward = reward,
        strumBeatSeconds = vm.strumBeatSeconds,
        countInSeconds = vm.countInSeconds,
        beatsPerMinute = vm.beatsPerMinute,
        beatsPerBar = vm.beatsPerBar,
        trackTitle = trackTitle,
        hint = hint,
        songSeconds = vm::songSeconds,
        hasMic = mic.granted,
        micDenied = mic.denied,
        onAllowMic = { mic.ask() },
        onStart = vm::start,
        onStop = vm::pause,
        onTryAgain = vm::reset,
        onDone = onDone,
        onExit = onExit,
        next = next,
        reference = track?.let { t -> { ReferenceTrack.of(t) } },
    )
}

/**
 * Shows [state]. [songSeconds] says where the track is, read on every frame to move the chords
 * (null when it is not playing); [strumBeatSeconds] is when each chord reaches the line.
 */
@Composable
fun TimedStrumScreen(
    state: TimedStrumState,
    reward: Reward? = null,
    strumBeatSeconds: List<Double>,
    countInSeconds: List<Double> = defaultCountIn,
    beatsPerMinute: Int = PlayAlong.BEATS_PER_MINUTE,
    beatsPerBar: Int = PlayAlong.BEATS_PER_BAR,
    trackTitle: String? = null,
    hint: String? = null,
    songSeconds: () -> Double?,
    hasMic: Boolean,
    micDenied: Boolean,
    onAllowMic: () -> Unit,
    onStart: () -> Unit,
    onStop: () -> Unit,
    onTryAgain: () -> Unit,
    onDone: () -> Unit,
    onExit: () -> Unit,
    next: NextSong? = null,
    reference: (() -> FloatArray)? = null,
) {
    val colors = MaterialTheme.colorScheme
    var now by remember { mutableStateOf<Double?>(null) }
    PassSoundtrack(state.phase == TimedStrumState.Phase.PLAYING, reference, songSeconds)
    LaunchedEffect(state.phase) {
        now = null
        if (state.phase == TimedStrumState.Phase.PLAYING) {
            while (true) withInfiniteAnimationFrameNanos { now = songSeconds() }
        }
    }

    val beatSeconds = 60.0 / beatsPerMinute
    val changesChords = state.beatChords.distinct().size > 1
    val spaceAction: (() -> Unit)? = when (state.phase) {
        TimedStrumState.Phase.PLAYING -> onStop
        TimedStrumState.Phase.READY -> if (hasMic && state.micError == null) onStart else null
        else -> null
    }
    Surface(
        Modifier.fillMaxSize().retryKey(onTryAgain.takeIf { state.phase == TimedStrumState.Phase.FINISHED }).spaceBarAction(state.phase to hasMic, spaceAction),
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
                narrow && state.phase == TimedStrumState.Phase.READY -> 150.dp
                // A computer or tablet lying down (2026-12-22): the start buttons sit beside the explanation, so the lane
                // takes the room left above them, instead of 150 dp over an empty strip (1024 × 600, 1280 × 720).
                sideActions && state.phase == TimedStrumState.Phase.READY ->
                    maxOf(maxHeight * 0.3f, maxHeight - READY_SIDE_ROOM).coerceIn(150.dp, 400.dp)
                // A tablet or open foldable standing up (2026-12-22): the lane grows into the empty strip under the
                // start buttons, so the strings are easier to read (768 × 1024, 600 × 960).
                !narrow && maxHeight >= 700.dp && state.phase == TimedStrumState.Phase.READY ->
                    maxOf(maxHeight * 0.3f, maxHeight - READY_TALL_ROOM).coerceIn(150.dp, 400.dp)
                state.phase == TimedStrumState.Phase.READY -> (maxHeight * 0.3f).coerceIn(150.dp, 280.dp)
                // A small phone standing up (2026-12-22): a lower lane during the pass, so the Tom's feedback and
                // "Pausar" (or "Parar sem contar") show without scrolling on a 320 × 568 screen.
                narrow && maxHeight < 400.dp -> 110.dp
                // A folded phone (under 300 dp wide, 2026-12-22): the Tom's sentence wraps into more lines, so the lane
                // leaves 60 dp more below it and "Parar sem contar" (or "Pausar") still shows on a 280 × 653 screen.
                narrow && maxHeight < 700.dp && maxWidth < 300.dp -> (maxHeight - 420.dp * textScale).coerceIn(150.dp, 280.dp)
                narrow && maxHeight < 700.dp -> (maxHeight - 360.dp * textScale).coerceIn(150.dp, 280.dp)
                // A tall phone or foldable standing up (2026-12-22): the lane grows into the empty half of the screen,
                // so the strings are further apart and easier to read from the guitar (412 × 915, 600 × 960). It leaves the same
                // 360 dp as on a small phone, which fits the Tom's feedback and the buttons (no empty fifth under them).
                // With big system text (WCAG 1.4.4, 2026-12-22) the room under the lane grows with the text, so the
                // Tom's feedback and "Parar sem contar" still show at 160% (the lane down to 150 dp).
                !short && maxWidth < WIDE_LANE_WIDTH -> (maxHeight - 360.dp * textScale).coerceIn(minOf(280.dp, maxOf(150.dp, 280.dp / textScale)), 520.dp)
                // A large phone lying down (2026-12-22): the lane leaves room for the Tom's feedback below it, even when the window is wide.
                // Under the stage bar of the guided lesson on a small phone lying down (568 × 320, 2026-12-22), down to 80 dp,
                // so "Parar sem contar" (or "Pausar") still shows.
                short -> (maxHeight - SHORT_PASS_ROOM).coerceIn(80.dp, 220.dp)
                // On a computer or tablet the lane grows during the pass, so the chords are easier to read from the guitar (2026-12-18).
                // On a tall computer screen (1600 × 900, Full HD) the lane takes all but 300 dp, so no quarter of the screen stays empty (2026-12-22).
                maxWidth >= WIDE_LANE_WIDTH -> maxOf(maxHeight * 0.6f, maxHeight - 300.dp).coerceIn(280.dp, 700.dp)
                else -> (maxHeight * 0.45f).coerceIn(150.dp, 280.dp)
            }
            Column(
                Modifier.widthIn(max = MAX_CONTENT_WIDTH).fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (trackTitle == null) LessonTitleRow(onExit) else PlayAlongTopBar(trackTitle, state.beats, onExit)
                // At the end of the pass the empty lane hides, so the buttons and the rows of each chord show without
                // scrolling: first lying down and on wide windows (2026-12-18), then on every screen (2026-12-22).
                if (state.phase != TimedStrumState.Phase.FINISHED) RhythmLane(
                    items = strumBeatSeconds.mapIndexed { i, t ->
                        LaneItem(t, 0.0, null, state.beatChords.getOrNull(i) ?: state.chordSymbol, result = state.beats.getOrNull(i) ?: BeatResult.PENDING)
                    },
                    countIn = countInSeconds,
                    beatSeconds = beatSeconds,
                    beatsPerBar = beatsPerBar,
                    now = now ?: 0.0,
                    volume = volumeFraction(state.levelDb),
                    showItems = state.phase != TimedStrumState.Phase.FINISHED,
                    description = if (changesChords) stringResource(Res.string.timed_track_lane_description, state.beatChords.distinct().joinToString(", "))
                    else stringResource(Res.string.timed_strum_lane_description, state.chordSymbol),
                    modifier = Modifier.fillMaxWidth().height(laneHeight),
                    bigCount = if (state.phase == TimedStrumState.Phase.PLAYING) countInNumber(now, countInSeconds.size, beatSeconds) else null,
                )
                val summary = state.summary
                when {
                    // On a tall computer screen the end of the pass sits in the middle of the window, not at the top (2026-12-22).
                    state.phase == TimedStrumState.Phase.FINISHED && summary != null -> VerticallyCentred(endMinHeight) {
                        TimedStrumSummary(summary, state.beats, reward, state.chordSymbol, onTryAgain, onDone, next)
                    }
                    state.phase == TimedStrumState.Phase.PLAYING -> {
                        PlayAlongProgress(
                            ((now ?: 0.0) / (strumBeatSeconds.last() + beatSeconds)).toFloat(),
                            stringResource(Res.string.timed_strum_progress, state.beats.count { it == BeatResult.RIGHT }, state.beats.size),
                        )
                        PlayAlongFeedback(
                            state.beats,
                            headline(state, now, countInSeconds.size, 60_000L / beatsPerMinute),
                            if (changesChords) nextChord(state.beatChords, strumBeatSeconds, now)?.let { stringResource(Res.string.timed_track_next, it) } else null,
                            nextChart = if (changesChords) nextChordChart(state.beatChords, strumBeatSeconds, now) else null,
                        ) {
                            OutlinedButton(onClick = onStop) { Text(stringResource(Res.string.timed_strum_stop), color = colors.onTertiary) }
                        }
                    }
                    else -> {
                        val listen: @Composable () -> Unit = { reference?.let { ListenButton(it) } }
                        val micError = state.micError // a local copy: the state comes from the shared module
                        val main: @Composable () -> Unit = {
                            when {
                                micError != null -> {}
                                !hasMic -> Button(onClick = onAllowMic, colors = yellow()) { Text(stringResource(Res.string.practice_mic_allow)) }
                                else -> Button(onClick = onStart, colors = yellow(), contentPadding = PaddingValues(horizontal = 36.dp, vertical = 14.dp)) {
                                    Text(stringResource(Res.string.timed_strum_start), style = MaterialTheme.typography.titleMedium)
                                }
                            }
                        }
                        val micText: @Composable () -> Unit = {
                            if (micError == null && !hasMic) {
                                Text(stringResource(if (micDenied) micDeniedMessage else Res.string.timed_strum_mic_needed), style = MaterialTheme.typography.bodyLarge)
                            }
                        }
                        // A computer screen (2026-12-19): "Começar" and "Ouvir a música" in a column on the right,
                        // in the empty space beside the explanation, so they show without scrolling.
                        val side = sideActions && !short && micError == null
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            TomHead(TomMood.CALM, Modifier.size(tomSize))
                            // A wide window (2026-12-18, WCAG 1.4.8): lines of about 80 characters at most, easier to read.
                            Column(Modifier.weight(1f, fill = false).widthIn(max = READABLE_WIDTH), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                val intro: @Composable () -> Unit = {
                                    Text(
                                        if (changesChords) stringResource(Res.string.timed_track_body, beatsPerMinute)
                                        else stringResource(Res.string.timed_strum_body, chordName(LocalChordLesson.current.chord), beatsPerMinute),
                                        style = MaterialTheme.typography.bodyLarge,
                                    )
                                }
                                if (!introLate) intro()
                                // What this variation asks for (2026-12-18), before the legend.
                                hint?.let { Text(it, style = MaterialTheme.typography.titleMedium) }
                                // On a phone standing up the buttons come before the legend and the notes, so
                                // "Começar" shows without scrolling (2026-12-18, responsiveness).
                                val details: @Composable () -> Unit = {
                                    PlayAlongLegend()
                                    if (hasKeyboard()) {
                                        Text(stringResource(Res.string.play_along_space_hint), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.inverseOnSurface)
                                    }
                                    Text(stringResource(Res.string.timed_strum_evaluated), style = MaterialTheme.typography.bodyMedium, color = colors.inverseOnSurface)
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

/** What to say while playing: the count to get ready, then how the last beat came out. */
@Composable
private fun headline(state: TimedStrumState, now: Double?, countInBeats: Int, beatMillis: Long): String {
    val beat = now?.let { floor(it * 1000 / beatMillis).toInt() } ?: 0
    if (beat < countInBeats) return stringResource(Res.string.timed_strum_count_in, beat.coerceAtLeast(0) + 1)
    if (state.trackTooLoud) return stringResource(Res.string.play_along_track_too_loud)
    val last = state.beats.indexOfLast { it != BeatResult.PENDING }
    return stringResource(
        when (state.beats.getOrNull(last)) {
            BeatResult.RIGHT -> Res.string.timed_strum_right
            BeatResult.EARLY -> Res.string.timed_strum_early
            BeatResult.LATE -> Res.string.timed_strum_late
            BeatResult.WRONG_CHORD -> Res.string.timed_strum_wrong_chord
            BeatResult.MISSED -> Res.string.timed_strum_missed
            BeatResult.PENDING, null -> Res.string.timed_strum_waiting
        },
    )
}

/**
 * In a track that changes chords: the name of the next chord that is not the one in the hand now
 * (the last beat that passed), so the student sees the change coming ("Próximo acorde: Lá menor"). Null after the last change.
 */
@Composable
private fun nextChord(beatChords: List<String>, strumBeatSeconds: List<Double>, now: Double?): String? {
    val symbol = nextChordSymbol(beatChords, strumBeatSeconds, now) ?: return null
    val chord = ChordCatalog.all.firstOrNull { it.symbol == symbol } ?: return symbol
    return chordName(chord)
}

/** The chart of that next chord (2026-12-18), so the hand can see the shape it is going to make. */
private fun nextChordChart(beatChords: List<String>, strumBeatSeconds: List<Double>, now: Double?): Chord? =
    nextChordSymbol(beatChords, strumBeatSeconds, now)?.let { symbol -> ChordCatalog.all.firstOrNull { it.symbol == symbol } }

private fun nextChordSymbol(beatChords: List<String>, strumBeatSeconds: List<Double>, now: Double?): String? {
    val coming = strumBeatSeconds.indexOfFirst { it > (now ?: 0.0) - 0.1 }.takeIf { it >= 0 } ?: return null
    val current = beatChords.getOrNull(coming - 1) ?: beatChords[coming] // the chord in the hand now
    return beatChords.drop(coming).firstOrNull { it != current }
}

/** The end of the pass: the title, the band of the chord, how many beats were right and the buttons. */
@Composable
private fun TimedStrumSummary(summary: TimedStrumState.Summary, beats: List<BeatResult>, reward: Reward?, chordSymbol: String, onTryAgain: () -> Unit, onDone: () -> Unit, next: NextSong?) {
    TomBeside(if (summary.correct) TomMood.HAPPY else TomMood.CONFUSED, 96.dp) {
        TimedStrumSummaryBody(summary, beats, chordSymbol, onTryAgain, onDone, reward, next)
    }
}

@Composable
private fun TimedStrumSummaryBody(summary: TimedStrumState.Summary, beats: List<BeatResult>, chordSymbol: String, onTryAgain: () -> Unit, onDone: () -> Unit, reward: Reward?, next: NextSong?) {
    val result: @Composable () -> Unit = {
        Text(
            stringResource(if (summary.correct) Res.string.lesson_complete_title else Res.string.lesson_complete_title_retry),
            style = MaterialTheme.typography.headlineMedium,
        )
        Text(stringResource(Res.string.timed_strum_summary, summary.onTimeAndRight, summary.beats), style = MaterialTheme.typography.titleMedium)
        Text(
            if (summary.correct) stringResource(Res.string.timed_strum_summary_correct)
            else stringResource(Res.string.timed_strum_summary_wrong, StrumAttempt.MIN_PERCENT),
            style = MaterialTheme.typography.bodyLarge,
        )
    }
    // A tablet or small computer lying down (1024 × 600, 2026-12-22): the chord rows come before the prize card,
    // so the chord to practise, with "Ouvir" and "Abrir a aula", shows without scrolling.
    val chordsFirst = summary.perChord.isNotEmpty() && windowHeight() < LOW_TWO_COLUMN_HEIGHT
    val details: @Composable () -> Unit = {
        if (!chordsFirst) reward?.let { RewardCard(it) }
        if (summary.perChord.isEmpty()) {
            summary.level?.let { MasteryGauge(it, chordSymbol) }
        } else {
            // A track that changes chords: each chord is its own attempt (decided on 2026-12-15).
            // Since 2026-12-18: each chord as a row with its chart and a bar, and the one that came out worst marked to practise.
            val focus = summary.toPractise
            focus?.let { weak ->
                val name = ChordCatalog.all.firstOrNull { it.symbol == weak.chordSymbol }?.let { chordName(it) } ?: weak.chordSymbol
                Text(stringResource(Res.string.timed_track_practise, name), style = MaterialTheme.typography.titleSmall, textAlign = TextAlign.Center)
            }
            summary.perChord.forEach { chord -> PerChordRow(chord, highlighted = chord == focus) }
        }
        if (chordsFirst) reward?.let { RewardCard(it) }
    }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        if (maxWidth >= TWO_COLUMN_SUMMARY) {
            // A computer or a tablet lying down (2026-12-18): the result, the next step and the tiles on the left,
            // the prize and each chord on the right, so nothing stretches across the window and the buttons show without scrolling.
            Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    result()
                    PassEndButtons(onTryAgain, onDone, next)
                    PassStatTiles(beats, reward?.xp)
                    ResultBreakdown(beats)
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) { details() }
            }
        } else {
            // A tablet standing up (2026-12-22): the tiles, the bar, the prize and the chord rows share one width,
            // the prize card's, instead of each ending at a different place.
            Column(Modifier.widthIn(max = SINGLE_COLUMN_MAX), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                result()
                // The next step right under the result, the details below: first on a phone lying down (2026-12-18),
                // then in every single column (2026-12-22), so "Próxima música" shows without scrolling.
                PassEndButtons(onTryAgain, onDone, next)
                PassStatTiles(beats, reward?.xp)
                ResultBreakdown(beats)
                details()
            }
        }
    }
}

/** The top bar, the padding and the spacing above the end of a pass, left out when it is centred. */
private val END_TOP_SPACE = 120.dp
/** From this width the end of a pass splits in two columns. */
private val TWO_COLUMN_SUMMARY = 760.dp
/** Below this window height, the chord rows come before the prize card at the end of a pass. */
private val LOW_TWO_COLUMN_HEIGHT = 700.dp
/** The end of a pass in one column is never wider than the prize card. */
private val SINGLE_COLUMN_MAX = 560.dp
// Down to a foldable or small tablet lying down (960 × 600, 2026-12-22): the explanation shrinks to fit.
private val SIDE_ACTIONS_WIDTH = 880.dp
private val SIDE_ACTIONS_COLUMN = 300.dp

/** One chord of a track at the end of the pass: its chart, how many beats were right, a bar and its band. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PerChordRow(chord: TimedStrumState.ChordSummary, highlighted: Boolean) {
    val colors = MaterialTheme.colorScheme
    val known = ChordCatalog.all.firstOrNull { it.symbol == chord.chordSymbol }
    val tag = stringResource(Res.string.timed_track_practise_tag)
    val line = stringResource(Res.string.timed_track_chord_result, chord.chordSymbol, chord.onTimeAndRight, chord.beats)
    Row(
        Modifier.fillMaxWidth()
            .then(if (highlighted) Modifier.border(3.dp, colors.secondary, RoundedCornerShape(16.dp)) else Modifier)
            .background(colors.surface, RoundedCornerShape(16.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // A larger chart on a tablet or computer, where the row has room (2026-12-18).
        val wide = isWideWindow()
        known?.let { ChordBox(it, if (wide) Modifier.size(width = 56.dp, height = 64.dp) else Modifier.size(width = 40.dp, height = 46.dp)) }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(line, style = MaterialTheme.typography.bodyMedium, color = colors.onSurface)
            val fraction = if (chord.beats == 0) 0f else chord.onTimeAndRight.toFloat() / chord.beats
            Box(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)).background(colors.onSurface.copy(alpha = 0.15f))) {
                Box(Modifier.fillMaxWidth(fraction).height(8.dp).clip(RoundedCornerShape(4.dp)).background(colors.primary))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                chord.level?.let { MasteryBandLabel(it) }
                if (highlighted) Text(tag, style = MaterialTheme.typography.labelLarge, color = colors.onSecondary, modifier = Modifier.background(colors.secondary, RoundedCornerShape(8.dp)).padding(horizontal = 8.dp, vertical = 2.dp))
            }
            // The chord's own guided lesson, to practise it on its own (only where a lesson exists for it).
            // Since 2026-12-18 also "Ouvir", to hear how the chord that escaped should sound.
            val open = LocalOpenChordLesson.current
            if (highlighted && known != null) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp), itemVerticalAlignment = Alignment.CenterVertically) {
                    // On the white row a light ring would vanish: yellow on the chip, dark on the outlined button (WCAG 2.4.7).
                    ListenChordChip(known, label = stringResource(Res.string.chord_list_listen), ring = colors.secondary)
                    if (open != null && ChordLessonCatalog.byChordId(known.id) != null) {
                        val openFocus = rememberButtonFocus(colors.onSurface)
                        OutlinedButton(onClick = { open(known.id) }, modifier = openFocus.modifier, interactionSource = openFocus.source) {
                            Text(stringResource(Res.string.timed_track_practise_open, chordName(known)), style = MaterialTheme.typography.labelLarge, color = colors.onSurface)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun yellow() = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary, contentColor = MaterialTheme.colorScheme.onSecondary)

/** Volume: from silence (−60 dB) to loud (0 dB), for the thickness of the line. Presentation only. */
private fun volumeFraction(levelDb: Double?): Float = (((levelDb ?: -60.0) + 60.0) / 60.0).coerceIn(0.0, 1.0).toFloat()

/** The bar to get ready of [PlayAlong]. */
private val defaultCountIn: List<Double> = (0 until PlayAlong.COUNT_IN_BARS * PlayAlong.BEATS_PER_BAR).map { it * PlayAlong.BEAT_MILLIS / 1000.0 }

/** "1" to "4" during the bar to get ready, as the headline counts; null once the song plays. */
internal fun countInNumber(now: Double?, countInBeats: Int, beatSeconds: Double): String? {
    val t = now ?: return null
    val beat = kotlin.math.floor(t / beatSeconds).toInt()
    return if (beat in 0 until countInBeats) (beat + 1).toString() else null
}

private val NARROW_SCREEN = 420.dp

/** The widest the explanation before a pass gets, for lines of about 80 characters. */
private val READABLE_WIDTH = 640.dp

/** From this width on (a computer or a tablet lying down), the lane is taller during the pass (2026-12-18). */
private val WIDE_LANE_WIDTH = 760.dp

/** Room under the lane before the pass when the start buttons sit beside the explanation: the Tom, the explanation and the legend. */
private val READY_SIDE_ROOM = 300.dp

/** Room under the lane before the pass on a tablet standing up: the explanation, the legend and the buttons under it. */
private val READY_TALL_ROOM = 440.dp

/** Room under the lane before the pass on a phone lying down: the title row and the start buttons (2026-12-22). */
private val SHORT_READY_ROOM = 180.dp

/** Room under the lane during the pass on a phone lying down: the Tom's line, the next chord and "Parar sem contar"
 * (2026-12-22: 240 dp, because on a 568 × 320 phone "Próximo acorde" was cut at the bottom). */
private val SHORT_PASS_ROOM = 240.dp
