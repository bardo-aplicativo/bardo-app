package app.bardo.ui.components

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import java.util.WeakHashMap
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
 *
 * Several screens can ask at once while one replaces the other (the new one appears before the old
 * one leaves): the newest request wins, and leaving only drops that screen's own request.
 */
@Composable
fun FollowOrientation(orientation: ScreenOrientation) {
    val activity = LocalContext.current.findActivity() ?: return
    val request = remember { OrientationRequests.Request() }
    SideEffect { OrientationRequests.ask(activity, request, orientation.value) }
    DisposableEffect(activity, request) {
        onDispose { OrientationRequests.drop(activity, request) }
    }
}

/** The orientation requests of the screens on show, per activity; the newest one is applied. */
private object OrientationRequests {
    class Request {
        var value: Int = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
    }

    private val requests = WeakHashMap<Activity, MutableList<Request>>()

    fun ask(activity: Activity, request: Request, value: Int) {
        val list = requests.getOrPut(activity) { mutableListOf() }
        request.value = value
        if (request !in list) list += request
        apply(activity)
    }

    fun drop(activity: Activity, request: Request) {
        val list = requests[activity] ?: return
        list -= request
        // Turning the phone rebuilds the screen: keep the orientation then; the new screen asks again.
        if (!activity.isChangingConfigurations) apply(activity)
    }

    private fun apply(activity: Activity) {
        val wanted = requests[activity]?.lastOrNull()?.value ?: ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        if (activity.requestedOrientation != wanted) activity.requestedOrientation = wanted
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
