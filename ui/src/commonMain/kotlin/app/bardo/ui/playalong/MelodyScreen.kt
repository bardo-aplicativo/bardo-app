package app.bardo.ui.playalong

import androidx.compose.animation.core.withInfiniteAnimationFrameNanos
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
import app.bardo.domain.StringTarget
import app.bardo.learner.StrumAttempt
import app.bardo.tutoring.rhythm.BeatResult
import app.bardo.tutoring.rhythm.MelodyState
import app.bardo.tutoring.rhythm.MelodyTrack
import app.bardo.tutoring.rhythm.TimedStrumState
import app.bardo.ui.components.BackArrowButton
import app.bardo.ui.components.LockToLandscape
import app.bardo.ui.platform.micDeniedMessage
import app.bardo.ui.platform.rememberMicrophoneAccess
import app.bardo.ui.practice.MicrophoneErrorMessage
import app.bardo.ui.practice.spokenNoteName
import app.bardo.ui.resources.*
import app.bardo.ui.theme.FretboardColors
import org.jetbrains.compose.resources.stringResource
import kotlin.math.floor

/**
 * A melody that plays along, scrolling sideways (decided on 2026-12-15), lying down like the lessons.
 * The notes come along their strings to the yellow line, each with its fret; the student plucks the
 * note when it gets there. Evaluated (the note and the time) but **outside the BKT**: nothing is
 * recorded. The microphone closes when the screen leaves or goes to the background.
 */
@Composable
fun MelodyRoute(
    track: MelodyTrack,
    onExit: () -> Unit,
    vm: MelodyViewModel = viewModel(key = "melody-${track.id}", factory = MelodyViewModel.factory(track)),
) {
    LockToLandscape()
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
    MelodyScreen(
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
        onStop = vm::pause,
        onTryAgain = vm::reset,
        onExit = onExit,
    )
}

/** Shows [state]. [songSeconds] says where the melody is, read on every frame to move the notes. */
@Composable
fun MelodyScreen(
    title: String,
    track: MelodyTrack,
    state: MelodyState,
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
) {
    val colors = MaterialTheme.colorScheme
    var now by remember { mutableStateOf<Double?>(null) }
    LaunchedEffect(state.phase) {
        now = null
        if (state.phase == TimedStrumState.Phase.PLAYING) {
            while (true) withInfiniteAnimationFrameNanos { now = songSeconds() }
        }
    }
    val names = track.noteNames

    Surface(Modifier.fillMaxSize(), color = colors.tertiary, contentColor = colors.onTertiary) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BackArrowButton(onClick = onExit)
                Text(title, style = MaterialTheme.typography.headlineSmall, color = colors.inverseOnSurface, modifier = Modifier.padding(start = 12.dp))
            }
            MelodyLane(
                track = track,
                names = names,
                notes = state.notes,
                noteSeconds = noteSeconds,
                countIn = countInSeconds,
                now = now ?: 0.0,
                volume = (((state.levelDb ?: -60.0) + 60.0) / 60.0).coerceIn(0.0, 1.0).toFloat(),
                showNotes = state.phase != TimedStrumState.Phase.FINISHED,
                description = stringResource(Res.string.melody_lane_description, title),
                modifier = Modifier.fillMaxWidth().height(160.dp),
            )
            NoteResultsRow(state.notes)
            val summary = state.summary
            when {
                state.phase == TimedStrumState.Phase.FINISHED && summary != null -> {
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
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Button(
                            onClick = onTryAgain,
                            colors = ButtonDefaults.buttonColors(containerColor = colors.tertiaryContainer, contentColor = colors.inverseOnSurface),
                        ) { Text(stringResource(Res.string.practice_try_again)) }
                        Button(onClick = onExit, colors = yellow()) { Text(stringResource(Res.string.guided_continue)) }
                    }
                }
                state.phase == TimedStrumState.Phase.PLAYING -> {
                    Text(headline(state, now, countInSeconds.size, track.beatSeconds), style = MaterialTheme.typography.titleLarge)
                    nextNote(track, names, noteSeconds, now)?.let { Text(it, style = MaterialTheme.typography.bodyLarge, color = colors.inverseOnSurface) }
                    OutlinedButton(onClick = onStop) { Text(stringResource(Res.string.timed_strum_stop), color = colors.onTertiary) }
                }
                else -> {
                    Text(stringResource(Res.string.melody_body, track.beatsPerMinute), style = MaterialTheme.typography.bodyLarge)
                    Text(stringResource(Res.string.melody_not_in_bkt), style = MaterialTheme.typography.bodyMedium, color = colors.inverseOnSurface)
                    val micError = state.micError
                    when {
                        micError != null -> MicrophoneErrorMessage(micError, onAllowMic, onStart)
                        !hasMic -> {
                            Text(stringResource(if (micDenied) micDeniedMessage else Res.string.melody_mic_needed), style = MaterialTheme.typography.bodyLarge)
                            Button(onClick = onAllowMic, colors = yellow()) { Text(stringResource(Res.string.practice_mic_allow)) }
                        }
                        else -> Button(onClick = onStart, colors = yellow()) { Text(stringResource(Res.string.timed_strum_start)) }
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
    if (beat < countInBeats) return stringResource(Res.string.timed_strum_count_in, beat.coerceAtLeast(0) + 1)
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

/**
 * The neck lying down, the 6th string on top as in the lessons, with the yellow line on the left.
 * Each note is a circle with its name on its string, with the fret under it ("0" is an open string),
 * and a tail as long as the note lasts.
 */
@Composable
private fun MelodyLane(
    track: MelodyTrack,
    names: List<String>,
    notes: List<BeatResult>,
    noteSeconds: List<Double>,
    countIn: List<Double>,
    now: Double,
    volume: Float,
    showNotes: Boolean,
    description: String,
    modifier: Modifier = Modifier,
) {
    val measurer = rememberTextMeasurer()
    val nameStyle = TextStyle(color = FretboardColors.onFinger, fontSize = 13.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
    val fretStyle = TextStyle(color = FretboardColors.onFinger, fontSize = 11.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
    Canvas(modifier.semantics { contentDescription = description }) {
        drawRoundRect(FretboardColors.wood, cornerRadius = CornerRadius(12.dp.toPx()))
        val top = size.height * 0.1f
        val gap = size.height * 0.8f / 5
        fun rowY(target: StringTarget.Play) = top + (6 - target.string.number) * gap
        for (s in 0 until 6) {
            val y = top + s * gap
            drawLine(FretboardColors.wire, Offset(0f, y), Offset(size.width, y), strokeWidth = (1.2f + s * 0.35f).dp.toPx())
        }
        val lineX = size.width * HIT_LINE
        val perSecond = (size.width - lineX) / SECONDS_ON_SCREEN
        fun x(t: Double) = lineX + ((t - now) * perSecond).toFloat()
        drawLine(FretboardColors.current, Offset(lineX, 0f), Offset(lineX, size.height), strokeWidth = (4f + 6f * volume).dp.toPx())
        if (!showNotes) return@Canvas

        val r = (gap * 0.62f).coerceAtMost(18.dp.toPx())
        countIn.forEachIndexed { i, t ->
            val cx = x(t)
            if (cx < -40f || cx > size.width + 40f) return@forEachIndexed
            drawCircle(FretboardColors.fingerBorder, r * 0.8f, Offset(cx, size.height / 2))
            val label = measurer.measure((i + 1).toString(), fretStyle)
            drawText(label, topLeft = Offset(cx - label.size.width / 2f, size.height / 2 - label.size.height / 2f))
        }
        noteSeconds.forEachIndexed { i, t ->
            val note = track.notes[i]
            val cx = x(t)
            val tail = (note.beats * track.beatSeconds * perSecond).toFloat() - r
            if (cx + tail < -r || cx > size.width + r) return@forEachIndexed
            val color = noteColor(notes.getOrNull(i) ?: BeatResult.PENDING)
            val cy = rowY(note.target)
            if (note.beats > 1.0) drawRoundRect(color.copy(alpha = 0.55f), Offset(cx, cy - r * 0.35f), Size(tail, r * 0.7f), CornerRadius(r * 0.35f))
            drawCircle(color, r, Offset(cx, cy))
            val name = measurer.measure(names[i], nameStyle)
            drawText(name, topLeft = Offset(cx - name.size.width / 2f, cy - name.size.height / 2f))
            val fret = measurer.measure(note.target.fret.toString(), fretStyle)
            val fy = (cy + r + 1.dp.toPx()).coerceAtMost(size.height - fret.size.height.toFloat())
            drawText(fret, topLeft = Offset(cx - fret.size.width / 2f, fy))
        }
    }
}

/** One dot per note, in its color; read aloud as "13 de 30 notas certas e no tempo". */
@Composable
private fun NoteResultsRow(notes: List<BeatResult>) {
    val description = stringResource(Res.string.melody_progress, notes.count { it == BeatResult.RIGHT }, notes.size)
    Row(Modifier.semantics { contentDescription = description }, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        notes.forEach { Box(Modifier.size(10.dp).background(noteColor(it), CircleShape)) }
    }
}

private fun noteColor(result: BeatResult): Color = when (result) {
    BeatResult.PENDING -> FretboardColors.toPlay
    BeatResult.RIGHT -> FretboardColors.correct
    BeatResult.EARLY, BeatResult.LATE -> FretboardColors.almost
    BeatResult.WRONG_CHORD, BeatResult.MISSED -> FretboardColors.wrong
}

@Composable
private fun yellow() = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary, contentColor = MaterialTheme.colorScheme.onSecondary)

/** Where the line is, as a part of the width from the left. */
private const val HIT_LINE = 0.18f

/** How long a note takes from the right edge to the line. */
private const val SECONDS_ON_SCREEN = 3.5
