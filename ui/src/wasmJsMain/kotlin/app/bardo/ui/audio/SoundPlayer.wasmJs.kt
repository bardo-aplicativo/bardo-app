package app.bardo.ui.audio

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember

/** The browser's Web Audio API. A tap always comes first, so the browser lets it play. */
private class BrowserSoundPlayer : SoundPlayer {
    override fun play(samples: FloatArray, fromSeconds: Double) {
        val skip = (fromSeconds * PluckSynth.SAMPLE_RATE).toInt().coerceIn(0, samples.size)
        if (skip > 0) return play(samples.copyOfRange(skip, samples.size), 0.0)
        if (samples.isEmpty()) return stop()
        stopSound()
        val buffer = newBuffer(samples.size, PluckSynth.SAMPLE_RATE)
        for (i in samples.indices) setSample(buffer, i, samples[i].toDouble())
        playBuffer(buffer, samples.size, PluckSynth.SAMPLE_RATE)
    }

    override fun stop() = stopSound()
}

private fun newBuffer(length: Int, rate: Int): JsAny = js("new Float32Array(length)")

private fun setSample(buffer: JsAny, i: Int, value: Double): Unit = js("{ buffer[i] = value; }")

private fun playBuffer(data: JsAny, length: Int, rate: Int): Unit = js(
    """{
        const Ctx = window.AudioContext || window.webkitAudioContext;
        if (!Ctx) return;
        if (!window.__bardoSound) window.__bardoSound = {};
        const s = window.__bardoSound;
        if (!s.ctx) s.ctx = new Ctx();
        if (s.ctx.state === 'suspended') s.ctx.resume();
        const buffer = s.ctx.createBuffer(1, length, rate);
        buffer.copyToChannel(data, 0);
        const source = s.ctx.createBufferSource();
        source.buffer = buffer;
        source.connect(s.ctx.destination);
        source.start();
        s.source = source;
    }""",
)

private fun stopSound(): Unit = js("{ const s = window.__bardoSound; if (s && s.source) { try { s.source.stop(); } catch (e) {} s.source = null; } }")

@Composable
actual fun rememberSoundPlayer(): SoundPlayer {
    val player = remember { BrowserSoundPlayer() }
    DisposableEffect(player) { onDispose { player.stop() } }
    return player
}
