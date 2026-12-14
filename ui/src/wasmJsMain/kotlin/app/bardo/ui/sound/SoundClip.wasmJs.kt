package app.bardo.ui.sound

import app.bardo.domain.audio.BrowserPitchDetector

/**
 * The browser: the sound goes once into an AudioBuffer of the page's single audio context (the same
 * one the microphone uses, CLAUDE.md, section 17), and every play is a new source of that buffer,
 * through its own volume. The browser mixes them.
 */
actual fun loadSoundClip(samples: FloatArray, sampleRate: Int): SoundClip {
    val buffer = newBuffer(samples.size, sampleRate) ?: return SilentClip
    for (i in samples.indices) setSample(buffer, i, samples[i].toDouble())
    return BufferClip(buffer)
}

actual fun unlockSound() = BrowserPitchDetector.unlockAudio()

private class BufferClip(private val buffer: JsAny) : SoundClip {
    override fun play(volume: Float) = playBuffer(buffer, volume.toDouble())
}

private object SilentClip : SoundClip {
    override fun play(volume: Float) = Unit
}

/** An AudioBuffer of [length] samples, or null when the browser has no Web Audio. */
private fun newBuffer(length: Int, sampleRate: Int): JsAny? = js(
    """(() => {
        try {
            const AC = window.AudioContext || window.webkitAudioContext;
            if (!AC) return null;
            const ctx = window.bardoAudioContext || new AC();
            window.bardoAudioContext = ctx;
            const b = ctx.createBuffer(1, length, sampleRate);
            return { b: b, d: b.getChannelData(0) };
        } catch (e) {
            return null;
        }
    })()"""
)

private fun setSample(buffer: JsAny, i: Int, value: Double): Unit = js("buffer.d[i] = value")

private fun playBuffer(buffer: JsAny, volume: Double): Unit = js(
    """{
        try {
            const ctx = window.bardoAudioContext;
            if (ctx.state !== 'running') ctx.resume();
            const s = ctx.createBufferSource();
            s.buffer = buffer.b;
            const g = ctx.createGain();
            g.gain.value = volume;
            s.connect(g);
            g.connect(ctx.destination);
            s.start();
        } catch (e) {}
    }"""
)
