package app.bardo.ui.audio

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember

/**
 * The reference track playing along the pass (decided by the team on 2026-12-17: "sempre tocando,
 * sem pedir fone"), started where the song is ([songSeconds]) so it stays on the beat, also after a
 * paused melody goes on. It stops when the pass stops.
 *
 * Since 2026-12-17 it plays at [PASS_VOLUME] of "Ouvir a música": from the speaker, the microphone hears
 * it with the guitar, and only a strum clearly louder than the track counts as the student's
 * ([app.bardo.tutoring.rhythm.TrackEchoCheck]). A quieter track leaves the student more room.
 */
@Composable
fun PassSoundtrack(playing: Boolean, reference: (() -> FloatArray)?, songSeconds: () -> Double?) {
    if (reference == null) return
    val player = rememberSoundPlayer()
    val guitar = rememberGuitarSamplesReady()
    val sound = remember(reference, guitar) { lazy { reference().let { track -> FloatArray(track.size) { track[it] * PASS_VOLUME } } } }
    LaunchedEffect(playing) {
        if (playing) {
            GuitarSamples.load() // read already, except when the pass starts the moment the screen opens
            val samples = sound.value // made before reading the clock, so the start is not late
            player.play(samples, (songSeconds() ?: 0.0).coerceAtLeast(0.0))
        } else {
            player.stop()
        }
    }
}

/** PROVISIONAL, confirm with a real guitar and a phone speaker. How loud the track plays during the pass. */
private const val PASS_VOLUME = 0.5f
