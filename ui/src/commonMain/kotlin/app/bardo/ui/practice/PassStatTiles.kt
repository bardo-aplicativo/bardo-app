package app.bardo.ui.practice

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.bardo.tutoring.rhythm.BeatResult
import app.bardo.ui.platform.reduceMotion
import app.bardo.ui.resources.*
import app.bardo.ui.theme.FretboardColors
import org.jetbrains.compose.resources.stringResource

/** The longest run of right ones in the pass ("Maior sequência"). */
fun longestRun(results: List<BeatResult>): Int {
    var best = 0
    var run = 0
    results.forEach { result ->
        run = if (result == BeatResult.RIGHT) run + 1 else 0
        if (run > best) best = run
    }
    return best
}

/**
 * The end of a pass in three tiles, the pattern of language-learning apps' "lição concluída"
 * (2026-12-17, the team asked for Duolingo-like references): the points earned, how many came out
 * right and on time, and the longest run. Each tile has its colour and its name in words, so the colour
 * is never the only clue (WCAG 1.4.1); the numbers count up unless the system asks for less motion.
 */
@Composable
fun PassStatTiles(results: List<BeatResult>, xp: Int?) {
    val right = results.count { it == BeatResult.RIGHT }
    val percent = if (results.isEmpty()) 0 else right * 100 / results.size
    val colors = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        xp?.let {
            StatTile(stringResource(Res.string.pass_stat_xp), it, { n -> stringResource(Res.string.pass_stat_xp_value, n) }, colors.secondary, colors.onSecondary, Modifier.weight(1f))
        }
        StatTile(stringResource(Res.string.pass_stat_accuracy), percent, { n -> stringResource(Res.string.pass_stat_percent_value, n) }, FretboardColors.correct, FretboardColors.onLight, Modifier.weight(1f))
        StatTile(stringResource(Res.string.pass_stat_best_run), longestRun(results), { n -> n.toString() }, FretboardColors.toPlay, FretboardColors.onLight, Modifier.weight(1f))
    }
}

@Composable
private fun StatTile(label: String, value: Int, format: @Composable (Int) -> String, color: Color, onColor: Color, modifier: Modifier) {
    val still = reduceMotion()
    val shown = remember(value) { Animatable(if (still) value.toFloat() else 0f) }
    LaunchedEffect(value) { if (!still) shown.animateTo(value.toFloat(), tween(900)) }
    val finalText = format(value)
    val description = stringResource(Res.string.pass_stat_description, label, finalText)
    Column(
        modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape(16.dp))
            .border(2.dp, color, RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surface)
            .clearAndSetSemantics { contentDescription = description },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = onColor,
            textAlign = TextAlign.Center,
            maxLines = 1,
            modifier = Modifier.fillMaxWidth().background(color).padding(horizontal = 6.dp, vertical = 4.dp),
        )
        Text(
            format(shown.value.toInt()),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(vertical = 10.dp),
        )
    }
}
