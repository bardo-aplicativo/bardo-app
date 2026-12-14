package app.bardo.ui.sound

import app.bardo.ui.resources.Res
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.ExperimentalResourceApi

/**
 * The app's sounds ([LessonSound]), read once from the app's files and kept ready. A sound that is
 * not ready yet (the first moments after opening) simply does not play. Used on the main thread.
 */
object SoundLibrary {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val pcm = mutableMapOf<LessonSound, WavFile.Pcm>()
    private val clips = mutableMapOf<LessonSound, SoundClip>()
    private val loading = mutableSetOf<LessonSound>()
    private val waiting = mutableListOf<Pair<Set<LessonSound>, () -> Unit>>()

    /** Starts reading [sounds]; [then] runs when all of them are ready (at once if they already are). */
    fun load(sounds: Collection<LessonSound> = LessonSound.entries, then: () -> Unit = {}) {
        val wanted = sounds.toSet()
        waiting += wanted to then
        wanted.filter { it !in pcm && it !in loading }.forEach { sound ->
            loading += sound
            scope.launch {
                try {
                    pcm[sound] = WavFile.decode(read(sound))
                } catch (e: Exception) {
                    // a missing or broken file: that sound stays quiet
                    pcm.remove(sound)
                } finally {
                    loading -= sound
                    notifyReady()
                }
            }
        }
        notifyReady()
    }

    /** Plays [sound] now, if it is ready. */
    fun play(sound: LessonSound, volume: Float = 1f) {
        clip(sound)?.play(volume)
    }

    /** The samples of [sound], or null while it is not ready. */
    fun samples(sound: LessonSound): WavFile.Pcm? = pcm[sound]

    private fun clip(sound: LessonSound): SoundClip? {
        clips[sound]?.let { return it }
        val p = pcm[sound] ?: run { load(listOf(sound)); return null }
        return loadSoundClip(p.samples, p.sampleRate).also { clips[sound] = it }
    }

    private fun notifyReady() {
        val ready = waiting.filter { (sounds, _) -> sounds.none { it in loading } }
        waiting.removeAll(ready)
        ready.forEach { (_, then) -> then() }
    }

    @OptIn(ExperimentalResourceApi::class)
    private suspend fun read(sound: LessonSound): ByteArray = Res.readBytes(sound.path)
}
