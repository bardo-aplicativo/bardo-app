package app.bardo.ui.practice

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.bardo.ui.resources.*
import app.bardo.tutoring.lesson.PlayAlong
import app.bardo.tutoring.lesson.StepPlayback
import app.bardo.tutoring.practice.PracticeStringState
import app.bardo.ui.components.AdaptivePanes
import app.bardo.ui.components.BardoPrimaryButton

/**
 * Stage 6 of the guided lesson: the whole Mi menor on a slow beat ([PlayAlong]). One bar to get
 * ready, then a strum down on every beat; the strings vibrate on the beat. "Iniciar", "Pausar" and
 * "Repetir" control it.
 *
 * Not evaluated and the microphone stays off (CLAUDE.md, section 3): the screen says so and never
 * says if a strum was right.
 *
 * @param onDone "Continuar": on to the summary.
 */
@Composable
fun PlayAlongScreen(strings: List<PracticeStringState>, onDone: () -> Unit, onExit: () -> Unit) {
    val playback = rememberStepPlayback(PlayAlong.TOTAL_BEATS, PlayAlong.BEAT_MILLIS)
    PlayAlongContent(
        strings = strings,
        playback = playback.value,
        onPlay = { playback.value = playback.value.play() },
        onPause = { playback.value = playback.value.pause() },
        onRestart = { playback.value = playback.value.restart() },
        onDone = onDone,
        onExit = onExit,
    )
}

/** [PlayAlongScreen] showing the beat [playback] is on, without the clock (also for the tests). */
@Composable
fun PlayAlongContent(
    strings: List<PracticeStringState>,
    playback: StepPlayback,
    onPlay: () -> Unit,
    onPause: () -> Unit,
    onRestart: () -> Unit,
    onDone: () -> Unit,
    onExit: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val beatIndex = playback.index
    val beat = beatIndex.takeIf { it >= 0 }?.let(PlayAlong::beat)
    val finished = playback.finished
    val bounce = remember { Animatable(1f) }
    LaunchedEffect(beatIndex) {
        if (beat != null) {
            bounce.snapTo(1.25f)
            bounce.animateTo(1f, tween(durationMillis = (PlayAlong.BEAT_MILLIS * 0.6).toInt()))
        }
    }

    Surface(Modifier.fillMaxSize(), color = colors.tertiary, contentColor = colors.onTertiary) {
        AdaptivePanes(
            modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(16.dp),
            start = {
                LessonTitleRow(onExit)
                Text(stringResource(Res.string.guided_play_along_body, PlayAlong.BEATS_PER_MINUTE), style = MaterialTheme.typography.bodyLarge)
                Text(stringResource(Res.string.guided_play_along_not_evaluated), style = MaterialTheme.typography.bodyMedium, color = colors.inverseOnSurface)
                Fretboard(
                    strings = strings,
                    currentIndex = null,
                    listening = false,
                    volume = 0f,
                    description = stringResource(Res.string.guided_fingers_neck_description, fingerInstruction(strings)),
                    modifier = Modifier.fillMaxWidth().height(150.dp),
                    pluckKey = if (beat?.strum == true) beatIndex + 1 else 0,
                    plucked = strings.indices.toSet(),
                )
            },
            end = {
                val headline = when {
                    finished -> stringResource(Res.string.guided_play_along_done)
                    beat == null -> stringResource(Res.string.guided_play_along_intro)
                    beat.countIn -> stringResource(Res.string.guided_play_along_count_in, beat.beatInBar)
                    else -> stringResource(Res.string.guided_play_along_strum, beat.beatInBar)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "↓",
                        style = MaterialTheme.typography.displaySmall,
                        color = if (beat?.strum == true) colors.secondary else colors.inverseOnSurface,
                        modifier = Modifier.scale(bounce.value).padding(end = 12.dp),
                    )
                    Text(headline, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                }
                BeatDots(beat)
                if (beat != null && !beat.countIn) {
                    Text(
                        stringResource(Res.string.guided_play_along_bar, beat.bar, PlayAlong.PLAYING_BARS),
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.inverseOnSurface,
                    )
                }
                DemoControls(
                    playing = playback.playing,
                    started = playback.started,
                    onPlay = onPlay,
                    onPause = onPause,
                    onRestart = onRestart,
                )
                BardoPrimaryButton(text = stringResource(Res.string.guided_continue), onClick = onDone)
            },
        )
    }
}

/** One dot per beat of the bar; the current one is big and yellow. */
@Composable
private fun BeatDots(beat: PlayAlong.Beat?) {
    val colors = MaterialTheme.colorScheme
    val description = beat?.let { stringResource(Res.string.guided_play_along_beat, it.beatInBar, PlayAlong.BEATS_PER_BAR) }.orEmpty()
    Row(
        Modifier.semantics { contentDescription = description },
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        for (n in 1..PlayAlong.BEATS_PER_BAR) {
            val now = beat?.beatInBar == n
            Box(
                Modifier.size(if (now) 36.dp else 24.dp).background(if (now) colors.secondary else colors.tertiaryContainer, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    n.toString(),
                    style = MaterialTheme.typography.labelLarge,
                    color = if (now) colors.onSecondary else colors.onTertiary,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}
