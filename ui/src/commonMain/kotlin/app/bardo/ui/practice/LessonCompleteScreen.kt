package app.bardo.ui.practice

import androidx.compose.animation.core.Animatable
import app.bardo.ui.components.rememberButtonFocus
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.bardo.tutoring.gamification.Reward
import app.bardo.ui.resources.*
import app.bardo.tutoring.MasteryLevel
import app.bardo.tutoring.practice.ChordPracticeState
import app.bardo.ui.components.AdaptivePanes
import app.bardo.ui.components.isShortWindow
import app.bardo.ui.components.windowHeight
import app.bardo.ui.components.isBigTextPhone
import app.bardo.ui.components.isNarrowWindow
import androidx.compose.foundation.layout.ColumnScope
import app.bardo.ui.components.labelRes

/**
 * The end of an attempt (Figma "Lição concluida", node 824:1032): Tom on the left, the result and
 * the band of the chord on the right. Tom jumps in, the gauge fills up to the band.
 *
 * The gauge shows the band, never the number behind it (CLAUDE.md, section 5): a third for
 * "Não domina", two thirds for "Está aprendendo", full for "Domina". The Figma "84% de evolução" is
 * the raw number, which the app does not show.
 *
 * "Tocar acorde em uma música" and "Próximo acorde" are not in the November slice: only Mi menor.
 *
 * @param onContinue in the guided lesson, "Continuar" goes on to the play-along; "Voltar à trilha"
 *   becomes a link under the buttons.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LessonCompleteScreen(
    summary: ChordPracticeState.Summary,
    chordSymbol: String,
    onPlayAgain: () -> Unit,
    onBackToTrail: () -> Unit,
    onContinue: (() -> Unit)? = null,
    reward: Reward? = null,
) {
    val colors = MaterialTheme.colorScheme
    val jump = remember { Animatable(0.6f) }
    LaunchedEffect(Unit) { jump.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow)) }

    // Since 2026-12-18: on a phone lying down (short window), a smaller mascot and the buttons right under
    // the title, so the next step shows without scrolling.
    // Since 2026-12-22, also on a small phone standing up (under 400 dp wide and 700 dp high).
    // Also with big system text on any phone standing up (WCAG 1.4.4, 2026-12-22).
    val short = isShortWindow() || (isNarrowWindow() && windowHeight() < 700.dp) || isBigTextPhone()
    val actions: @Composable ColumnScope.() -> Unit = {
                // The two buttons wrap to two lines on a narrow phone, instead of squeezing "Continuar"
                // letter by letter (since 2026-12-22).
                FlowRow(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (onContinue == null) {
                        val ringFocus1 = rememberButtonFocus(MaterialTheme.colorScheme.secondary)
                        Button(
                            interactionSource = ringFocus1.source,
                            modifier = ringFocus1.modifier,
                            onClick = onBackToTrail,
                            colors = ButtonDefaults.buttonColors(containerColor = colors.tertiaryContainer, contentColor = colors.inverseOnSurface),
                        ) { Text(stringResource(Res.string.lesson_complete_back_to_trail)) }
                        val ringFocus2 = rememberButtonFocus(MaterialTheme.colorScheme.onSecondary)
                        Button(
                            interactionSource = ringFocus2.source,
                            modifier = ringFocus2.modifier,
                            onClick = onPlayAgain,
                            colors = ButtonDefaults.buttonColors(containerColor = colors.secondary, contentColor = colors.onSecondary),
                        ) { Text(stringResource(Res.string.practice_try_again)) }
                    } else {
                        val ringFocus3 = rememberButtonFocus(MaterialTheme.colorScheme.secondary)
                        Button(
                            interactionSource = ringFocus3.source,
                            modifier = ringFocus3.modifier,
                            onClick = onPlayAgain,
                            colors = ButtonDefaults.buttonColors(containerColor = colors.tertiaryContainer, contentColor = colors.inverseOnSurface),
                        ) { Text(stringResource(Res.string.practice_try_again)) }
                        val ringFocus4 = rememberButtonFocus(MaterialTheme.colorScheme.onSecondary)
                        Button(
                            interactionSource = ringFocus4.source,
                            modifier = ringFocus4.modifier,
                            onClick = onContinue,
                            colors = ButtonDefaults.buttonColors(containerColor = colors.secondary, contentColor = colors.onSecondary),
                        ) { Text(stringResource(Res.string.guided_continue)) }
                    }
                }
                if (onContinue != null) {
                    TextButton(onClick = onBackToTrail, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                        Text(stringResource(Res.string.lesson_complete_back_to_trail), color = colors.inverseOnSurface)
                    }
                }
    }
    Surface(Modifier.fillMaxSize(), color = colors.tertiary, contentColor = colors.onTertiary) {
        AdaptivePanes(
            modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(20.dp),
            start = {
                Box(
                    Modifier.widthIn(max = if (short) 150.dp else 280.dp).fillMaxWidth().aspectRatio(1f).align(Alignment.CenterHorizontally)
                        .scale(jump.value).background(colors.tertiaryContainer, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        painterResource(if (summary.correctAttempt) Res.drawable.img_mascot_lute else Res.drawable.img_mascot_open_arms),
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize().padding(24.dp),
                    )
                }
            },
            end = {
                Text(
                    stringResource(if (summary.correctAttempt) Res.string.lesson_complete_title else Res.string.lesson_complete_title_retry),
                    style = MaterialTheme.typography.headlineLarge,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (short) actions()
                summary.level?.let { MasteryGauge(it, chordSymbol, Modifier.align(Alignment.CenterHorizontally)) }
                Text(
                    stringResource(Res.string.practice_summary, summary.correctStrings, summary.totalStrings),
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
                val lessonChord = LocalChordLesson.current.chord
                val lessonChordName = chordName(lessonChord)
                Text(
                    stringResource(
                        when {
                            summary.correctAttempt && summary.level == MasteryLevel.MASTERED -> Res.string.lesson_complete_mastered
                            summary.correctAttempt -> Res.string.practice_summary_correct
                            else -> Res.string.practice_summary_wrong
                        },
                        lessonChord.symbol,
                        lessonChordName,
                    ),
                    style = MaterialTheme.typography.bodyLarge,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
                reward?.let { RewardCard(it, Modifier.align(Alignment.CenterHorizontally)) }
                if (!short) actions()
            },
        )
    }
}

/** Half a ring that fills up to the band, with the band's name inside. */
@Composable
internal fun MasteryGauge(level: MasteryLevel, chordSymbol: String, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val target = when (level) {
        MasteryLevel.NOT_MASTERED -> 1f / 3f
        MasteryLevel.LEARNING -> 2f / 3f
        MasteryLevel.MASTERED -> 1f
    }
    val fill = remember { Animatable(0f) }
    LaunchedEffect(target) { fill.animateTo(target, tween(durationMillis = 1200, delayMillis = 300, easing = FastOutSlowInEasing)) }

    Box(modifier.size(width = 210.dp, height = 116.dp), contentAlignment = Alignment.BottomCenter) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = 22.dp.toPx()
            val diameter = size.width - stroke
            val topLeft = Offset(stroke / 2, stroke / 2)
            val arc = Size(diameter, diameter)
            drawArc(colors.tertiaryContainer, 180f, 180f, false, topLeft, arc, style = Stroke(stroke, cap = StrokeCap.Round))
            drawArc(colors.secondary, 180f, 180f * fill.value, false, topLeft, arc, style = Stroke(stroke, cap = StrokeCap.Round))
        }
        androidx.compose.foundation.layout.Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(stringResource(level.labelRes), style = MaterialTheme.typography.titleMedium, color = colors.inverseOnSurface)
            Text(stringResource(Res.string.lesson_complete_gauge_caption, chordSymbol), style = MaterialTheme.typography.bodyMedium, color = colors.inverseOnSurface)
        }
    }
}
