package app.bardo.ui.guided

import android.media.AudioAttributes
import android.media.MediaDataSource
import android.media.MediaPlayer
import app.bardo.tutoring.guided.PhraseMedia
import app.bardo.ui.resources.Res
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.ExperimentalResourceApi

/** Android: one MediaPlayer reading the recording from memory; the speed changes through PlaybackParams (pitch kept). */
@OptIn(ExperimentalResourceApi::class)
actual suspend fun openPhraseMedia(path: String): PhraseMedia? = withContext(Dispatchers.IO) {
    try {
        val bytes = Res.readBytes(path)
        val player = MediaPlayer()
        player.setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                .build(),
        )
        player.setDataSource(BytesSource(bytes))
        player.prepare()
        AndroidPhraseMedia(player)
    } catch (e: Exception) {
        null
    }
}

private class AndroidPhraseMedia(private val player: MediaPlayer) : PhraseMedia {
    @Volatile private var released = false
    @Volatile private var ended = false
    @Volatile private var speed = 1f

    init {
        player.setOnCompletionListener { ended = true }
    }

    override val durationMillis: Long? get() = safely { player.duration.toLong().takeIf { it > 0 } }

    override val positionMillis: Long get() = safely { player.currentPosition.toLong() } ?: 0L

    override val isPlaying: Boolean get() = safely { player.isPlaying } ?: false

    override val hasEnded: Boolean get() = ended

    override fun play() {
        safely {
            ended = false
            // Setting the speed starts the player; set it here, never while paused.
            player.playbackParams = player.playbackParams.setSpeed(speed).setPitch(1f)
            if (!player.isPlaying) player.start()
        }
    }

    override fun pause() {
        safely { if (player.isPlaying) player.pause() }
    }

    override fun seekTo(millis: Long) {
        safely {
            ended = false
            player.seekTo(millis, MediaPlayer.SEEK_CLOSEST)
        }
    }

    override fun setSpeed(speed: Float) {
        this.speed = speed
        safely { if (player.isPlaying) player.playbackParams = player.playbackParams.setSpeed(speed).setPitch(1f) }
    }

    override fun release() {
        if (released) return
        released = true
        player.setOnCompletionListener(null)
        player.release()
    }

    private inline fun <T> safely(block: () -> T): T? =
        if (released) null else try { block() } catch (e: IllegalStateException) { null }
}

private class BytesSource(private val bytes: ByteArray) : MediaDataSource() {
    override fun readAt(position: Long, buffer: ByteArray, offset: Int, size: Int): Int {
        if (position >= bytes.size) return -1
        val count = minOf(size.toLong(), bytes.size - position).toInt()
        System.arraycopy(bytes, position.toInt(), buffer, offset, count)
        return count
    }

    override fun getSize(): Long = bytes.size.toLong()

    override fun close() = Unit
}
