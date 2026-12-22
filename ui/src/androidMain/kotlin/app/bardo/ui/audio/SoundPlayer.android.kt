package app.bardo.ui.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember

/** Android's own [AudioTrack]: no permission, no library. */
private class AndroidSoundPlayer : SoundPlayer {
    private var track: AudioTrack? = null

    override fun play(samples: FloatArray, fromSeconds: Double) {
        val skip = (fromSeconds * PluckSynth.SAMPLE_RATE).toInt().coerceIn(0, samples.size)
        if (skip > 0) return play(samples.copyOfRange(skip, samples.size), 0.0)
        if (samples.isEmpty()) return stop()
        stop()
        val bytes = samples.size * 4
        val audio = AudioTrack.Builder()
            .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
            .setAudioFormat(
                AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_FLOAT).setSampleRate(PluckSynth.SAMPLE_RATE).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build(),
            )
            .setTransferMode(AudioTrack.MODE_STATIC)
            .setBufferSizeInBytes(bytes)
            .build()
        audio.write(samples, 0, samples.size, AudioTrack.WRITE_BLOCKING)
        audio.play()
        track = audio
    }

    override fun stop() {
        track?.let { runCatching { it.stop() }; it.release() }
        track = null
    }
}

@Composable
actual fun rememberSoundPlayer(): SoundPlayer {
    val player = remember { AndroidSoundPlayer() }
    DisposableEffect(player) { onDispose { player.stop() } }
    return player
}
