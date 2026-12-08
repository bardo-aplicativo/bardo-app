package app.bardo.web

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.window.ComposeViewport
import app.bardo.ui.theme.BardoTheme

/** The site opens straight on the tuner: for now it is the only part of the Bardo in the browser. */
@OptIn(ExperimentalComposeUiApi::class)
fun main() {
    hideLoading()
    ComposeViewport("bardo") {
        BardoTheme { WebTunerRoute() }
    }
}

private fun hideLoading(): Unit = js("{ const l = document.getElementById('loading'); if (l) l.remove(); }")
