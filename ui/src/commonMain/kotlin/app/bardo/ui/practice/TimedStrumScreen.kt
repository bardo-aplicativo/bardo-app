package app.bardo.ui.practice

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import app.bardo.learner.StrumAttempt
import app.bardo.tutoring.lesson.PlayAlong
import app.bardo.tutoring.rhythm.BeatResult
import app.bardo.tutoring.rhythm.StrumStars
import app.bardo.tutoring.rhythm.TimedStrumState
import app.bardo.ui.platform.micDeniedMessage
import app.bardo.ui.platform.rememberMicrophoneAccess
import app.bardo.ui.resources.*
import app.bardo.ui.sound.LessonSound
import app.bardo.ui.sound.SoundLibrary
import app.bardo.ui.theme.FretboardColors
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import org.jetbrains.compose.resources.stringResource
import kotlin.math.floor

/**
 * Stage 6 of the guided lesson, "Tocar junto", in time (decided in 2026-12-09, CLAUDE.md, section 3):
 * the guitar neck scrolls sideways and the Mi menor comes along it, beat by beat, to the yellow line,
 * as in rhythm games, lying down. The student strums when the chord reaches the line; the chord
 * turns teal (right and in time), yellow (early or late) or red (wrong chord or not played).
 *
 * Three rounds (revised in 2026-12-10, [PlayAlong.Round]): the app plays the Mi menor and the student
 * listens; they play together; the student plays alone. Only in the last does the microphone open
 * (on "Começar"; it closes when the screen leaves or goes to the background, which ends the pass
 * without an attempt). That whole pass is one attempt for the BKT. Decides nothing: everything comes
 * from [TimedStrumViewModel].
 *
 * Revised in 2026-12-14, a pedido da equipe, in the style of the play-along of guitar apps: a speed
 * (75%, 100% or 125%) chosen before starting, a backing track ([PlayAlong.track]), bar lines, a bar
 * that fills as the round goes, a word that pops at the line on each beat, the run of right beats
 * and stars at the end. Interface sounds ([LessonSound]) only play with the microphone closed.
 */
@Composable
fun TimedStrumRoute(
    onDone: () -> Unit,
    onExit: () -> Unit,
    vm: TimedStrumViewModel = viewModel(factory = TimedStrumViewModel.Factory),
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
    TimedStrumScreen(
        state = state,
        strumBeatSeconds = vm.strumBeatSeconds(state.round, state.speed),
        endSeconds = vm.endSeconds,
        songSeconds = vm::songSeconds,
        hasMic = mic.granted,
        micDenied = mic.denied,
        onAllowMic = { mic.ask() },
        onSpeed = vm::setSpeed,
        onStart = vm::start,
        onStop = vm::pause,
        onTryAgain = vm::reset,
        onListenAgain = vm::listenAgain,
        onSkip = vm::skipToOwnTurn,
        onDone = onDone,
        onExit = onExit,
    )
}

/**
 * Shows [state]. [songSeconds] says where the track is, read on every frame to move the chords
 * (null when it is not playing); [strumBeatSeconds] is when each chord reaches the line, and
 * [endSeconds] when the round ends.
 */
@Composable
fun TimedStrumScreen(
    state: TimedStrumState,
    strumBeatSeconds: List<Double>,
    endSeconds: Double,
    songSeconds: () -> Double?,
    hasMic: Boolean,
    micDenied: Boolean,
    onAllowMic: () -> Unit,
    onSpeed: (PlayAlong.Speed) -> Unit,
    onStart: () -> Unit,
    onStop: () -> Unit,
    onTryAgain: () -> Unit,
    onListenAgain: () -> Unit,
    onSkip: () -> Unit,
    onDone: () -> Unit,
    onExit: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val round = state.round
    val playing = state.phase == TimedStrumState.Phase.PLAYING
    // the interface sounds never play while the microphone listens (round 3, playing)
    val tap: (() -> Unit) -> () -> Unit = { action -> { if (!playing) SoundLibrary.play(LessonSound.TAP); action() } }
    var now by remember { mutableStateOf<Double?>(null) }
    LaunchedEffect(state.phase) {
        now = null
        if (state.phase == TimedStrumState.Phase.PLAYING) {
            while (true) withInfiniteAnimationFrameNanos { now = songSeconds() }
        }
    }

    Surface(Modifier.fillMaxSize(), color = colors.tertiary, contentColor = colors.onTertiary) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            LessonTitleRow(onExit)
            Text(
                stringResource(Res.string.timed_strum_round, round.number, PlayAlong.Round.entries.size, stringResource(roundName(round))),
                style = MaterialTheme.typography.labelLarge,
                color = colors.inverseOnSurface,
            )
            val progressLabel = stringResource(Res.string.timed_strum_round_progress)
            LinearProgressIndicator(
                progress = { if (endSeconds > 0) ((now ?: 0.0) / endSeconds).toFloat().coerceIn(0f, 1f) else 0f },
                modifier = Modifier.fillMaxWidth().height(6.dp).semantics { contentDescription = progressLabel },
                color = colors.secondary,
                trackColor = colors.tertiaryContainer,
            )
            Box {
                StrumLane(
                    chordSymbol = state.chordSymbol,
                    beats = state.beats,
                    strumBeatSeconds = strumBeatSeconds,
                    speed = state.speed,
                    now = now ?: 0.0,
                    volume = volumeFraction(state.levelDb),
                    showChords = state.phase != TimedStrumState.Phase.FINISHED,
                    description = stringResource(Res.string.timed_strum_lane_description, state.chordSymbol),
                    modifier = Modifier.fillMaxWidth().height(140.dp),
                )
                if (playing && round.evaluated) BeatPop(state.beats, state.streak)
            }
            BeatResultsRow(state.beats)
            val summary = state.summary
            when {
                state.phase == TimedStrumState.Phase.FINISHED && summary != null ->
                    TimedStrumSummary(summary, state.chordSymbol, tap(onTryAgain), tap(onListenAgain), tap(onDone))
                playing -> {
                    Text(headline(state, now), style = MaterialTheme.typography.titleLarge)
                    OutlinedButton(onClick = onStop) { Text(stringResource(Res.string.timed_strum_stop), color = colors.onTertiary) }
                }
                round.withSound -> {
                    SpeedChooser(state.speed) { tap { onSpeed(it) }() }
                    Text(
                        if (round == PlayAlong.Round.LISTEN) stringResource(Res.string.timed_strum_listen_body, state.speed.beatsPerMinute)
                        else stringResource(Res.string.timed_strum_with_sound_body),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Button(onClick = tap(onStart), colors = yellow()) { Text(stringResource(Res.string.timed_strum_start)) }
                        OutlinedButton(onClick = tap(onSkip)) { Text(stringResource(Res.string.timed_strum_skip), color = colors.onTertiary) }
                    }
                }
                else -> {
                    SpeedChooser(state.speed) { tap { onSpeed(it) }() }
                    Text(stringResource(Res.string.timed_strum_body, state.speed.beatsPerMinute), style = MaterialTheme.typography.bodyLarge)
                    Text(stringResource(Res.string.timed_strum_evaluated), style = MaterialTheme.typography.bodyMedium, color = colors.inverseOnSurface)
                    Text(stringResource(Res.string.timed_strum_track_hint), style = MaterialTheme.typography.bodyMedium, color = colors.inverseOnSurface)
                    val micError = state.micError // a local copy: the state comes from the shared module
                    when {
                        micError != null -> MicrophoneErrorMessage(micError, onAllowMic, onStart)
                        !hasMic -> {
                            Text(stringResource(if (micDenied) micDeniedMessage else Res.string.timed_strum_mic_needed), style = MaterialTheme.typography.bodyLarge)
                            Button(onClick = tap(onAllowMic), colors = yellow()) { Text(stringResource(Res.string.practice_mic_allow)) }
                        }
                        else -> Button(onClick = onStart, colors = yellow()) { Text(stringResource(Res.string.timed_strum_start)) }
                    }
                    OutlinedButton(onClick = tap(onListenAgain)) { Text(stringResource(Res.string.timed_strum_listen_again), color = colors.onTertiary) }
                }
            }
        }
    }
}

private fun roundName(round: PlayAlong.Round) = when (round) {
    PlayAlong.Round.LISTEN -> Res.string.timed_strum_round_listen
    PlayAlong.Round.WITH_SOUND -> Res.string.timed_strum_round_with_sound
    PlayAlong.Round.ON_YOUR_OWN -> Res.string.timed_strum_round_on_your_own
}

/** What to say while playing: the count to get ready, then what the round asks, or how the last beat came out. */
@Composable
private fun headline(state: TimedStrumState, now: Double?): String {
    val beat = now?.let { floor(it / state.speed.beatSeconds).toInt() } ?: 0
    if (beat < PlayAlong.COUNT_IN_BEATS) return stringResource(Res.string.timed_strum_count_in, beat.coerceAtLeast(0) + 1)
    when (state.round) {
        PlayAlong.Round.LISTEN -> return stringResource(Res.string.timed_strum_listening)
        PlayAlong.Round.WITH_SOUND -> return stringResource(Res.string.timed_strum_play_with_bardo)
        PlayAlong.Round.ON_YOUR_OWN -> Unit
    }
    val last = state.beats.indexOfLast { it != BeatResult.PENDING }
    return stringResource(
        when (state.beats.getOrNull(last)) {
            BeatResult.RIGHT -> Res.string.timed_strum_right
            BeatResult.EARLY -> Res.string.timed_strum_early
            BeatResult.LATE -> Res.string.timed_strum_late
            BeatResult.WRONG_CHORD -> Res.string.timed_strum_wrong_chord
            BeatResult.MISSED -> Res.string.timed_strum_missed
            BeatResult.PENDING, BeatResult.PLAYED_BY_BARDO, null -> Res.string.timed_strum_waiting
        },
    )
}

/** The end of the pass: the title, the band of the chord, how many beats were right and the buttons. */
@Composable
private fun TimedStrumSummary(
    summary: TimedStrumState.Summary,
    chordSymbol: String,
    onTryAgain: () -> Unit,
    onListenAgain: () -> Unit,
    onDone: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    LaunchedEffect(summary.onTimeAndRight, summary.beats) {
        // the microphone is already closed: one chime per star, then the end of the lesson
        repeat(summary.stars) {
            delay(STAR_SOUND_GAP_MILLIS)
            SoundLibrary.play(LessonSound.STAR)
        }
        delay(STAR_SOUND_GAP_MILLIS)
        SoundLibrary.play(if (summary.correct) LessonSound.COMPLETE else LessonSound.WRONG)
    }
    Text(
        stringResource(if (summary.correct) Res.string.lesson_complete_title else Res.string.lesson_complete_title_retry),
        style = MaterialTheme.typography.headlineMedium,
    )
    StarsRow(summary.stars)
    Text(stringResource(Res.string.timed_strum_summary, summary.onTimeAndRight, summary.beats), style = MaterialTheme.typography.titleMedium)
    if (summary.bestStreak > 1) {
        Text(stringResource(Res.string.timed_strum_best_streak, summary.bestStreak), style = MaterialTheme.typography.bodyMedium, color = colors.inverseOnSurface)
    }
    Text(
        if (summary.correct) stringResource(Res.string.timed_strum_summary_correct)
        else stringResource(Res.string.timed_strum_summary_wrong, StrumAttempt.MIN_PERCENT),
        style = MaterialTheme.typography.bodyLarge,
    )
    summary.level?.let { MasteryGauge(it, chordSymbol) }
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Button(
            onClick = onTryAgain,
            colors = ButtonDefaults.buttonColors(containerColor = colors.tertiaryContainer, contentColor = colors.inverseOnSurface),
        ) { Text(stringResource(Res.string.practice_try_again)) }
        Button(onClick = onDone, colors = yellow()) { Text(stringResource(Res.string.guided_continue)) }
    }
    OutlinedButton(onClick = onListenAgain) { Text(stringResource(Res.string.timed_strum_listen_again), color = colors.onTertiary) }
}

/**
 * The neck lying down, the 6th string on top as in [Fretboard], with the yellow line on the left. Each
 * beat that asks for a strum is a card with the chord, [BEATS_ON_SCREEN] beats from the right edge to
 * the line (so the cards are always the same distance apart, whatever the speed); a thin line before
 * each bar; the beats of the bar to get ready are numbered circles.
 */
@Composable
private fun StrumLane(
    chordSymbol: String,
    beats: List<BeatResult>,
    strumBeatSeconds: List<Double>,
    speed: PlayAlong.Speed,
    now: Double,
    volume: Float,
    showChords: Boolean,
    description: String,
    modifier: Modifier = Modifier,
) {
    val measurer = rememberTextMeasurer()
    val countIn = PlayAlong.countInSeconds(speed)
    val chordStyle = TextStyle(color = FretboardColors.onFinger, fontSize = 18.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
    val countStyle = TextStyle(color = FretboardColors.onFinger, fontSize = 14.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
    Canvas(modifier.semantics { contentDescription = description }) {
        drawRoundRect(FretboardColors.wood, cornerRadius = CornerRadius(12.dp.toPx()))
        val top = size.height * 0.12f
        val gap = size.height * 0.76f / 5
        for (s in 0 until 6) {
            val y = top + s * gap
            drawLine(FretboardColors.wire, Offset(0f, y), Offset(size.width, y), strokeWidth = (1.2f + s * 0.35f).dp.toPx())
        }
        val lineX = size.width * HIT_LINE
        val perSecond = (size.width - lineX) / (BEATS_ON_SCREEN * speed.beatSeconds)
        fun x(t: Double) = lineX + ((t - now) * perSecond).toFloat()
        if (showChords) {
            strumBeatSeconds.forEachIndexed { i, t ->
                if (i % PlayAlong.BEATS_PER_BAR != 0) return@forEachIndexed
                val bx = x(t - speed.beatSeconds / 2)
                if (bx in 0f..size.width) drawLine(FretboardColors.fingerBorder, Offset(bx, 0f), Offset(bx, size.height), strokeWidth = 2.dp.toPx())
            }
        }
        drawLine(FretboardColors.current, Offset(lineX, 0f), Offset(lineX, size.height), strokeWidth = (4f + 6f * volume).dp.toPx())
        if (!showChords) return@Canvas

        countIn.forEachIndexed { i, t ->
            val cx = x(t)
            if (cx < -40f || cx > size.width + 40f) return@forEachIndexed
            val r = 14.dp.toPx()
            drawCircle(FretboardColors.fingerBorder, r, Offset(cx, size.height / 2))
            val label = measurer.measure((i + 1).toString(), countStyle)
            drawText(label, topLeft = Offset(cx - label.size.width / 2f, size.height / 2 - label.size.height / 2f))
        }
        val card = Size(46.dp.toPx(), size.height * 0.62f)
        val label = measurer.measure(chordSymbol, chordStyle)
        strumBeatSeconds.forEachIndexed { i, t ->
            val cx = x(t)
            if (cx < -card.width || cx > size.width + card.width) return@forEachIndexed
            val color = beatColor(beats.getOrNull(i) ?: BeatResult.PENDING)
            val topLeft = Offset(cx - card.width / 2, (size.height - card.height) / 2)
            drawRoundRect(color, topLeft, card, CornerRadius(10.dp.toPx()))
            drawText(label, topLeft = Offset(cx - label.size.width / 2f, size.height / 2 - label.size.height / 2f))
        }
    }
}

/** The speed of the track, chosen before starting: 75%, 100% or 125% of the lesson's tempo. */
@Composable
private fun SpeedChooser(selected: PlayAlong.Speed, onSpeed: (PlayAlong.Speed) -> Unit) {
    val colors = MaterialTheme.colorScheme
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(stringResource(Res.string.timed_strum_speed), style = MaterialTheme.typography.labelLarge)
        PlayAlong.Speed.entries.forEach { speed ->
            val label = stringResource(Res.string.timed_strum_speed_option, speed.percent)
            val description = stringResource(Res.string.timed_strum_speed_description, speed.percent, speed.beatsPerMinute)
            val modifier = Modifier.semantics { contentDescription = description }
            if (speed == selected) {
                Button(onClick = { onSpeed(speed) }, colors = yellow(), modifier = modifier) { Text(label) }
            } else {
                OutlinedButton(onClick = { onSpeed(speed) }, modifier = modifier) { Text(label, color = colors.onTertiary) }
            }
        }
    }
}

/**
 * The word that pops at the line when a beat is decided ("Certo!", "Cedo"…), growing and fading, and
 * the run of right beats under it.
 */
@Composable
private fun BeatPop(beats: List<BeatResult>, streak: Int) {
    val last = beats.indexOfLast { it != BeatResult.PENDING && it != BeatResult.PLAYED_BY_BARDO }
    val result = beats.getOrNull(last) ?: return
    val pop = remember { Animatable(1f) }
    LaunchedEffect(last) {
        pop.snapTo(0f)
        pop.animateTo(1f, tween(POP_MILLIS))
    }
    val text = stringResource(
        when (result) {
            BeatResult.RIGHT -> Res.string.timed_strum_pop_right
            BeatResult.EARLY -> Res.string.timed_strum_pop_early
            BeatResult.LATE -> Res.string.timed_strum_pop_late
            BeatResult.WRONG_CHORD -> Res.string.timed_strum_pop_wrong_chord
            else -> Res.string.timed_strum_pop_missed
        },
    )
    val p = pop.value
    Column(
        Modifier.fillMaxWidth().padding(top = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text,
            modifier = Modifier.scale(1.5f - 0.5f * p).alpha(if (p < 0.7f) 1f else (1f - p) / 0.3f),
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = beatColor(result),
        )
        if (streak >= STREAK_TO_SHOW) {
            Text(stringResource(Res.string.timed_strum_streak, streak), style = MaterialTheme.typography.labelLarge, color = FretboardColors.current)
        }
    }
}

/** The stars of the pass ([TimedStrumState.Summary.stars]), drawn; read aloud as "2 de 3 estrelas". */
@Composable
private fun StarsRow(stars: Int) {
    val description = stringResource(Res.string.timed_strum_stars, stars, StrumStars.MAX)
    Row(Modifier.semantics { contentDescription = description }, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        repeat(StrumStars.MAX) { i ->
            Canvas(Modifier.size(40.dp)) {
                val path = Path()
                val c = Offset(size.width / 2, size.height / 2)
                for (k in 0 until 10) {
                    val r = if (k % 2 == 0) size.minDimension / 2 else size.minDimension / 4.6f
                    val a = -PI / 2 + k * PI / 5
                    val px = c.x + (r * cos(a)).toFloat()
                    val py = c.y + (r * sin(a)).toFloat()
                    if (k == 0) path.moveTo(px, py) else path.lineTo(px, py)
                }
                path.close()
                drawPath(path, if (i < stars) FretboardColors.current else FretboardColors.fingerBorder)
            }
        }
    }
}

/** One dot per beat that asks for a strum, in its color; read aloud as "13 de 16 certas e no tempo". */
@Composable
private fun BeatResultsRow(beats: List<BeatResult>) {
    val description = stringResource(Res.string.timed_strum_progress, beats.count { it == BeatResult.RIGHT }, beats.size)
    Row(Modifier.semantics { contentDescription = description }, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        beats.forEach { Box(Modifier.size(12.dp).background(beatColor(it), CircleShape)) }
    }
}

private fun beatColor(result: BeatResult): Color = when (result) {
    BeatResult.PENDING -> FretboardColors.toPlay
    BeatResult.RIGHT -> FretboardColors.correct
    BeatResult.EARLY, BeatResult.LATE -> FretboardColors.almost
    BeatResult.WRONG_CHORD, BeatResult.MISSED -> FretboardColors.wrong
    BeatResult.PLAYED_BY_BARDO -> FretboardColors.finger
}

@Composable
private fun yellow() = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary, contentColor = MaterialTheme.colorScheme.onSecondary)

/** Volume: from silence (−60 dB) to loud (0 dB), for the thickness of the line. Presentation only. */
private fun volumeFraction(levelDb: Double?): Float = (((levelDb ?: -60.0) + 60.0) / 60.0).coerceIn(0.0, 1.0).toFloat()

/** Where the line is, as a part of the width from the left. */
private const val HIT_LINE = 0.18f

/**
 * How many beats fit between the right edge and the line (revised in 2026-12-14: counted in beats, so
 * the slower speed also moves slower on the screen).
 */
private const val BEATS_ON_SCREEN = 4.0

/** How long the word at the line takes to pop and fade. */
private const val POP_MILLIS = 700

/** From how many right beats in a row the run shows. */
private const val STREAK_TO_SHOW = 3

/** Between one star's chime and the next. */
private const val STAR_SOUND_GAP_MILLIS = 380L
