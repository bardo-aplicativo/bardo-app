package app.bardo.ui.components

import androidx.compose.runtime.Composable

/** How a screen wants the phone held. */
enum class ScreenOrientation {
    /** Lying down, either side, even if the phone is upright (the tutorial videos). */
    LANDSCAPE,

    /** Turns with the phone, if the student allows the phone to turn (the "Partes do violão" screens). */
    FOLLOW_PHONE,
}

/**
 * While this is on screen, the app is held as [orientation] says. Changing [orientation] while
 * staying on the screen switches directly, without passing through "upright". Leaving puts the app
 * back upright, like the rest of the app (AndroidManifest.xml keeps "portrait").
 * In the browser the page cannot turn the screen: nothing happens (CLAUDE.md, section 17).
 */
@Composable
expect fun FollowOrientation(orientation: ScreenOrientation)

/** While this is on screen, the phone's top and bottom bars hide (a swipe from the edge shows them). */
@Composable
expect fun HideSystemBars()
