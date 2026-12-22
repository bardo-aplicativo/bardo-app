package app.bardo.ui.practice

import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.ui.graphics.graphicsLayer
import app.bardo.ui.platform.reduceMotion
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.foundation.Canvas
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.bardo.domain.Chord
import app.bardo.ui.chords.ChordBox
import app.bardo.tutoring.rhythm.BeatResult
import app.bardo.ui.components.BackArrowButton
import app.bardo.ui.resources.*
import app.bardo.ui.theme.FretboardColors
import org.jetbrains.compose.resources.stringResource

/** Tom's face for the last result: happy when right, confused when wrong, listening otherwise. */
fun moodFor(results: List<BeatResult>): TomMood = when (results.lastOrNull { it != BeatResult.PENDING }) {
    BeatResult.RIGHT -> TomMood.HAPPY
    BeatResult.WRONG_CHORD, BeatResult.MISSED -> TomMood.CONFUSED
    else -> TomMood.CALM
}

/** How many came out right in a row, counting back from the last judged one. */
fun streakOf(results: List<BeatResult>): Int =
    results.filter { it != BeatResult.PENDING }.takeLastWhile { it == BeatResult.RIGHT }.size

/** The top of the play-along screens: back, the name of the track and the score ("12 de 30"). */
@OptIn(ExperimentalLayoutApi::class)
/**
 * The record of the song on screen (its best part of beats right and in time, 0 to 100), read when the
 * song opens; null for a song never played or outside "Tocar junto". Shown during the pass as a goal to
 * beat (2026-12-18); the reward card says "Novo recorde!" at the end.
 */
val LocalSongRecord = compositionLocalOf<Int?> { null }

@Composable
fun PlayAlongTopBar(title: String, results: List<BeatResult>, onExit: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val right = results.count { it == BeatResult.RIGHT }
    val streak = streakOf(results)
    // The run pill pops each time it grows, and more at every 5 in a row: the "combo" of game-like
    // learning apps (2026-12-17). Still when the system asks for less motion (WCAG 2.3.3).
    val still = reduceMotion()
    val pop = remember { Animatable(1f) }
    LaunchedEffect(streak) {
        if (!still && streak >= STREAK_TO_SHOW) {
            pop.snapTo(if (streak % STREAK_MILESTONE == 0) 1.45f else 1.2f)
            pop.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium))
        }
    }
    val pills: @Composable () -> Unit = {
        if (streak >= STREAK_TO_SHOW) {
            val milestone = streak >= STREAK_MILESTONE
            Text(
                stringResource(if (milestone) Res.string.play_along_streak_big else Res.string.play_along_streak, streak),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (milestone) FontWeight.Bold else null,
                color = if (milestone) FretboardColors.onLight else colors.onSecondary,
                modifier = Modifier.padding(end = 8.dp)
                    .graphicsLayer { scaleX = pop.value; scaleY = pop.value }
                    .background(if (milestone) FretboardColors.toPlay else colors.secondary, RoundedCornerShape(50))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            )
        }
        // The record to beat, while the pass is on (the end of the pass shows the new one).
        val record = LocalSongRecord.current
        if (record != null && results.any { it == BeatResult.PENDING }) {
            Text(
                stringResource(Res.string.play_along_record_to_beat, record),
                style = MaterialTheme.typography.labelLarge,
                color = colors.inverseOnSurface,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.padding(end = 8.dp)
                    .border(1.5.dp, colors.inverseOnSurface, RoundedCornerShape(50))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            )
        }
        Text(
            stringResource(Res.string.play_along_score, right, results.size),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = colors.onSurface,
            maxLines = 1,
            softWrap = false, // "15 de 16" stays on one line next to the run pill on a narrow phone
            modifier = Modifier.background(colors.surface, RoundedCornerShape(50)).padding(horizontal = 14.dp, vertical = 6.dp),
        )
    }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        // On a narrow phone the score goes under the title, so the title keeps its width.
        val narrow = maxWidth < NARROW
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                BackArrowButton(onClick = onExit)
                Text(
                    title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.inverseOnSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(start = 12.dp).weight(1f),
                )
                if (!narrow) pills()
            }
            if (narrow) {
                // Wraps instead of cutting "15 de 16" when the run pill is long (2026-12-18).
                FlowRow(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(0.dp, Alignment.End),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    itemVerticalAlignment = Alignment.CenterVertically,
                ) { pills() }
            }
        }
    }
}

/** Below this width the screens stack instead of putting things side by side. */
internal val NARROW = 520.dp

/** The widest the play-along screens get, so a computer screen does not stretch the text. */
val MAX_CONTENT_WIDTH = 1100.dp

/**
 * Tom beside the result on a wide screen; above it, smaller, on a narrow phone, so the result
 * and the points card keep the whole width.
 */
@Composable
fun TomBeside(mood: TomMood, size: Dp, content: @Composable ColumnScope.() -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        if (maxWidth < NARROW) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                TomHead(mood, Modifier.size(size * 0.7f))
                content()
            }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                TomHead(mood, Modifier.size(size))
                Column(verticalArrangement = Arrangement.spacedBy(10.dp), content = content)
            }
        }
    }
}

/** How far the track is, as a thin bar under the neck. */
@Composable
fun PlayAlongProgress(fraction: Float, description: String) {
    val shown by animateFloatAsState(fraction.coerceIn(0f, 1f), label = "progress")
    LinearProgressIndicator(
        progress = { shown },
        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(50)).semantics { contentDescription = description },
        color = MaterialTheme.colorScheme.secondary,
        trackColor = MaterialTheme.colorScheme.tertiaryContainer,
    )
}

/** While playing: Tom reacting, what to do now, and what comes next. */
@Composable
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
fun PlayAlongFeedback(results: List<BeatResult>, headline: String, next: String?, nextChart: Chord? = null, trailing: @Composable () -> Unit) {
    val colors = MaterialTheme.colorScheme
    // A short buzz for each judged beat or note, so the hand feels the result without looking away
    // from the guitar; a stronger one for a wrong or missed one.
    val haptics = LocalHapticFeedback.current
    val judged = results.count { it != BeatResult.PENDING }
    var felt by remember { mutableStateOf(judged) }
    LaunchedEffect(judged) {
        if (judged > felt) {
            val last = results.lastOrNull { it != BeatResult.PENDING }
            haptics.performHapticFeedback(
                if (last == BeatResult.WRONG_CHORD || last == BeatResult.MISSED) HapticFeedbackType.LongPress else HapticFeedbackType.TextHandleMove,
            )
        }
        felt = judged
    }
    // On a phone standing up the buttons go under the Tom, so the feedback keeps its width and
    // "Prepare-se" does not break letter by letter (2026-12-18).
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val stacked = maxWidth < FEEDBACK_STACK_WIDTH
        val message: @Composable () -> Unit = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                TomHead(moodFor(results), Modifier.size(64.dp))
                Column(Modifier.weight(1f)) {
                    // Read aloud by TalkBack when it changes, without moving the focus (WCAG 4.1.3).
                    Text(
                        headline,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    )
                    next?.let { Text(it, style = MaterialTheme.typography.bodyLarge, color = colors.inverseOnSurface) }
                }
                // The shape of the next chord, small, beside its name (decoration: the text says it).
                nextChart?.let { chord ->
                    Box(Modifier.background(colors.surface, RoundedCornerShape(12.dp)).padding(horizontal = 6.dp, vertical = 4.dp)) {
                        ChordBox(chord, Modifier.size(width = 50.dp, height = 56.dp))
                    }
                }
            }
        }
        if (stacked) {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                message()
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { trailing() }
            }
        } else {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.weight(1f)) { message() }
                trailing()
            }
        }
    }
}

/** The three colours, explained before playing. */
@Composable
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
fun PlayAlongLegend() {
    // Wraps on a narrow phone instead of squeezing the last item.
    FlowRow(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        LegendItem(BeatResult.RIGHT, stringResource(Res.string.play_along_legend_right))
        LegendItem(BeatResult.LATE, stringResource(Res.string.play_along_legend_close))
        LegendItem(BeatResult.MISSED, stringResource(Res.string.play_along_legend_wrong))
    }
}

@Composable
private fun LegendItem(result: BeatResult, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        // The same mark the lane draws, so the colours are never the only clue (WCAG 1.4.1).
        Canvas(Modifier.size(20.dp)) { resultMark(center, size.minDimension / 2, result) }
        Text(label, style = MaterialTheme.typography.bodyMedium)
    }
}

/**
 * At the end: how the beats or notes came out, as one bar split by colour, with the counts under it
 * ("10 certas · 3 fora do tempo · 2 erradas ou perdidas").
 */
@Composable
fun ResultBreakdown(results: List<BeatResult>) {
    val right = results.count { it == BeatResult.RIGHT }
    val close = results.count { it == BeatResult.EARLY || it == BeatResult.LATE }
    val wrong = results.size - right - close
    val words = listOfNotNull(
        // "1 certa", not "1 certas" (2026-12-22).
        if (right == 1) stringResource(Res.string.play_along_breakdown_right_one)
        else stringResource(Res.string.play_along_breakdown_right, right),
        close.takeIf { it > 0 }?.let { stringResource(Res.string.play_along_breakdown_close, it) },
        when (wrong) {
            0 -> null
            1 -> stringResource(Res.string.play_along_breakdown_wrong_one)
            else -> stringResource(Res.string.play_along_breakdown_wrong, wrong)
        },
    ).joinToString(" · ")
    Column(Modifier.fillMaxWidth().semantics { contentDescription = words }, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(Modifier.fillMaxWidth().height(14.dp).clip(RoundedCornerShape(50))) {
            listOf(right to FretboardColors.correct, close to FretboardColors.almost, wrong to FretboardColors.wrong)
                .filter { it.first > 0 }
                .forEach { (n, color) -> Box(Modifier.weight(n.toFloat()).fillMaxHeight().background(color)) }
            if (results.isEmpty()) Spacer(Modifier.weight(1f))
        }
        Text(words, style = MaterialTheme.typography.bodyLarge)
    }
}

/** A run of right ones from this many on shows "5 seguidas!". */
private const val STREAK_TO_SHOW = 3

/** From this many in a row the pill turns orange and pops bigger at every multiple. */
private const val STREAK_MILESTONE = 5

/** Below this width the play-along buttons go under the feedback instead of beside it. */
private val FEEDBACK_STACK_WIDTH = 480.dp
