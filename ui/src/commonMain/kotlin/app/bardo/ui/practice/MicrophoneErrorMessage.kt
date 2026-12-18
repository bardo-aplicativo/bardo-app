package app.bardo.ui.practice

import app.bardo.ui.platform.micDeniedMessage
import app.bardo.ui.components.rememberButtonFocus

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import app.bardo.ui.resources.*
import app.bardo.domain.audio.MicrophoneError

/**
 * What the screen says when the microphone stops (docs/componentes.md, section 3): how to allow it,
 * or to close other apps and try again. Never a generic "failure".
 */
@Composable
fun MicrophoneErrorMessage(error: MicrophoneError, onAllowMic: () -> Unit, onRetry: () -> Unit) {
    when (error) {
        MicrophoneError.PERMISSION_DENIED -> {
            Text(stringResource(micDeniedMessage), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.error)
            val ringFocus1 = rememberButtonFocus(MaterialTheme.colorScheme.secondary)
            Button(onClick = onAllowMic, interactionSource = ringFocus1.source, modifier = ringFocus1.modifier.then(Modifier.fillMaxWidth())) { Text(stringResource(Res.string.practice_mic_allow)) }
        }
        MicrophoneError.MIC_BUSY -> {
            Text(stringResource(Res.string.practice_mic_busy), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.error)
            val ringFocus2 = rememberButtonFocus(MaterialTheme.colorScheme.secondary)
            Button(onClick = onRetry, interactionSource = ringFocus2.source, modifier = ringFocus2.modifier.then(Modifier.fillMaxWidth())) { Text(stringResource(Res.string.practice_mic_retry)) }
        }
    }
}
