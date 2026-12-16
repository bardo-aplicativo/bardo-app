package app.bardo.ui.guided

import app.bardo.tutoring.guided.PhraseMedia
import app.bardo.ui.resources.Res
import org.jetbrains.compose.resources.ExperimentalResourceApi

/** The browser: one audio element; its playbackRate keeps the pitch (preservesPitch). */
@OptIn(ExperimentalResourceApi::class)
actual suspend fun openPhraseMedia(path: String): PhraseMedia? {
    val audio = newAudio(Res.getUri(path)) ?: return null
    return BrowserPhraseMedia(audio)
}

private class BrowserPhraseMedia(private var audio: JsAny?) : PhraseMedia {
    override val durationMillis: Long?
        get() = audio?.let { duration(it) }?.takeIf { it.isFinite() && it > 0 }?.let { (it * 1000).toLong() }

    override val positionMillis: Long get() = audio?.let { (currentTime(it) * 1000).toLong() } ?: 0L

    override val isPlaying: Boolean get() = audio?.let { isPlaying(it) } ?: false

    override val hasEnded: Boolean get() = audio?.let { ended(it) } ?: false

    override fun play() { audio?.let { play(it) } }
    override fun pause() { audio?.let { pause(it) } }
    override fun seekTo(millis: Long) { audio?.let { seek(it, millis / 1000.0) } }
    override fun setSpeed(speed: Float) { audio?.let { rate(it, speed.toDouble()) } }

    override fun release() {
        audio?.let { pause(it) }
        audio = null
    }
}

private fun newAudio(url: String): JsAny? = js(
    """(() => {
        try {
            const a = new Audio(url);
            a.preload = 'auto';
            a.preservesPitch = true;
            a.mozPreservesPitch = true;
            a.webkitPreservesPitch = true;
            return a;
        } catch (e) {
            return null;
        }
    })()"""
)

private fun duration(a: JsAny): Double = js("a.duration")
private fun currentTime(a: JsAny): Double = js("a.currentTime")
private fun isPlaying(a: JsAny): Boolean = js("!a.paused && !a.ended")
private fun ended(a: JsAny): Boolean = js("a.ended")
private fun play(a: JsAny): Unit = js("{ const p = a.play(); if (p && p.catch) p.catch(() => {}); }")
private fun pause(a: JsAny): Unit = js("a.pause()")
private fun seek(a: JsAny, seconds: Double): Unit = js("{ try { a.currentTime = seconds; } catch (e) {} }")
private fun rate(a: JsAny, value: Double): Unit = js("a.playbackRate = value")
