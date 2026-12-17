package app.bardo.ui.practice

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import app.bardo.ui.resources.Res
import app.bardo.ui.resources.guided_continue
import app.bardo.ui.resources.play_along_back_to_list
import app.bardo.ui.resources.play_along_next_song
import app.bardo.ui.resources.practice_try_again
import org.jetbrains.compose.resources.stringResource

/**
 * The buttons at the end of a play-along pass: "Tentar de novo" and "Continuar"; with a [next] song,
 * "Próxima música: <título>" is the main one and "Voltar à lista" leaves (since 2026-12-17).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PassEndButtons(onTryAgain: () -> Unit, onDone: () -> Unit, next: NextSong?) {
    val colors = MaterialTheme.colorScheme
    FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(
            onClick = onTryAgain,
            colors = ButtonDefaults.buttonColors(containerColor = colors.tertiaryContainer, contentColor = colors.inverseOnSurface),
        ) { Text(stringResource(Res.string.practice_try_again)) }
        if (next == null) {
            Button(onClick = onDone, colors = ButtonDefaults.buttonColors(containerColor = colors.secondary, contentColor = colors.onSecondary)) {
                Text(stringResource(Res.string.guided_continue))
            }
        } else {
            Button(onClick = next.open, colors = ButtonDefaults.buttonColors(containerColor = colors.secondary, contentColor = colors.onSecondary)) {
                Text(stringResource(Res.string.play_along_next_song, next.title))
            }
            OutlinedButton(onClick = onDone) { Text(stringResource(Res.string.play_along_back_to_list), color = colors.onTertiary) }
        }
    }
}
