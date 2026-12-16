package app.bardo.ui.practice

import app.bardo.ui.components.BackArrowButton

import app.bardo.ui.components.MasteryBandLabel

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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import app.bardo.domain.ChordCatalog
import app.bardo.learner.StrumAttempt
import app.bardo.tutoring.lesson.PlayAlong
import app.bardo.tutoring.rhythm.BeatResult
import app.bardo.tutoring.rhythm.TimedStrumState
import app.bardo.ui.platform.micDeniedMessage
import app.bardo.ui.platform.rememberMicrophoneAccess
import app.bardo.ui.resources.*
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
        strumBeatSeconds = vm.strumBeatSeconds,
        countInSeconds = vm.countInSeconds,
        beatsPerMinute = vm.beatsPerMinute,
        trackTitle = trackTitle,
        songSeconds = vm::songSeconds,
        hasMic = mic.granted,
        micDenied = mic.denied,
        onAllowMic = { mic.ask() },
        onStart = vm::start,
        onStop = vm::pause,
        onTryAgain = vm::reset,
        onDone = onDone,
        onExit = onExit,
    )
}

/**
 * Shows [state]. [songSeconds] says where the track is, read on every frame to move the chords
 * (null when it is not playing); [strumBeatSeconds] is when each chord reaches the line.
 */
@Composable
fun TimedStrumScreen(
    state: TimedStrumState,
    strumBeatSeconds: List<Double>,
    countInSeconds: List<Double> = defaultCountIn,
    beatsPerMinute: Int = PlayAlong.BEATS_PER_MINUTE,
    trackTitle: String? = null,
    songSeconds: () -> Double?,
    hasMic: Boolean,
    micDenied: Boolean,
    onAllowMic: () -> Unit,
    onStart: () -> Unit,
    onStop: () -> Unit,
    onTryAgain: () -> Unit,
    onDone: () -> Unit,
    onExit: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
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
            if (trackTitle == null) LessonTitleRow(onExit) else TitleRow(trackTitle, onExit)
            val changesChords = state.beatChords.distinct().size > 1
            StrumLane(
                chordSymbol = state.chordSymbol,
                beatChords = state.beatChords,
                beats = state.beats,
                strumBeatSeconds = strumBeatSeconds,
                countIn = countInSeconds,
                now = now ?: 0.0,
                volume = volumeFraction(state.levelDb),
                showChords = state.phase != TimedStrumState.Phase.FINISHED,
                description = if (changesChords) stringResource(Res.string.timed_track_lane_description, state.beatChords.distinct().joinToString(", "))
                else stringResource(Res.string.timed_strum_lane_description, state.chordSymbol),
                modifier = Modifier.fillMaxWidth().height(140.dp),
            )
            BeatResultsRow(state.beats)
            val summary = state.summary
            when {
                state.phase == TimedStrumState.Phase.FINISHED && summary != null -> TimedStrumSummary(summary, state.chordSymbol, onTryAgain, onDone)
                state.phase == TimedStrumState.Phase.PLAYING -> {
                    Text(headline(state, now, countInSeconds.size, 60_000L / beatsPerMinute), style = MaterialTheme.typography.titleLarge)
                    if (changesChords) nextChord(state.beatChords, strumBeatSeconds, now)?.let {
                        Text(stringResource(Res.string.timed_track_next, it), style = MaterialTheme.typography.bodyLarge, color = colors.inverseOnSurface)
                    }
                    OutlinedButton(onClick = onStop) { Text(stringResource(Res.string.timed_strum_stop), color = colors.onTertiary) }
                }
                else -> {
                    Text(
                        if (changesChords) stringResource(Res.string.timed_track_body, beatsPerMinute)
                        else stringResource(Res.string.timed_strum_body, chordName(LocalChordLesson.current.chord), beatsPerMinute),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    Text(stringResource(Res.string.timed_strum_evaluated), style = MaterialTheme.typography.bodyMedium, color = colors.inverseOnSurface)
                    val micError = state.micError // a local copy: the state comes from the shared module
                    when {
                        micError != null -> MicrophoneErrorMessage(micError, onAllowMic, onStart)
                        !hasMic -> {
                            Text(stringResource(if (micDenied) micDeniedMessage else Res.string.timed_strum_mic_needed), style = MaterialTheme.typography.bodyLarge)
                            Button(onClick = onAllowMic, colors = yellow()) { Text(stringResource(Res.string.practice_mic_allow)) }
                        }
                        else -> Button(onClick = onStart, colors = yellow()) { Text(stringResource(Res.string.timed_strum_start)) }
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
    val coming = strumBeatSeconds.indexOfFirst { it > (now ?: 0.0) - 0.1 }.takeIf { it >= 0 } ?: return null
    val current = beatChords.getOrNull(coming - 1) ?: beatChords[coming] // the chord in the hand now
    val symbol = beatChords.drop(coming).firstOrNull { it != current } ?: return null
    val chord = ChordCatalog.all.firstOrNull { it.symbol == symbol } ?: return symbol
    return chordName(chord)
}

/** The end of the pass: the title, the band of the chord, how many beats were right and the buttons. */
@Composable
private fun TimedStrumSummary(summary: TimedStrumState.Summary, chordSymbol: String, onTryAgain: () -> Unit, onDone: () -> Unit) {
    val colors = MaterialTheme.colorScheme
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
    if (summary.perChord.isEmpty()) {
        summary.level?.let { MasteryGauge(it, chordSymbol) }
    } else {
        // A track that changes chords: each chord is its own attempt (decided on 2026-12-15).
        summary.perChord.forEach { chord ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(Res.string.timed_track_chord_result, chord.chordSymbol, chord.onTimeAndRight, chord.beats), style = MaterialTheme.typography.bodyLarge)
                chord.level?.let { MasteryBandLabel(it) }
            }
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Button(
            onClick = onTryAgain,
            colors = ButtonDefaults.buttonColors(containerColor = colors.tertiaryContainer, contentColor = colors.inverseOnSurface),
        ) { Text(stringResource(Res.string.practice_try_again)) }
        Button(onClick = onDone, colors = yellow()) { Text(stringResource(Res.string.guided_continue)) }
    }
}

/**
 * The neck lying down, the 6th string on top as in [Fretboard], with the yellow line on the left. Each
 * beat that asks for a strum is a card with the chord, [SECONDS_ON_SCREEN] seconds from the right edge
 * to the line; the beats of the bar to get ready are numbered circles.
 */
@Composable
private fun StrumLane(
    chordSymbol: String,
    beatChords: List<String>,
    beats: List<BeatResult>,
    strumBeatSeconds: List<Double>,
    countIn: List<Double>,
    now: Double,
    volume: Float,
    showChords: Boolean,
    description: String,
    modifier: Modifier = Modifier,
) {
    val measurer = rememberTextMeasurer()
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
        val perSecond = (size.width - lineX) / SECONDS_ON_SCREEN
        fun x(t: Double) = lineX + ((t - now) * perSecond).toFloat()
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
        val labels = (beatChords.ifEmpty { listOf(chordSymbol) }).distinct().associateWith { measurer.measure(it, chordStyle) }
        strumBeatSeconds.forEachIndexed { i, t ->
            val label = labels.getValue(beatChords.getOrNull(i) ?: chordSymbol)
            val cx = x(t)
            if (cx < -card.width || cx > size.width + card.width) return@forEachIndexed
            val color = beatColor(beats.getOrNull(i) ?: BeatResult.PENDING)
            val topLeft = Offset(cx - card.width / 2, (size.height - card.height) / 2)
            drawRoundRect(color, topLeft, card, CornerRadius(10.dp.toPx()))
            drawText(label, topLeft = Offset(cx - label.size.width / 2f, size.height / 2 - label.size.height / 2f))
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
}

@Composable
private fun yellow() = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary, contentColor = MaterialTheme.colorScheme.onSecondary)

/** Volume: from silence (−60 dB) to loud (0 dB), for the thickness of the line. Presentation only. */
private fun volumeFraction(levelDb: Double?): Float = (((levelDb ?: -60.0) + 60.0) / 60.0).coerceIn(0.0, 1.0).toFloat()

/** The bar to get ready of [PlayAlong]. */
private val defaultCountIn: List<Double> = (0 until PlayAlong.COUNT_IN_BARS * PlayAlong.BEATS_PER_BAR).map { it * PlayAlong.BEAT_MILLIS / 1000.0 }

/** The back arrow and the name of a play-along track. */
@Composable
private fun TitleRow(title: String, onExit: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        BackArrowButton(onClick = onExit)
        Text(
            title,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.inverseOnSurface,
            modifier = Modifier.padding(start = 12.dp),
        )
    }
}

/** Where the line is, as a part of the width from the left. */
private const val HIT_LINE = 0.18f

/** How long a chord takes from the right edge to the line. */
private const val SECONDS_ON_SCREEN = 3.5
