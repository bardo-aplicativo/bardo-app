package app.bardo.ui.components

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalContext
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

/** How a screen wants the phone held. */
enum class ScreenOrientation(val value: Int) {
    /** Lying down, either side, even if the phone is upright (the tutorial videos). */
    LANDSCAPE(ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE),

    /** Turns with the phone, if the student allows the phone to turn (the "Partes do violão" screens). */
    FOLLOW_PHONE(ActivityInfo.SCREEN_ORIENTATION_FULL_USER),
}

/**
 * While this is on screen, the app is held as [orientation] says. Changing [orientation] while
 * staying on the screen switches directly, without passing through "upright". Leaving puts the app
 * back upright, like the rest of the app (AndroidManifest.xml keeps "portrait").
 */
@Composable
fun FollowOrientation(orientation: ScreenOrientation) {
    val activity = LocalContext.current.findActivity() ?: return
    SideEffect { activity.requestedOrientation = orientation.value }
    DisposableEffect(activity) {
        onDispose {
            // Turning the phone rebuilds the screen: keep the orientation then, restore only when leaving.
            if (!activity.isChangingConfigurations) {
                activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            }
        }
    }
}

/** While this is on screen, the phone's top and bottom bars hide (a swipe from the edge shows them). */
@Composable
fun HideSystemBars() {
    val activity = LocalContext.current.findActivity() ?: return
    DisposableEffect(activity) {
        val controller = WindowCompat.getInsetsController(activity.window, activity.window.decorView)
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
        onDispose { controller.show(WindowInsetsCompat.Type.systemBars()) }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
