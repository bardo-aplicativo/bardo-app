package app.bardo.ui.audio

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember

/**
 * The reference track playing along the pass (decided by the team on 2026-12-17: "sempre tocando,
 * sem pedir fone"), started where the song is ([songSeconds]) so it stays on the beat, also after a
 * paused melody goes on. It stops when the pass stops.
 */
@Composable
fun PassSoundtrack(playing: Boolean, reference: (() -> FloatArray)?, songSeconds: () -> Double?) {
    if (reference == null) return
    val player = rememberSoundPlayer()
    val guitar = rememberGuitarSamplesReady()
    val sound = remember(reference, guitar) { lazy(reference) }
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
