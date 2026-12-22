package app.bardo.ui.audio

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.bardo.ui.resources.*
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/**
 * "Ouvir a música": plays the reference track (made by [ReferenceTrack]) before the student plays,
 * and "Parar a música" stops it. The sound stops by itself when the button leaves the screen, such
 * as when the pass starts, so the microphone never hears it.
 */
@Composable
fun ListenButton(reference: () -> FloatArray) {
    val player = rememberSoundPlayer()
    val guitar = rememberGuitarSamplesReady()
    val samples = remember(reference, guitar) { lazy(reference) }
    var playing by remember { mutableStateOf(false) }
    LaunchedEffect(playing) {
        if (playing) {
            delay(samples.value.size * 1000L / PluckSynth.SAMPLE_RATE)
            playing = false
        }
    }
    val ink = MaterialTheme.colorScheme.onTertiary
    OutlinedButton(onClick = {
        if (playing) player.stop() else player.play(samples.value)
        playing = !playing
    }) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(painterResource(if (playing) Res.drawable.ic_pause else Res.drawable.ic_play), contentDescription = null, tint = ink, modifier = Modifier.size(20.dp))
            Text(stringResource(if (playing) Res.string.play_along_listen_stop else Res.string.play_along_listen), color = ink, style = MaterialTheme.typography.titleMedium)
        }
    }
}
