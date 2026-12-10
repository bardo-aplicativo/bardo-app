package app.bardo.ui.sound

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack

/**
 * Android: the sound is written once into a few static [AudioTrack]s (16-bit, mono) and each play
 * takes the next one, so a strum still ringing is not cut by the one after it.
 */
actual fun loadSoundClip(samples: FloatArray): SoundClip = AudioTrackClip(samples)

actual fun unlockSound() = Unit

private class AudioTrackClip(samples: FloatArray) : SoundClip {
    private val pcm = ShortArray(samples.size) { (samples[it].coerceIn(-1f, 1f) * Short.MAX_VALUE).toInt().toShort() }
    private val tracks: List<AudioTrack> = List(VOICES) { newTrack() }.filterNotNull()
    private var next = 0
    private var released = false

    private fun newTrack(): AudioTrack? = try {
        AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build(),
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(GuitarSynth.SAMPLE_RATE)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build(),
            )
            .setTransferMode(AudioTrack.MODE_STATIC)
            .setBufferSizeInBytes(pcm.size * 2)
            .build()
            .takeIf { it.state != AudioTrack.STATE_UNINITIALIZED }
            ?.also { it.write(pcm, 0, pcm.size) }
    } catch (e: Exception) {
        null // no sound on this phone; the lesson goes on without it
    }

    @Synchronized
    override fun play() {
        if (released || tracks.isEmpty()) return
        val track = tracks[next]
        next = (next + 1) % tracks.size
        try {
            if (track.playState != AudioTrack.PLAYSTATE_STOPPED) track.stop()
            track.reloadStaticData()
            track.play()
        } catch (e: IllegalStateException) {
            // the track was lost (another app took the audio); skip this strum
        }
    }

    @Synchronized
    override fun release() {
        if (released) return
        released = true
        tracks.forEach { it.release() }
    }

    private companion object {
        /** How many plays can ring at once: a strum lasts 3 s and comes every 1.5 s. */
        const val VOICES = 3
    }
}
