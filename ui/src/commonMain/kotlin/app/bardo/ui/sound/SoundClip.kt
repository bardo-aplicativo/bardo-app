package app.bardo.ui.sound

/** A short sound kept ready to play at once, many times over (a guitar note, a drum, a click). */
interface SoundClip {
    /** Plays it from the start, now, at [volume] (0 to 1). A play before the last one ended lets that one ring out. */
    fun play(volume: Float = 1f)
}

/**
 * Makes [samples] (mono, from −1 to 1, [sampleRate] per second) ready to play: on Android through a
 * single output of the app that mixes every sound, on the site through the browser's Web Audio.
 */
expect fun loadSoundClip(samples: FloatArray, sampleRate: Int): SoundClip

/**
 * Lets the app's sounds play. Browsers only let a page make sound after a tap, so the site calls it
 * inside one ("Começar", "Iniciar"); on Android it does nothing.
 */
expect fun unlockSound()
