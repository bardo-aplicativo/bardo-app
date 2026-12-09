package app.bardo.domain.audio

import kotlin.math.roundToInt

/**
 * [PitchDetector] for the browser: the microphone through the Web Audio API and the YIN of
 * [SlidingPitchAnalyzer] (the same windows and filters as TarsosPitchDetector on Android).
 * Protected zone (CLAUDE.md, section 7).
 *
 * Like VOICE_RECOGNITION on Android (CLAUDE.md, section 4), the browser is asked to turn off echo
 * cancellation, noise suppression and automatic gain. Browsers only open the microphone on a secure
 * site (https) and after the student taps something, so [start] must be called from a tap.
 */
class BrowserPitchDetector : PitchDetector {

    private var handle: JsAny? = null
    private var analyzer: SlidingPitchAnalyzer? = null
    private val hop = FloatArray(PitchDefaults.HOP_SIZE)

    override fun start(listener: PitchDetector.Listener) {
        stop()
        if (!isSupported()) {
            listener.onError(MicrophoneError.MIC_BUSY)
            return
        }
        var failed = false
        handle = openMicrophone(
            hopSize = PitchDefaults.HOP_SIZE,
            onSamples = { h, sampleRate ->
                if (handle === h && !failed) {
                    val a = analyzer ?: SlidingPitchAnalyzer(sampleRate.toFloat()).also { analyzer = it }
                    val n = sampleCount(h)
                    for (i in 0 until n) hop[i] = sampleAt(h, i).toFloat()
                    listener.onSamples(hop, n, sampleRate.roundToInt())
                    a.add(hop, n).forEach(listener::onReading)
                }
            },
            onError = { h, denied ->
                if (handle === h && !failed) {
                    failed = true
                    stop()
                    listener.onError(if (denied) MicrophoneError.PERMISSION_DENIED else MicrophoneError.MIC_BUSY)
                }
            },
        )
    }

    override fun stop() {
        handle?.let { closeMicrophone(it) }
        handle = null
        analyzer = null
    }

    companion object {
        /** Whether this browser can lend its microphone to the Bardo (a secure site and the Web Audio API). */
        fun isSupported(): Boolean = microphoneSupported()

        /**
         * Creates (or wakes) the page's audio context. Call it from the student's tap: browsers,
         * Safari above all, only let sound in after one.
         */
        fun unlockAudio() = unlockAudioContext()
    }
}

private fun microphoneSupported(): Boolean = js(
    "!!(window.isSecureContext && navigator.mediaDevices && navigator.mediaDevices.getUserMedia && (window.AudioContext || window.webkitAudioContext))"
)

/**
 * Opens the microphone and calls [onSamples] with every [hopSize] new samples (read them with
 * [sampleAt]). [onError] says whether the student (or the browser) denied the microphone.
 * Returns the handle that [closeMicrophone] takes.
 */
private fun openMicrophone(
    hopSize: Int,
    onSamples: (JsAny, Double) -> Unit,
    onError: (JsAny, Boolean) -> Unit,
): JsAny = js(
    """(() => {
        const h = { stopped: false, buf: null, ctx: null, stream: null, src: null, node: null };
        const fail = (denied) => { if (!h.stopped) onError(h, denied); };
        try {
            // One audio context for the whole page, created on the student's tap (unlockAudio).
            const AC = window.AudioContext || window.webkitAudioContext;
            const ctx = window.bardoAudioContext || new AC();
            window.bardoAudioContext = ctx;
            h.ctx = ctx;
            if (ctx.state !== 'running') ctx.resume();
            navigator.mediaDevices.getUserMedia({
                audio: { echoCancellation: false, noiseSuppression: false, autoGainControl: false },
            }).then((stream) => {
                if (h.stopped) { stream.getTracks().forEach((t) => t.stop()); return; }
                h.stream = stream;
                const src = ctx.createMediaStreamSource(stream);
                const node = ctx.createScriptProcessor(hopSize, 1, 1);
                node.onaudioprocess = (e) => {
                    if (h.stopped) return;
                    h.buf = e.inputBuffer.getChannelData(0);
                    onSamples(h, ctx.sampleRate);
                };
                src.connect(node);
                node.connect(ctx.destination);
                h.src = src;
                h.node = node;
                stream.getAudioTracks().forEach((t) => { t.onended = () => fail(false); });
            }).catch((err) => {
                const name = err && err.name;
                fail(name === 'NotAllowedError' || name === 'SecurityError' || name === 'PermissionDeniedError');
            });
        } catch (e) {
            setTimeout(() => fail(false), 0);
        }
        return h;
    })()"""
)

private fun sampleCount(h: JsAny): Int = js("h.buf ? h.buf.length : 0")

private fun sampleAt(h: JsAny, i: Int): Double = js("h.buf[i]")

private fun closeMicrophone(h: JsAny): Unit = js(
    """{
        h.stopped = true;
        try {
            if (h.node) { h.node.onaudioprocess = null; h.node.disconnect(); }
            if (h.src) h.src.disconnect();
            if (h.stream) h.stream.getTracks().forEach((t) => t.stop());
        } catch (e) {}
    }"""
)

private fun unlockAudioContext(): Unit = js(
    """{
        try {
            const AC = window.AudioContext || window.webkitAudioContext;
            if (AC) {
                const ctx = window.bardoAudioContext || new AC();
                window.bardoAudioContext = ctx;
                if (ctx.state !== 'running') ctx.resume();
            }
        } catch (e) {}
    }"""
)
