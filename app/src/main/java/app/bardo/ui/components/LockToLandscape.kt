package app.bardo.ui.components

import androidx.compose.runtime.Composable

/**
 * While this is on screen, the phone shows the app lying down (landscape, either side), even if the
 * student is holding it upright. Leaving the screen puts the app back upright, like the rest of the
 * app (AndroidManifest.xml keeps "portrait"). Used by the lesson screens (decided on 2026-12-03).
 * Shares [FollowOrientation]'s requests, so screens that replace each other never undo each other.
 */
@Composable
fun LockToLandscape() = FollowOrientation(ScreenOrientation.LANDSCAPE)
