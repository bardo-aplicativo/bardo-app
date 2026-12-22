package app.bardo.ui.platform

import androidx.compose.runtime.Composable

/** Whether a physical keyboard is likely at hand (a computer, or a tablet with one): then the screens show their shortcuts. */
@Composable
expect fun hasKeyboard(): Boolean
