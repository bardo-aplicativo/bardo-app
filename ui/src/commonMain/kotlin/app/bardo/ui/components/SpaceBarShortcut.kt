package app.bardo.ui.components

import androidx.compose.foundation.focusable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type

/**
 * The space bar does the screen's main action (start, pause, continue) on a computer or a tablet with
 * a keyboard, so the student keeps both hands near the guitar (WCAG 2.1.1, keyboard). The screen
 * takes the keyboard focus again whenever [focusKey] changes (a button that had it may be gone).
 * With [action] null the space bar does what it does by default.
 */
@Composable
fun Modifier.spaceBarAction(focusKey: Any?, action: (() -> Unit)?): Modifier {
    val focus = remember { FocusRequester() }
    val current by rememberUpdatedState(action)
    LaunchedEffect(focusKey) { runCatching { focus.requestFocus() } }
    return this
        .onPreviewKeyEvent { event ->
            val run = current
            if (run == null || event.key != Key.Spacebar) return@onPreviewKeyEvent false
            if (event.type == KeyEventType.KeyUp) run()
            true
        }
        .focusRequester(focus)
        .focusable()
}
