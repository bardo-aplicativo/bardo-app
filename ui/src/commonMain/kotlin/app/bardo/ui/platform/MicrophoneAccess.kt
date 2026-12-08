package app.bardo.ui.platform

import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.StringResource

/**
 * Whether the screen may listen to the guitar.
 *
 * @property granted the microphone may be opened now.
 * @property denied the student said no (the screen explains how to allow it).
 * @property ask asks again: Android's permission window; on the site, a tap that opens the microphone.
 */
class MicrophoneAccess(val granted: Boolean, val denied: Boolean, val ask: () -> Unit)

/**
 * The microphone permission of a screen that listens. With [askAtOnce], Android's permission window
 * opens as soon as the screen does (the tuner); otherwise the screen shows its own button first. The
 * browser only opens the microphone after a tap, so the site always shows "Permitir o microfone" the
 * first time (CLAUDE.md, section 17).
 */
@Composable
expect fun rememberMicrophoneAccess(askAtOnce: Boolean = false): MicrophoneAccess

/** What a screen says when the microphone is blocked: where to allow it, on the phone or in the browser. */
expect val micDeniedMessage: StringResource
