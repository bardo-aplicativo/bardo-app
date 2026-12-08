package app.bardo.ui.platform

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.bardo.domain.audio.BrowserPitchDetector
import app.bardo.domain.audio.MicrophoneError
import app.bardo.domain.audio.PitchDetector
import app.bardo.domain.audio.PitchReading

/**
 * The microphone of the site (CLAUDE.md, section 17). The browser only opens it after a tap, so the
 * first screen that listens shows "Permitir o microfone"; after that tap, the whole visit may listen.
 * A refusal from the browser shows on every screen that listens, until the student taps again.
 */
object BrowserMicrophone {

    /** The student tapped "Permitir o microfone" during this visit. */
    var allowed by mutableStateOf(false)
        private set

    /** The browser refused the microphone. */
    var denied by mutableStateOf(false)
        private set

    /** Called from the tap. */
    fun allow() {
        BrowserPitchDetector.unlockAudio()
        denied = false
        allowed = BrowserPitchDetector.isSupported()
    }

    /** A detector on the browser's microphone that reports a refusal to the screens. */
    fun detector(): PitchDetector = object : PitchDetector {
        private val browser = BrowserPitchDetector()

        override fun start(listener: PitchDetector.Listener) {
            if (!BrowserPitchDetector.isSupported()) {
                listener.onError(MicrophoneError.MIC_BUSY)
                return
            }
            browser.start(object : PitchDetector.Listener {
                override fun onReading(reading: PitchReading) = listener.onReading(reading)

                override fun onError(error: MicrophoneError) {
                    if (error == MicrophoneError.PERMISSION_DENIED) {
                        denied = true
                        allowed = false
                    }
                    listener.onError(error)
                }
            })
        }

        override fun stop() = browser.stop()
    }
}
