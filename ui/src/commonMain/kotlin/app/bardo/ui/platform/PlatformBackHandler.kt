package app.bardo.ui.platform

import androidx.compose.runtime.Composable

/**
 * While [enabled], the system's Back (the phone's Back button on Android; on the site, the "Voltar"
 * of the video and the Esc key) calls [onBack] instead of leaving the screen.
 */
@Composable
expect fun PlatformBackHandler(enabled: Boolean = true, onBack: () -> Unit)
