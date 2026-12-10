package app.bardo.ui.sound

/** A short sound kept ready to play at once, many times over (the reference strum, a plucked string). */
interface SoundClip {
    /** Plays it from the start, now. A play before the last one ended lets that one ring out. */
    fun play()

    /** Frees the sound; [play] does nothing after this. */
    fun release()
}

/** Makes [samples] (mono, at [GuitarSynth.SAMPLE_RATE], from −1 to 1) ready to play: Android's AudioTrack, the browser's Web Audio. */
expect fun loadSoundClip(samples: FloatArray): SoundClip

/**
 * Lets the app's sounds play. Browsers only let a page make sound after a tap, so the site calls it
 * inside one ("Começar", "Iniciar"); on Android it does nothing.
 */
expect fun unlockSound()
