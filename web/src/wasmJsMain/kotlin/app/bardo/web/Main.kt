package app.bardo.web

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.window.ComposeViewport
import app.bardo.platform.BardoDevice
import app.bardo.storage.BrowserKnownAccountStore
import app.bardo.storage.BrowserTextFile
import app.bardo.ui.navigation.BardoNavHost
import app.bardo.ui.platform.BrowserMicrophone
import app.bardo.ui.platform.WebBack
import app.bardo.ui.theme.BardoTheme

/**
 * The whole Bardo in the browser (CLAUDE.md, section 17): the same screens as the Android app, from
 * the ui module. The progress stays in this browser and goes to the account on the server, as on the phone.
 */
@OptIn(ExperimentalComposeUiApi::class)
fun main() {
    BardoDevice.init(
        learnerFiles = BrowserTextFile.files,
        knownAccounts = BrowserKnownAccountStore,
        microphone = BrowserMicrophone::detector,
    )
    // The browser's Back button and the Esc key work like the phone's Back button.
    listenForBack { WebBack.press() }
    hideLoading()
    ComposeViewport("bardo") {
        BardoTheme {
            // Splash -> onboarding -> account screens -> Home, as on the phone.
            BardoNavHost()
        }
    }
}

private fun hideLoading(): Unit = js("{ const l = document.getElementById('loading'); if (l) l.remove(); }")

/**
 * Keeps one extra entry in the browser's history: the browser's Back lands on it, the app handles it
 * (one step back, like the phone) and puts the entry back. Esc does the same.
 */
private fun listenForBack(onBack: () -> Boolean): Unit = js(
    """{
        try { history.pushState({ bardo: true }, ''); } catch (e) {}
        window.addEventListener('popstate', () => {
            onBack();
            try { history.pushState({ bardo: true }, ''); } catch (e) {}
        });
        window.addEventListener('keydown', (e) => { if (e.key === 'Escape') onBack(); });
    }"""
)
