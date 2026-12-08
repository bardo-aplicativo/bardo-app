package app.bardo.ui.practice

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.bardo.R
import app.bardo.tutoring.MasteryLevel
import app.bardo.ui.components.AdaptivePanes
import app.bardo.ui.components.BardoPrimaryButton
import app.bardo.ui.components.labelRes

/**
 * Stage 7 of the guided lesson: what the student learned, the band of the chord (never the number,
 * CLAUDE.md, section 5), "Repetir a aula" and "Continuar na trilha".
 *
 * @param level the band after the last attempt; null when there was no attempt or nobody is signed in.
 */
@Composable
fun LessonSummaryScreen(
    chordSymbol: String,
    level: MasteryLevel?,
    onRepeatLesson: () -> Unit,
    onContinue: () -> Unit,
    onExit: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Surface(Modifier.fillMaxSize(), color = colors.tertiary, contentColor = colors.onTertiary) {
        AdaptivePanes(
            modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(16.dp),
            start = {
                LessonTitleRow(onExit)
                TomHead(TomMood.HAPPY, Modifier.size(180.dp).align(Alignment.CenterHorizontally))
            },
            end = {
                Text(stringResource(R.string.guided_summary_title), style = MaterialTheme.typography.titleLarge, color = colors.inverseOnSurface)
                listOf(
                    R.string.guided_summary_item_fingers,
                    R.string.guided_summary_item_strings,
                    R.string.guided_summary_item_feedback,
                    R.string.guided_summary_item_play_along,
                ).forEach { BulletText(stringResource(it)) }
                Text(
                    if (level != null) stringResource(R.string.guided_summary_band, chordSymbol, stringResource(level.labelRes))
                    else stringResource(R.string.guided_summary_no_attempt),
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.secondary,
                )
                BardoPrimaryButton(text = stringResource(R.string.guided_summary_continue), onClick = onContinue)
                OutlinedButton(onClick = onRepeatLesson, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                    Text(stringResource(R.string.guided_summary_repeat), color = colors.onTertiary)
                }
            },
        )
    }
}
