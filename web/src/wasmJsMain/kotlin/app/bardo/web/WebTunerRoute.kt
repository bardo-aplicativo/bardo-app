package app.bardo.web

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.bardo.domain.audio.BrowserPitchDetector
import app.bardo.domain.audio.MicrophoneError
import app.bardo.domain.audio.PitchDetector
import app.bardo.domain.audio.PitchReading
import app.bardo.domain.tuning.Tuner
import app.bardo.ui.tuner.TunerScreen
import app.bardo.web.resources.Res
import app.bardo.web.resources.tuner_how_to
import app.bardo.web.resources.tuner_practice
import app.bardo.web.resources.tuner_soon
import app.bardo.web.resources.web_mic_busy
import app.bardo.web.resources.web_mic_denied
import app.bardo.web.resources.web_mic_unsupported
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString

/** Where the browser's microphone is. */
private enum class Mic { OFF, ON, DENIED, BUSY, UNSUPPORTED }

/**
 * The tuner in the browser. The microphone opens on "Permitir o microfone" (browsers ask for a tap)
 * and closes when the tab is hidden; coming back shows the button again.
 */
@Composable
fun WebTunerRoute() {
    var mic by remember { mutableStateOf(if (BrowserPitchDetector.isSupported()) Mic.OFF else Mic.UNSUPPORTED) }
    val tuner = remember {
        val browser = BrowserPitchDetector()
        // The Tuner ignores microphone errors (on Android the screen checks the permission first),
        // so this wrapper tells the screen about them.
        Tuner(object : PitchDetector {
            override fun start(listener: PitchDetector.Listener) = browser.start(object : PitchDetector.Listener {
                override fun onReading(reading: PitchReading) = listener.onReading(reading)
                override fun onError(error: MicrophoneError) {
                    mic = if (error == MicrophoneError.PERMISSION_DENIED) Mic.DENIED else Mic.BUSY
                    listener.onError(error)
                }
            })

            override fun stop() = browser.stop()
        })
    }
    DisposableEffect(Unit) {
        val stopWatching = onPageHidden {
            tuner.pause()
            if (mic == Mic.ON) mic = Mic.OFF
        }
        onDispose {
            stopWatching()
            tuner.pause()
        }
    }

    val state by tuner.state.collectAsState()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    fun soon(what: StringResource) {
        scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            snackbar.showSnackbar(getString(Res.string.tuner_soon, getString(what)))
        }
    }

    Box(Modifier.fillMaxSize()) {
        TunerScreen(
            state = state,
            hasMic = mic == Mic.ON,
            micProblem = when (mic) {
                Mic.DENIED -> Res.string.web_mic_denied
                Mic.BUSY -> Res.string.web_mic_busy
                Mic.UNSUPPORTED -> Res.string.web_mic_unsupported
                else -> null
            },
            onBack = null,
            onSelect = tuner::select,
            onAllowMic = {
                if (mic != Mic.UNSUPPORTED) {
                    // Called from the tap: browsers only open the microphone after one.
                    tuner.pause()
                    mic = Mic.ON
                    tuner.start()
                }
            },
            onHowTo = { soon(Res.string.tuner_how_to) },
            onPractice = { soon(Res.string.tuner_practice) },
        )
        SnackbarHost(
            snackbar,
            Modifier.align(Alignment.BottomCenter).windowInsetsPadding(WindowInsets.navigationBars).padding(bottom = 88.dp),
        )
    }
}

/** Calls [onHidden] whenever the tab goes to the background. Returns how to stop watching. */
private fun onPageHidden(onHidden: () -> Unit): () -> Unit {
    val listener = addHiddenListener(onHidden)
    return { removeHiddenListener(listener) }
}

private fun addHiddenListener(onHidden: () -> Unit): JsAny = js(
    """(() => {
        const l = () => { if (document.visibilityState === 'hidden') onHidden(); };
        document.addEventListener('visibilitychange', l);
        return l;
    })()"""
)

private fun removeHiddenListener(listener: JsAny): Unit = js("document.removeEventListener('visibilitychange', listener)")
