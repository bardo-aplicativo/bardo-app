package app.bardo.ui.audio

import androidx.compose.runtime.Composable

/** Plays a track made by [PluckSynth] through the speaker or the headphones. */
interface SoundPlayer {
    /** Starts [samples] (mono, at [PluckSynth.SAMPLE_RATE]) from the beginning, stopping whatever played. */
    fun play(samples: FloatArray) = play(samples, 0.0)

    /** Starts [samples] [fromSeconds] in, as when a paused melody goes on. */
    fun play(samples: FloatArray, fromSeconds: Double)

    fun stop()
}

/** The player of this system, stopped when the screen goes away. */
@Composable
expect fun rememberSoundPlayer(): SoundPlayer
