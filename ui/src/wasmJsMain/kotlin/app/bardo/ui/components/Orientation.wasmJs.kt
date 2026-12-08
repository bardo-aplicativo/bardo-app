package app.bardo.ui.components

import androidx.compose.runtime.Composable

// The browser cannot turn the screen or hide its bars from a page (CLAUDE.md, section 17):
// the screens draw for whatever shape the window has.

@Composable
actual fun FollowOrientation(orientation: ScreenOrientation) = Unit

@Composable
actual fun HideSystemBars() = Unit
