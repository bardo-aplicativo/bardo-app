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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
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
private val WIDE_BAR: Dp = 480.dp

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
        val wide = maxWidth >= WIDE_BAR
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
            val buttons = @Composable {
                if (onPrevious != null) {
                    TextButton(onClick = onPrevious) { Text(stringResource(Res.string.guided_previous), color = colors.onTertiary) }
                }
                if (onNext != null) {
                    TextButton(onClick = onNext) { Text(stringResource(Res.string.guided_next), color = colors.secondary) }
                }
            }
            if (wide) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    name(Modifier.weight(1f))
                    buttons()
                }
            } else {
                name(Modifier.fillMaxWidth().padding(top = 8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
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
