package app.bardo.ui.practice

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.foundation.interaction.MutableInteractionSource
import app.bardo.ui.components.isShortWindow
import app.bardo.ui.components.focusRing
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.ButtonDefaults
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.bardo.ui.resources.*
import app.bardo.tutoring.lesson.GuidedLessonStage

/** From this width on, the stage name and both buttons fit in one line. */
// 640 dp since 2026-12-22: at 480 dp the name was cut ("Etapa 3 de 7 · Posição d…") on a foldable or small tablet.
private val WIDE_BAR: Dp = 640.dp

/**
 * On top of every stage of the guided lesson: which stage this is ("Etapa 3 de 7 · Posição dos
 * dedos"), one segment per stage filled up to this one, and "Etapa anterior" / "Próxima etapa".
 * A null [onPrevious] or [onNext] hides that button.
 */
@Composable
fun GuidedLessonBar(
    stage: GuidedLessonStage,
    onPrevious: (() -> Unit)?,
    onNext: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val label = stringResource(Res.string.guided_stage_of, stage.number, GuidedLessonStage.COUNT, stringResource(stage.title))
    // Narrow (phone standing up): the buttons go under the stage name, so the name is not squeezed.
    BoxWithConstraints(modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        // Measured in letters, not dp: with big system text (WCAG 1.4.4, 2026-12-22), "Próxima etapa" was cut on a 412 dp phone.
        val room = maxWidth / LocalDensity.current.fontScale.coerceAtLeast(1f)
        val wide = room >= WIDE_BAR
        val tiny = room < TINY_BAR
        // A phone lying down (under 480 dp high, 2026-12-22): one row even below 640 dp, with the name in up to
        // two lines beside the buttons, so the stage itself gets the height (640 × 360).
        val oneRow = wide || (isShortWindow() && room >= SHORT_ONE_ROW)
        Column(Modifier.fillMaxWidth()) {
            val name = @Composable { textModifier: Modifier ->
                Text(
                    label,
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.inverseOnSurface,
                    maxLines = if (wide) 1 else 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = textModifier,
                )
            }
            // One line each, with less side padding when narrow, so "Próxima etapa" never breaks in two (2026-12-18).
            val padding = if (wide) ButtonDefaults.TextButtonContentPadding else PaddingValues(horizontal = 8.dp, vertical = 8.dp)
            val buttonText = if (tiny) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelLarge
            val buttons = @Composable {
                if (onPrevious != null) {
                    val focus = remember { MutableInteractionSource() }
                    TextButton(onClick = onPrevious, contentPadding = padding, interactionSource = focus, modifier = Modifier.focusRing(focus, RoundedCornerShape(50), colors.secondary)) { Text(stringResource(Res.string.guided_previous), color = colors.onTertiary, style = buttonText, maxLines = 1, softWrap = false) }
                }
                if (onNext != null) {
                    val focus = remember { MutableInteractionSource() }
                    TextButton(onClick = onNext, contentPadding = padding, interactionSource = focus, modifier = Modifier.focusRing(focus, RoundedCornerShape(50), colors.secondary)) { Text(stringResource(Res.string.guided_next), color = colors.secondary, style = buttonText, maxLines = 1, softWrap = false) }
                }
            }
            if (oneRow) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    name(Modifier.weight(1f))
                    buttons()
                }
            } else {
                name(Modifier.fillMaxWidth().padding(top = 8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = if (onPrevious != null && onNext != null) Arrangement.SpaceBetween else Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                    buttons()
                }
            }
            Row(
                Modifier.fillMaxWidth().semantics {
                    contentDescription = label
                    progressBarRangeInfo = ProgressBarRangeInfo(stage.number.toFloat(), 0f..GuidedLessonStage.COUNT.toFloat(), GuidedLessonStage.COUNT)
                },
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                GuidedLessonStage.entries.forEach { s ->
                    val color by animateColorAsState(if (s <= stage) colors.secondary else colors.tertiaryContainer, label = "stage segment")
                    Box(Modifier.weight(1f).height(6.dp).background(color, RoundedCornerShape(3.dp)))
                }
            }
        }
    }
}

/** On a phone lying down, from this width on, the name and the buttons share one row. */
private val SHORT_ONE_ROW: Dp = 480.dp

/** Below this (a small phone standing up), the step buttons use a smaller text, to fit on one line. */
private val TINY_BAR = 340.dp
