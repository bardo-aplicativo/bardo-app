package app.bardo.ui.practice

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import app.bardo.R
import app.bardo.domain.audio.MicrophoneError

/**
 * What the screen says when the microphone stops (docs/componentes.md, section 3): how to allow it,
 * or to close other apps and try again. Never a generic "failure".
 */
@Composable
fun MicrophoneErrorMessage(error: MicrophoneError, onAllowMic: () -> Unit, onRetry: () -> Unit) {
    when (error) {
        MicrophoneError.PERMISSION_DENIED -> {
            Text(stringResource(R.string.practice_mic_denied), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.error)
            Button(onClick = onAllowMic, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.practice_mic_allow)) }
        }
        MicrophoneError.MIC_BUSY -> {
            Text(stringResource(R.string.practice_mic_busy), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.error)
            Button(onClick = onRetry, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.practice_mic_retry)) }
        }
    }
}
