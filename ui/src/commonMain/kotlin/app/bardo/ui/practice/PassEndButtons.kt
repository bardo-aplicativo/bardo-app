package app.bardo.ui.practice

import androidx.compose.foundation.layout.Arrangement
import app.bardo.ui.components.rememberButtonFocus
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import app.bardo.ui.resources.play_along_next_locked
import app.bardo.ui.resources.play_along_unlocked
import kotlinx.coroutines.delay
import androidx.compose.ui.unit.dp
import app.bardo.ui.resources.Res
import app.bardo.ui.resources.guided_continue
import app.bardo.ui.resources.play_along_back_to_list
import app.bardo.ui.resources.play_along_next_song
import app.bardo.ui.resources.practice_try_again
import app.bardo.ui.resources.play_along_retry_key_hint
import app.bardo.ui.platform.hasKeyboard
import app.bardo.ui.resources.song_path_unit_done
import app.bardo.ui.resources.song_path_unit_done_title
import app.bardo.ui.resources.song_path_unit_progress_named
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import app.bardo.ui.components.isShortWindow
import androidx.compose.ui.graphics.StrokeCap
import org.jetbrains.compose.resources.stringResource

/**
 * The buttons at the end of a play-along pass: "Tentar de novo" and "Continuar"; with a [next] song,
 * "Próxima música: <título>" is the main one and "Voltar à lista" leaves (since 2026-12-17). With the
 * scaffolding (2026-12-17), a next song still closed shows what opens it instead of its button, and a
 * song this pass just opened is announced: "Nova música desbloqueada: <título>!".
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PassEndButtons(onTryAgain: () -> Unit, onDone: () -> Unit, next: NextSong?, speedUp: SpeedUp? = null) {
    val colors = MaterialTheme.colorScheme
    // Read once here, where they stay composed: on the web, a label read only by a button that leaves
    // (the main button turns from "Voltar à lista" into "Próxima música") came back empty.
    val backToList = stringResource(Res.string.play_along_back_to_list)
    val continueLabel = stringResource(Res.string.guided_continue)
    // The stars of this pass are saved a moment after the result shows: read a few times.
    val nextOpen by produceState(next?.wasOpen ?: true, next) {
        if (next == null || next.wasOpen) return@produceState
        repeat(UNLOCK_READS) {
            if (next.isOpen()) { value = true; return@produceState }
            delay(UNLOCK_READ_GAP_MS)
        }
    }
    // The unit of the path this pass may have just finished (2026-12-18).
    val milestone = LocalUnitMilestone.current
    val unitDone by produceState(milestone?.wasDone ?: true, milestone) {
        if (milestone == null || milestone.wasDone) return@produceState
        repeat(UNLOCK_READS) {
            if (milestone.isDone()) { value = true; return@produceState }
            delay(UNLOCK_READ_GAP_MS)
        }
    }
    // Until the unit is done, how far it is (2026-12-18): read again with the stars of this pass.
    val unitStarred by produceState(milestone?.starred?.invoke() ?: 0, milestone) {
        if (milestone == null || milestone.wasDone) return@produceState
        repeat(UNLOCK_READS) {
            value = milestone.starred()
            delay(UNLOCK_READ_GAP_MS)
        }
    }
    // On a phone lying down (since 2026-12-22), the buttons come first and the unit and unlock lines
    // under them: above, they pushed "Tentar de novo" and "Voltar à lista" below the screen (640 × 360).
    val statusLast = isShortWindow()
    val status: @Composable () -> Unit = {
        if (milestone != null && !milestone.wasDone && unitDone) {
            UnitDoneBanner(milestone.title)
        } else if (milestone != null && !milestone.wasDone && milestone.total > 0) {
            UnitProgressLine(milestone.title, unitStarred, milestone.total)
        }
        if (next != null && (!next.wasOpen || !nextOpen)) {
            val text = if (nextOpen) stringResource(Res.string.play_along_unlocked, next.title) else stringResource(Res.string.play_along_next_locked, next.title)
            Text(
                text,
                style = MaterialTheme.typography.titleMedium,
                color = if (nextOpen) colors.onSecondary else colors.onTertiary,
                modifier = Modifier
                    .then(if (nextOpen) Modifier.background(colors.secondary, RoundedCornerShape(12.dp)).padding(horizontal = 12.dp, vertical = 6.dp) else Modifier)
                    .semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (!statusLast) status()
        // The main step first, on its own line: three buttons in one flowing row squeezed the last one
        // to an empty outline on some widths.
        val mainFocus = rememberButtonFocus(colors.onSecondary)
        if (next == null || !nextOpen) {
            Button(onClick = onDone, modifier = mainFocus.modifier, interactionSource = mainFocus.source, colors = ButtonDefaults.buttonColors(containerColor = colors.secondary, contentColor = colors.onSecondary)) {
                Text(if (next == null) continueLabel else backToList)
            }
        } else {
            Button(onClick = next.open, modifier = mainFocus.modifier, interactionSource = mainFocus.source, colors = ButtonDefaults.buttonColors(containerColor = colors.secondary, contentColor = colors.onSecondary)) {
                Text(stringResource(Res.string.play_along_next_song, next.title))
            }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            // A melody pass that earned enough stars invites a faster speed (2026-12-18, MelodySpeed.stepUp).
            speedUp?.let {
                val focus = rememberButtonFocus(colors.secondary)
                Button(
                    onClick = it.onClick,
                    modifier = focus.modifier,
                    interactionSource = focus.source,
                    colors = ButtonDefaults.buttonColors(containerColor = colors.primary, contentColor = colors.onPrimary),
                ) { Text(it.label) }
            }
            val retryFocus = rememberButtonFocus(colors.secondary)
            Button(
                onClick = onTryAgain,
                modifier = retryFocus.modifier,
                interactionSource = retryFocus.source,
                colors = ButtonDefaults.buttonColors(containerColor = colors.tertiaryContainer, contentColor = colors.inverseOnSurface),
            ) { Text(stringResource(Res.string.practice_try_again)) }
            if (next != null && nextOpen) {
                val backFocus = rememberButtonFocus(colors.secondary)
                OutlinedButton(onClick = onDone, modifier = backFocus.modifier, interactionSource = backFocus.source) { Text(backToList, color = colors.onTertiary) }
            }
        }
        if (statusLast) status()
        if (hasKeyboard()) {
            Text(stringResource(Res.string.play_along_retry_key_hint), style = MaterialTheme.typography.bodyMedium, color = colors.inverseOnSurface)
        }
    }
}

/** "Unidade concluída!", in the yellow of the stars, announced without moving the focus (WCAG 4.1.3). */
@Composable
private fun UnitDoneBanner(unit: String) {
    val colors = MaterialTheme.colorScheme
    Column(
        Modifier.background(colors.secondary, RoundedCornerShape(16.dp)).padding(horizontal = 16.dp, vertical = 10.dp)
            .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
    ) {
        Text(stringResource(Res.string.song_path_unit_done_title), style = MaterialTheme.typography.titleLarge, color = colors.onSecondary)
        Text(stringResource(Res.string.song_path_unit_done, unit), style = MaterialTheme.typography.bodyMedium, color = colors.onSecondary)
    }
}

/** "Primeiros acordes menores: 2 de 3 músicas com estrela", over a thin bar that fills. */
@Composable
private fun UnitProgressLine(unit: String, starred: Int, total: Int) {
    val colors = MaterialTheme.colorScheme
    Column(
        Modifier.widthIn(max = 360.dp).semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            stringResource(Res.string.song_path_unit_progress_named, unit, starred, total),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.inverseOnSurface,
        )
        LinearProgressIndicator(
            progress = { starred.toFloat() / total },
            modifier = Modifier.fillMaxWidth().height(8.dp),
            color = colors.secondary,
            trackColor = colors.tertiaryContainer,
            strokeCap = StrokeCap.Round,
            drawStopIndicator = {},
        )
    }
}

private const val UNLOCK_READS = 10
private const val UNLOCK_READ_GAP_MS = 300L

/** "Tentar no Normal": the label and what it does, for the melody's end of pass. */
internal class SpeedUp(val label: String, val onClick: () -> Unit)
