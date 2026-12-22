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
 * Single keys that do a screen's actions on a computer or a tablet with a keyboard (WCAG 2.1.1, keyboard;
 * ISO 9241-110, efficient for the practised user), like [spaceBarAction] but for several keys. [onKey]
 * runs when a key is released and returns true when it used the key; other keys keep their usual job
 * (Tab still moves the focus). The screen takes the focus again whenever [focusKey] changes.
 */
@Composable
fun Modifier.keyShortcuts(focusKey: Any?, onKey: (Key) -> Boolean): Modifier {
    val focus = remember { FocusRequester() }
    val current by rememberUpdatedState(onKey)
    LaunchedEffect(focusKey) { runCatching { focus.requestFocus() } }
    return this
        .onPreviewKeyEvent { event ->
            when (event.type) {
                KeyEventType.KeyUp -> current(event.key)
                // Swallow the press of a key the screen uses, so a focused button does not also react to it.
                KeyEventType.KeyDown -> event.key in SHORTCUT_KEYS
                else -> false
            }
        }
        .focusRequester(focus)
        .focusable()
}

/**
 * "R" plays the song again at the end of a pass of "Tocar junto" (2026-12-18, WCAG 2.1.1): the space bar
 * is not used there, since it must keep pressing the focused button (Tab to "Próxima música", then space).
 * Pair it with [spaceBarAction] or [keyShortcuts], which give the screen the focus. Null does nothing.
 */
fun Modifier.retryKey(onRetry: (() -> Unit)?): Modifier = if (onRetry == null) this else onPreviewKeyEvent { event ->
    if (event.key != Key.R) return@onPreviewKeyEvent false
    if (event.type == KeyEventType.KeyUp) onRetry()
    true
}

/** The digits, Enter and the letters a screen may use as shortcuts. */
private val SHORTCUT_KEYS = setOf(
    Key.One, Key.Two, Key.Three, Key.Four, Key.NumPad1, Key.NumPad2, Key.NumPad3, Key.NumPad4,
    Key.Enter, Key.NumPadEnter, Key.R,
)

/** The option a digit key picks, from 0, or null for any other key. */
fun Key.optionIndex(): Int? = when (this) {
    Key.One, Key.NumPad1 -> 0
    Key.Two, Key.NumPad2 -> 1
    Key.Three, Key.NumPad3 -> 2
    Key.Four, Key.NumPad4 -> 3
    else -> null
}
