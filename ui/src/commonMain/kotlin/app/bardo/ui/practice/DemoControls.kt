package app.bardo.ui.practice

import androidx.compose.foundation.layout.Arrangement
import app.bardo.ui.components.rememberButtonFocus
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.unit.dp
import app.bardo.ui.resources.*

/**
 * "Iniciar" / "Pausar" / "Continuar" and "Repetir" for the parts of the guided lesson that play by
 * themselves (the slow demonstration and the play-along).
 *
 * @param started false before the first "Iniciar" and after the end.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DemoControls(
    playing: Boolean,
    started: Boolean,
    onPlay: () -> Unit,
    onPause: () -> Unit,
    onRestart: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    // Wraps on a narrow phone instead of breaking "Repetir" letter by letter (2026-12-18).
    FlowRow(modifier, horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp), itemVerticalAlignment = Alignment.CenterVertically) {
        val ringFocus1 = rememberButtonFocus(MaterialTheme.colorScheme.onSecondary)
        Button(
            interactionSource = ringFocus1.source,
            modifier = ringFocus1.modifier,
            onClick = if (playing) onPause else onPlay,
            colors = ButtonDefaults.buttonColors(containerColor = colors.secondary, contentColor = colors.onSecondary),
        ) {
            Icon(painterResource(if (playing) Res.drawable.ic_pause else Res.drawable.ic_play), contentDescription = null, modifier = Modifier.size(16.dp))
            Text(
                stringResource(
                    when {
                        playing -> Res.string.guided_pause
                        started -> Res.string.guided_resume
                        else -> Res.string.guided_start
                    },
                ),
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.padding(start = 8.dp),
            )
        }
        val ringFocus2 = rememberButtonFocus(MaterialTheme.colorScheme.secondary)
        OutlinedButton(interactionSource = ringFocus2.source, modifier = ringFocus2.modifier, onClick = onRestart) {
            Icon(painterResource(Res.drawable.ic_replay), contentDescription = null, tint = colors.onTertiary, modifier = Modifier.size(16.dp))
            Text(stringResource(Res.string.guided_restart), color = colors.onTertiary, maxLines = 1, softWrap = false, modifier = Modifier.padding(start = 8.dp))
        }
    }
}
